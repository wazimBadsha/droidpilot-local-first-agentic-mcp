// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.mcp

import dev.badhusha.droidpilot.audit.AuditEventLog
import dev.badhusha.droidpilot.brand.ProductIdentity
import dev.badhusha.droidpilot.contracts.VerificationStatus
import dev.badhusha.droidpilot.security.RateLimiter
import dev.badhusha.droidpilot.security.TokenAuthenticator
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.cio.CIO
import io.ktor.server.cio.CIOApplicationEngine
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.header
import io.ktor.server.request.receiveText
import io.ktor.server.response.header
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Clean-room Ktor CIO Streamable HTTP MCP server (`2025-03-26`).
 * Applies strict security headers, per-caller rate limiting, and live Bearer rotation.
 */
class McpHttpServer(
    private val host: String = ProductIdentity.DEFAULT_BIND_ADDRESS,
    private val port: Int = ProductIdentity.DEFAULT_PORT,
    private val authenticator: TokenAuthenticator,
    private val rateLimiter: RateLimiter = RateLimiter(maxRequests = 60, windowMs = 60_000L),
    private val auditLog: AuditEventLog,
    private val snapshotProvider: () -> String = { "" },
    private val enabledToolsProvider: () -> Set<String> = {
        ToolRegistry.defaultTools.filter { it.defaultEnabled }.map { it.name }.toSet()
    },
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var engine: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null

    fun start() {
        if (engine != null) return
        engine = embeddedServer(CIO, host = host, port = port) {
            routing {
                get("/health") {
                    applySecurityHeaders(call.response)
                    call.respondText(
                        """{"ok":true,"service":"droidpilot-mcp","version":"${ProductIdentity.VERSION}"}""",
                        ContentType.Application.Json,
                    )
                }
                post("/mcp") {
                    applySecurityHeaders(call.response)
                    val authHeader = call.request.header(HttpHeaders.Authorization)
                    if (!authenticator.authenticateHeader(authHeader)) {
                        auditLog.append("AUTH_DENIED", "Rejected unauthenticated /mcp request", VerificationStatus.BLOCKED)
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
                        call.respondText(
                            """{"error":"DP_RATE_LIMITED"}""",
                            ContentType.Application.Json,
                            HttpStatusCode.TooManyRequests,
                        )
                        return@post
                    }
                    val rawBody = call.receiveText()
                    if (rawBody.length > 256_000) {
                        call.respondText(
                            """{"error":"payload_too_large"}""",
                            ContentType.Application.Json,
                            HttpStatusCode.PayloadTooLarge,
                        )
                        return@post
                    }
                    val rpcReq = runCatching { json.decodeFromString<JsonRpcRequest>(rawBody) }.getOrNull()
                    if (rpcReq == null) {
                        val err = JsonRpcResponse(error = JsonRpcError(-32700, "Parse error"))
                        call.respondText(json.encodeToString(err), ContentType.Application.Json)
                        return@post
                    }
                    val response = dispatch(rpcReq, caller)
                    call.respondText(json.encodeToString(response), ContentType.Application.Json)
                }
            }
        }.start(wait = false)
        auditLog.append("SERVER_STARTED", "Listening on $host:$port", VerificationStatus.VERIFIED)
    }

    fun stop() {
        engine?.stop(gracePeriodMillis = 250, timeoutMillis = 1000)
        engine = null
        auditLog.append("SERVER_STOPPED", "MCP HTTP server stopped cleanly", VerificationStatus.VERIFIED)
    }

    private fun applySecurityHeaders(response: io.ktor.server.response.ApplicationResponse) {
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
                        },
                    )
                },
            )
        }
        "tools/call" -> {
            val toolName = req.params?.get("name")?.toString()?.trim('"').orEmpty()
            if (toolName !in enabledToolsProvider()) {
                auditLog.append("TOOL_BLOCKED", "Blocked disabled tool '$toolName' for $caller", VerificationStatus.BLOCKED)
                JsonRpcResponse(
                    id = req.id,
                    result = buildJsonObject {
                        put("isError", true)
                        put(
                            "content",
                            buildJsonArray {
                                add(buildJsonObject {
                                    put("type", "text")
                                    put("text", "Tool '$toolName' is disabled by least-privilege policy.")
                                })
                            },
                        )
                    },
                )
            } else if (toolName == "screen_snapshot") {
                val text = snapshotProvider().ifBlank { "No active accessibility snapshot available." }
                auditLog.append("TOOL_EXECUTED", "screen_snapshot served to $caller", VerificationStatus.VERIFIED)
                JsonRpcResponse(
                    id = req.id,
                    result = buildJsonObject {
                        put("isError", false)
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
            } else {
                auditLog.append("TOOL_NOT_BOUND", "Tool '$toolName' requested by $caller", VerificationStatus.UNVERIFIED)
                JsonRpcResponse(
                    id = req.id,
                    result = buildJsonObject {
                        put("isError", true)
                        put(
                            "content",
                            buildJsonArray {
                                add(buildJsonObject {
                                    put("type", "text")
                                    put("text", "Tool '$toolName' handler pending accessibility bridge binding.")
                                })
                            },
                        )
                    },
                )
            }
        }
        else -> JsonRpcResponse(id = req.id, error = JsonRpcError(-32601, "Method not found: ${req.method}"))
    }
}
