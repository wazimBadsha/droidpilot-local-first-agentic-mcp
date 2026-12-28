// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.mcp

import dev.badhusha.droidpilot.audit.AuditEventLog
import dev.badhusha.droidpilot.brand.ProductIdentity
import dev.badhusha.droidpilot.contracts.RiskTier
import dev.badhusha.droidpilot.contracts.VerificationStatus
import dev.badhusha.droidpilot.device.AccessibilityBridge
import dev.badhusha.droidpilot.device.BridgeOutcome
import dev.badhusha.droidpilot.device.DisconnectedAccessibilityBridge
import dev.badhusha.droidpilot.device.ScreenFingerprint
import dev.badhusha.droidpilot.security.ApprovalStore
import dev.badhusha.droidpilot.security.IdempotencyGuard
import dev.badhusha.droidpilot.security.RateLimiter
import dev.badhusha.droidpilot.security.SensitivePackagePolicy
import dev.badhusha.droidpilot.security.TokenAuthenticator
import dev.badhusha.droidpilot.workflow.AndroidWorkflowPlanner
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.cio.CIO
import io.ktor.server.cio.CIOApplicationEngine
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.contentLength
import io.ktor.server.request.header
import io.ktor.server.request.receiveChannel
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import io.ktor.server.response.ApplicationResponse
import io.ktor.server.response.header
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Clean-room Ktor CIO Streamable HTTP MCP server (`2025-03-26`).
 * Integrates live Bearer rotation, rate limiting, security headers, least-privilege tool gating,
 * caller-scoped idempotency, SHA-256 human approval checks, and AccessibilityBridge execution.
 */
class McpHttpServer(
    private val host: String = ProductIdentity.DEFAULT_BIND_ADDRESS,
    private val port: Int = ProductIdentity.DEFAULT_PORT,
    private val authenticator: TokenAuthenticator,
    private val rateLimiter: RateLimiter = RateLimiter(maxRequests = 60, windowMs = 60_000L),
    private val auditLog: AuditEventLog,
    private val approvalStore: ApprovalStore = ApprovalStore(),
    private val idempotencyGuard: IdempotencyGuard = IdempotencyGuard(),
    private val bridgeProvider: () -> AccessibilityBridge = { DisconnectedAccessibilityBridge },
    private val enabledToolsProvider: () -> Set<String> = { ToolRegistry.defaultEnabledTools },
    private val requireApprovalForMutationsProvider: () -> Boolean = { true },
    private val onStateChanged: () -> Unit = {},
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var engine: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null

    fun boundPort(): Int = runBlocking {
        engine?.engine?.resolvedConnectors()?.firstOrNull()?.port ?: port
    }

    fun start() {
        if (engine != null) return
        engine = embeddedServer(CIO, host = host, port = port) {
            routing {
                get("/health") {
                    applySecurityHeaders(call.response)
                    val bridge = bridgeProvider()
                    val body = buildJsonObject {
                        put("ok", true)
                        put("service", "droidpilot-android")
                        put("version", ProductIdentity.VERSION)
                        put("protocolVersion", ProductIdentity.MCP_PROTOCOL_VERSION)
                        put("accessibilityConnected", bridge.isConnected())
                        put("enabledToolCount", enabledToolsProvider().size)
                    }
                    call.respondText(body.toString(), ContentType.Application.Json)
                }
                post("/mcp") {
                    applySecurityHeaders(call.response)
                    val origin = call.request.header(HttpHeaders.Origin)
                    if (!origin.isNullOrBlank()) {
                        auditLog.append("ORIGIN_BLOCKED", "Rejected browser-origin /mcp request", VerificationStatus.BLOCKED)
                        onStateChanged()
                        call.respondText(
                            """{"error":"DP_ORIGIN_FORBIDDEN"}""",
                            ContentType.Application.Json,
                            HttpStatusCode.Forbidden,
                        )
                        return@post
                    }
                    val authHeader = call.request.header(HttpHeaders.Authorization)
                    if (!authenticator.authenticateHeader(authHeader)) {
                        auditLog.append("AUTH_DENIED", "Rejected unauthenticated /mcp request", VerificationStatus.BLOCKED)
                        onStateChanged()
                        call.respondText(
                            """{"error":"DP_AUTH_REQUIRED"}""",
                            ContentType.Application.Json,
                            HttpStatusCode.Unauthorized,
                        )
                        return@post
                    }
                    val caller = authenticator.callerFingerprint(authHeader)
                    if (!rateLimiter.allow(caller)) {
                        auditLog.append("RATE_LIMITED", "Rate-limited caller $caller", VerificationStatus.BLOCKED)
                        onStateChanged()
                        call.respondText(
                            """{"error":"DP_RATE_LIMITED"}""",
                            ContentType.Application.Json,
                            HttpStatusCode.TooManyRequests,
                        )
                        return@post
                    }
                    val maxBodyBytes = 256_000
                    val declaredLength = call.request.contentLength()
                    if (declaredLength != null && declaredLength > maxBodyBytes) {
                        call.respondText(
                            """{"error":"payload_too_large"}""",
                            ContentType.Application.Json,
                            HttpStatusCode.PayloadTooLarge,
                        )
                        return@post
                    }
                    val bytes = call.receiveChannel().readRemaining(maxBodyBytes.toLong() + 1L).readByteArray()
                    if (bytes.size > maxBodyBytes) {
                        call.respondText(
                            """{"error":"payload_too_large"}""",
                            ContentType.Application.Json,
                            HttpStatusCode.PayloadTooLarge,
                        )
                        return@post
                    }
                    val rawBody = bytes.decodeToString()
                    val rpcReq = runCatching { json.decodeFromString<JsonRpcRequest>(rawBody) }.getOrNull()
                    if (rpcReq == null) {
                        val err = JsonRpcResponse(error = JsonRpcError(-32700, "Parse error"))
                        call.respondText(json.encodeToString(err), ContentType.Application.Json)
                        return@post
                    }
                    if (rpcReq.method.startsWith("notifications/")) {
                        call.respondText("", ContentType.Application.Json, HttpStatusCode.Accepted)
                        return@post
                    }
                    val response = dispatch(rpcReq, caller)
                    call.respondText(json.encodeToString(response), ContentType.Application.Json)
                }
            }
        }.start(wait = false)
        auditLog.append("SERVER_STARTED", "Listening on $host:${boundPort()}", VerificationStatus.VERIFIED)
        onStateChanged()
    }

    fun stop() {
        engine?.stop(gracePeriodMillis = 200, timeoutMillis = 1000)
        engine = null
        auditLog.append("SERVER_STOPPED", "MCP HTTP server stopped cleanly", VerificationStatus.VERIFIED)
        onStateChanged()
    }

    private fun applySecurityHeaders(response: ApplicationResponse) {
        response.header("X-Content-Type-Options", "nosniff")
        response.header("X-Frame-Options", "DENY")
        response.header("Cache-Control", "no-store")
        response.header("Referrer-Policy", "no-referrer")
        response.header("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'")
    }

    private fun dispatch(req: JsonRpcRequest, caller: String): JsonRpcResponse = when (req.method) {
        "initialize" -> JsonRpcResponse(
            id = req.id,
            result = buildJsonObject {
                put("protocolVersion", ProductIdentity.MCP_PROTOCOL_VERSION)
                putJsonObject("capabilities") {
                    putJsonObject("tools") { put("listChanged", false) }
                }
                putJsonObject("serverInfo") {
                    put("name", "droidpilot-android")
                    put("version", ProductIdentity.VERSION)
                }
            },
        )
        "tools/list" -> {
            val enabled = enabledToolsProvider()
            JsonRpcResponse(
                id = req.id,
                result = buildJsonObject {
                    put(
                        "tools",
                        buildJsonArray {
                            ToolRegistry.defaultTools.filter { it.name in enabled }.forEach { tool ->
                                add(
                                    buildJsonObject {
                                        put("name", tool.name)
                                        put("description", tool.description)
                                        putJsonObject("inputSchema") { put("type", "object") }
                                    },
                                )
                            }
                            add(
                                buildJsonObject {
                                    put("name", "workflow_plan")
                                    put("description", "Plan a safe read-only-first Android workflow.")
                                    putJsonObject("inputSchema") { put("type", "object") }
                                },
                            )
                        },
                    )
                },
            )
        }
        "tools/call" -> handleToolCall(req, caller)
        else -> JsonRpcResponse(id = req.id, error = JsonRpcError(-32601, "Method not found: ${req.method}"))
    }

    private fun handleToolCall(req: JsonRpcRequest, caller: String): JsonRpcResponse {
        val toolName = req.params.str("name").orEmpty()
        val args = req.params?.get("arguments") as? JsonObject ?: JsonObject(emptyMap())

        if (toolName == "workflow_plan") {
            val goal = args.str("goal").orEmpty()
            if (goal.isBlank()) return toolTextResult(req.id, isError = true, text = "DP_INVALID_ARGS: 'goal' is required.")
            val plan = AndroidWorkflowPlanner.plan(goal)
            val payload = buildJsonObject {
                put("planId", plan.id)
                put("goal", plan.goal)
                put("readOnlyDefault", plan.readOnlyDefault)
                put(
                    "steps",
                    buildJsonArray {
                        plan.steps.forEach { step ->
                            add(buildJsonObject {
                                put("id", step.id)
                                put("tool", step.tool)
                                put("riskTier", step.riskTier.name)
                                put("summary", step.summary)
                            })
                        }
                    },
                )
            }
            auditLog.append("WORKFLOW_PLANNED", "Planned ${plan.steps.size} steps for $caller", VerificationStatus.VERIFIED)
            onStateChanged()
            return toolTextResult(req.id, isError = false, text = payload.toString())
        }

        if (toolName !in enabledToolsProvider()) {
            auditLog.append("TOOL_BLOCKED", "Blocked disabled tool '$toolName' for $caller", VerificationStatus.BLOCKED)
            onStateChanged()
            return toolTextResult(req.id, isError = true, text = "DP_POLICY_DENIED: Tool '$toolName' is disabled by least-privilege policy.")
        }

        val bridge = bridgeProvider()
        val targetApp = args.str("packageName") ?: bridge.activePackage()
        if (toolName != "app_list" && SensitivePackagePolicy.isBlocked(targetApp)) {
            auditLog.append("POLICY_BLOCKED", "Blocked '$toolName' against sensitive package '$targetApp'", VerificationStatus.BLOCKED)
            onStateChanged()
            return toolTextResult(req.id, isError = true, text = "DP_POLICY_DENIED: Target package '$targetApp' is blocked by sensitive-app policy.")
        }

        val canonicalArgs = args.entries
            .filter { it.key != "approvalId" && it.key != "idempotencyKey" }
            .sortedBy { it.key }
            .joinToString("&") { "${it.key}=${it.value}" }
        val effectiveTarget = targetApp.ifBlank { "active-app" }
        val payloadHash = sha256Hex("$toolName|$effectiveTarget|$canonicalArgs")
        val idempotencyKey = args.str("idempotencyKey")
        if (idempotencyKey != null && idempotencyKey.length > 128) {
            return toolTextResult(req.id, isError = true, text = "DP_INVALID_ARGS: idempotencyKey max length is 128.")
        }

        if (!idempotencyKey.isNullOrBlank()) {
            when (val cached = idempotencyGuard.lookup(caller, toolName, idempotencyKey, payloadHash)) {
                is IdempotencyGuard.LookupResult.Hit -> {
                    auditLog.append("IDEMPOTENCY_HIT", "Skipped duplicate '$toolName' for $caller", VerificationStatus.VERIFIED)
                    onStateChanged()
                    return toolTextResult(req.id, isError = false, text = cached.response)
                }
                IdempotencyGuard.LookupResult.Conflict -> {
                    auditLog.append("IDEMPOTENCY_CONFLICT", "Payload conflict on '$toolName' for $caller", VerificationStatus.BLOCKED)
                    onStateChanged()
                    return toolTextResult(req.id, isError = true, text = "DP_IDEMPOTENCY_CONFLICT: Key reused with different payload.")
                }
                IdempotencyGuard.LookupResult.Miss -> Unit
            }
        }

        val requiresApproval = requireApprovalForMutationsProvider() && ToolRegistry.requiresApprovalByDefault(toolName)
        if (requiresApproval) {
            val approvalId = args.str("approvalId")
            if (approvalId.isNullOrBlank()) {
                val tier = runCatching {
                    RiskTier.valueOf(ToolRegistry.descriptorFor(toolName)?.riskTier ?: "STATE_CHANGE")
                }.getOrDefault(RiskTier.STATE_CHANGE)
                val issued = approvalStore.issue(
                    stepTitle = "Execute $toolName",
                    toolName = toolName,
                    targetApp = targetApp.ifBlank { "active-app" },
                    riskTier = tier,
                    canonicalArgs = canonicalArgs,
                    canonicalSummary = "Caller $caller requested $toolName",
                )
                auditLog.append("APPROVAL_REQUESTED", "Queued '$toolName' (${issued.id.take(8)}…)", VerificationStatus.AWAITING_APPROVAL)
                onStateChanged()
                val msg = buildJsonObject {
                    put("error", "DP_APPROVAL_REQUIRED")
                    put("approvalId", issued.id)
                    put("payloadHash", issued.payloadHash)
                    put("tool", toolName)
                }
                return toolTextResult(req.id, isError = true, text = msg.toString())
            }
            val consumed = approvalStore.consume(
                approvalId = approvalId,
                toolName = toolName,
                targetApp = targetApp.ifBlank { "active-app" },
                canonicalArgs = canonicalArgs,
            )
            if (consumed.isFailure) {
                auditLog.append("APPROVAL_REJECTED", "Rejected approval for '$toolName': ${consumed.exceptionOrNull()?.message}", VerificationStatus.BLOCKED)
                onStateChanged()
                return toolTextResult(req.id, isError = true, text = "DP_APPROVAL_TAMPERED: ${consumed.exceptionOrNull()?.message}")
            }
        }

        val beforeFp = if (requiresApproval && bridge.isConnected()) {
            bridge.snapshot(false).takeIf { it.ok }?.let { ScreenFingerprint.compute(it.text) }
        } else {
            null
        }

        val outcome = invokeBridgeTool(bridge, toolName, args)
        val afterFp = if (beforeFp != null && outcome.ok) {
            bridge.snapshot(false).takeIf { it.ok }?.let { ScreenFingerprint.compute(it.text) }
        } else {
            null
        }

        val verificationNote = when {
            beforeFp != null && afterFp != null && beforeFp == afterFp -> "\nverification=STALE_UI ($afterFp)"
            beforeFp != null && afterFp != null -> "\nverification=VERIFIED ($beforeFp -> $afterFp)"
            else -> ""
        }
        val finalText = if (outcome.ok) outcome.text + verificationNote else "${outcome.errorCode ?: "DP_ERROR"}: ${outcome.text}"

        if (outcome.ok && !idempotencyKey.isNullOrBlank()) {
            idempotencyGuard.record(caller, toolName, idempotencyKey, payloadHash, finalText)
        }
        auditLog.append(
            if (outcome.ok) "TOOL_EXECUTED" else "TOOL_FAILED",
            "$toolName ($caller): ${if (outcome.ok) "ok" else outcome.errorCode}",
            if (!outcome.ok) VerificationStatus.FAILED else if (verificationNote.contains("STALE_UI")) VerificationStatus.STALE_UI else VerificationStatus.VERIFIED,
        )
        onStateChanged()
        return toolTextResult(req.id, isError = !outcome.ok, text = finalText)
    }

    private fun invokeBridgeTool(bridge: AccessibilityBridge, toolName: String, args: JsonObject): BridgeOutcome =
        when (toolName) {
            "screen_snapshot" -> bridge.snapshot(args.bool("includeHidden") ?: false)
            "node_find" -> bridge.findNodes(args.str("query").orEmpty())
            "node_inspect" -> bridge.inspectNode(args.str("nodeId") ?: args.str("label").orEmpty())
            "screen_wait_idle" -> bridge.waitForIdle(args.long("timeoutMs") ?: 2_000L)
            "app_list" -> {
                val apps = bridge.listApps()
                val arr = buildJsonArray {
                    apps.forEach { app ->
                        add(buildJsonObject {
                            put("packageName", app.packageName)
                            put("label", app.label)
                        })
                    }
                }
                BridgeOutcome(true, arr.toString())
            }
            "app_launch" -> bridge.launchApp(args.str("packageName").orEmpty())
            "gesture_tap" -> bridge.tap(
                label = args.str("label"),
                nodeId = args.str("nodeId"),
                x = args.float("x"),
                y = args.float("y"),
            )
            "gesture_scroll" -> bridge.scroll(args.str("direction") ?: "down")
            "input_draft_text" -> bridge.draftText(args.str("text").orEmpty(), args.str("targetLabel"))
            "nav_back" -> bridge.pressBack()
            "nav_home" -> bridge.pressHome()
            else -> BridgeOutcome(false, "Tool '$toolName' requires explicit platform adapter.", "DP_UNIMPLEMENTED")
        }

    private fun toolTextResult(id: kotlinx.serialization.json.JsonElement?, isError: Boolean, text: String) =
        JsonRpcResponse(
            id = id,
            result = buildJsonObject {
                put("isError", isError)
                put(
                    "content",
                    buildJsonArray {
                        add(buildJsonObject {
                            put("type", "text")
                            put("text", text)
                        })
                    },
                )
            },
        )

    private fun JsonObject?.str(key: String): String? =
        (this?.get(key) as? JsonPrimitive)?.contentOrNull

    private fun JsonObject?.bool(key: String): Boolean? =
        (this?.get(key) as? JsonPrimitive)?.booleanOrNull

    private fun JsonObject?.float(key: String): Float? =
        (this?.get(key) as? JsonPrimitive)?.floatOrNull

    private fun JsonObject?.long(key: String): Long? =
        (this?.get(key) as? JsonPrimitive)?.longOrNull

    private fun sha256Hex(raw: String): String =
        MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
