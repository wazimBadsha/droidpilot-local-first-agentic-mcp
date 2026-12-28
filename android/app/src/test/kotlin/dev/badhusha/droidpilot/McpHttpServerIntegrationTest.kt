// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot

import dev.badhusha.droidpilot.audit.AuditEventLog
import dev.badhusha.droidpilot.contracts.InstalledAppSummary
import dev.badhusha.droidpilot.device.AccessibilityBridge
import dev.badhusha.droidpilot.device.BridgeOutcome
import dev.badhusha.droidpilot.mcp.McpHttpServer
import dev.badhusha.droidpilot.security.ApprovalStore
import dev.badhusha.droidpilot.security.IdempotencyGuard
import dev.badhusha.droidpilot.security.RateLimiter
import dev.badhusha.droidpilot.security.TokenAuthenticator
import java.net.HttpURLConnection
import java.net.Socket
import java.net.URL
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeBridge : AccessibilityBridge {
    var activePkg = "com.example.notes"
    var screen = "Notes inbox: call +1 555-222-3344 otp: 991122"
    var tapCount = 0

    override fun isConnected() = true
    override fun activePackage() = activePkg
    override fun snapshot(includeHidden: Boolean) = BridgeOutcome(true, "package=$activePkg\n$screen")
    override fun findNodes(query: String) = BridgeOutcome(true, "#n0 Button \"Save\"")
    override fun inspectNode(nodeIdOrLabel: String) = BridgeOutcome(true, "class=Button\nlabel=Save")
    override fun waitForIdle(timeoutMs: Long) = BridgeOutcome(true, "UI stabilized")
    override fun listApps() = listOf(InstalledAppSummary("com.example.notes", "Notes"))
    override fun launchApp(packageName: String) = BridgeOutcome(true, "Launched $packageName")
    override fun tap(label: String?, nodeId: String?, x: Float?, y: Float?): BridgeOutcome {
        tapCount++
        screen = "Notes saved confirmation"
        return BridgeOutcome(true, "Tapped $label")
    }
    override fun scroll(direction: String) = BridgeOutcome(true, "Scrolled $direction")
    override fun draftText(text: String, targetLabel: String?): BridgeOutcome {
        screen = "Draft: $text"
        return BridgeOutcome(true, "Drafted ${text.length} chars")
    }
    override fun pressBack() = BridgeOutcome(true, "Back")
    override fun pressHome() = BridgeOutcome(true, "Home")
}

private data class SimpleHttpResult(
    val status: Int,
    val body: String,
    val headers: Map<String, String>,
)

class McpHttpServerIntegrationTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var auth: TokenAuthenticator
    private lateinit var approvals: ApprovalStore
    private lateinit var bridge: FakeBridge
    private lateinit var server: McpHttpServer
    private var baseUrl = ""

    @Before
    fun setUp() {
        auth = TokenAuthenticator("initial-secret-token-value-123456")
        approvals = ApprovalStore()
        bridge = FakeBridge()
        server = McpHttpServer(
            host = "127.0.0.1",
            port = 0,
            authenticator = auth,
            rateLimiter = RateLimiter(maxRequests = 40, windowMs = 60_000L),
            auditLog = AuditEventLog(),
            approvalStore = approvals,
            idempotencyGuard = IdempotencyGuard(),
            bridgeProvider = { bridge },
        )
        server.start()
        baseUrl = "http://127.0.0.1:${server.boundPort()}"
    }

    @After
    fun tearDown() {
        server.stop()
    }

    private fun request(method: String, path: String, body: String? = null, token: String? = null): SimpleHttpResult {
        val conn = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 5_000
            readTimeout = 5_000
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        val headerMap = conn.headerFields
            .filterKeys { it != null }
            .mapKeys { it.key.lowercase() }
            .mapValues { it.value.firstOrNull().orEmpty() }
        conn.disconnect()
        return SimpleHttpResult(code, text, headerMap)
    }

    private fun postMcp(body: String, token: String? = "initial-secret-token-value-123456"): SimpleHttpResult =
        request("POST", "/mcp", body, token)

    @Test
    fun healthAndSecurityHeadersWork() {
        val res = request("GET", "/health")
        assertEquals(200, res.status)
        assertEquals("nosniff", res.headers["x-content-type-options"])
        assertEquals("DENY", res.headers["x-frame-options"])
        assertEquals("no-store", res.headers["cache-control"])
        assertTrue(res.body.contains("\"accessibilityConnected\":true"))
    }

    @Test
    fun authRejectionLiveRotationAndOversizeRejectWork() {
        val unauth = postMcp("""{"jsonrpc":"2.0","id":1,"method":"initialize"}""", token = null)
        assertEquals(401, unauth.status)

        auth.rotateToken("rotated-secret-token-value-999999")
        val stale = postMcp("""{"jsonrpc":"2.0","id":2,"method":"initialize"}""")
        assertEquals(401, stale.status)

        val ok = postMcp("""{"jsonrpc":"2.0","id":3,"method":"initialize"}""", token = "rotated-secret-token-value-999999")
        assertEquals(200, ok.status)
        assertTrue(ok.body.contains("\"protocolVersion\":\"2025-03-26\""))

        val oversize = postMcp("{\"pad\":\"" + "a".repeat(260_000) + "\"}", token = "rotated-secret-token-value-999999")
        assertEquals(413, oversize.status)

        // Chunked body without Content-Length exceeding 256 KB must also be rejected with 413
        val chunkedConn = (URL("$baseUrl/mcp").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setChunkedStreamingMode(4096)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer rotated-secret-token-value-999999")
        }
        runCatching {
            chunkedConn.outputStream.use { out ->
                val chunk = "a".repeat(4096).toByteArray(Charsets.UTF_8)
                repeat(70) { out.write(chunk) }
            }
        }
        assertEquals(413, chunkedConn.responseCode)
        chunkedConn.disconnect()

        // Browser Origin header sent verbatim over raw Socket (HttpURLConnection strips Origin by default)
        val payload = """{"jsonrpc":"2.0","id":9,"method":"initialize"}"""
        val rawHttp = buildString {
            append("POST /mcp HTTP/1.1\r\n")
            append("Host: 127.0.0.1:${server.boundPort()}\r\n")
            append("Content-Type: application/json\r\n")
            append("Authorization: Bearer rotated-secret-token-value-999999\r\n")
            append("Origin: https://evil.example\r\n")
            append("Content-Length: ${payload.toByteArray(Charsets.UTF_8).size}\r\n")
            append("Connection: close\r\n\r\n")
            append(payload)
        }
        val statusLine = Socket("127.0.0.1", server.boundPort()).use { socket ->
            socket.getOutputStream().write(rawHttp.toByteArray(Charsets.UTF_8))
            socket.getOutputStream().flush()
            socket.getInputStream().bufferedReader().readLine().orEmpty()
        }
        assertTrue("Expected HTTP 403 but got: $statusLine", statusLine.contains("403"))
    }

    @Test
    fun endToEndToolDiscoveryApprovalIdempotencyAndSensitiveBlock() {
        val listRes = postMcp("""{"jsonrpc":"2.0","id":1,"method":"tools/list"}""")
        val toolNames = json.parseToJsonElement(listRes.body).jsonObject["result"]!!.jsonObject["tools"]!!.jsonArray
            .map { it.jsonObject["name"]!!.jsonPrimitive.content }
        assertTrue("screen_snapshot" in toolNames)
        assertTrue("workflow_plan" in toolNames)
        assertFalse("shell_execute" in toolNames)

        val shellRes = postMcp("""{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"shell_execute","arguments":{}}}""")
        assertTrue(shellRes.body.contains("DP_POLICY_DENIED"))

        val blockedTap = postMcp("""{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"gesture_tap","arguments":{"label":"Save","idempotencyKey":"tap-1"}}}""")
        val textJson = json.parseToJsonElement(blockedTap.body).jsonObject["result"]!!.jsonObject["content"]!!.jsonArray[0].jsonObject["text"]!!.jsonPrimitive.content
        val approvalPayload = json.parseToJsonElement(textJson).jsonObject
        val approvalId = approvalPayload["approvalId"]!!.jsonPrimitive.content
        val payloadHash = approvalPayload["payloadHash"]!!.jsonPrimitive.content
        assertEquals(0, bridge.tapCount)

        assertTrue(approvals.approve(approvalId, payloadHash).isSuccess)

        val execRes = postMcp("""{"jsonrpc":"2.0","id":4,"method":"tools/call","params":{"name":"gesture_tap","arguments":{"label":"Save","idempotencyKey":"tap-1","approvalId":"$approvalId"}}}""")
        val execResult = json.parseToJsonElement(execRes.body).jsonObject["result"]!!.jsonObject
        assertFalse(execResult["isError"]!!.jsonPrimitive.boolean)
        assertTrue(execRes.body.contains("verification=VERIFIED"))
        assertEquals(1, bridge.tapCount)

        // Duplicate idempotencyKey returns cached success without tapping twice
        val replayRes = postMcp("""{"jsonrpc":"2.0","id":5,"method":"tools/call","params":{"name":"gesture_tap","arguments":{"label":"Save","idempotencyKey":"tap-1"}}}""")
        assertFalse(json.parseToJsonElement(replayRes.body).jsonObject["result"]!!.jsonObject["isError"]!!.jsonPrimitive.boolean)
        assertEquals(1, bridge.tapCount)

        // Sensitive banking and permissioncontroller foreground apps block read & tap
        bridge.activePkg = "com.example.mobilebanking"
        assertTrue(postMcp("""{"jsonrpc":"2.0","id":6,"method":"tools/call","params":{"name":"screen_snapshot","arguments":{}}}""").body.contains("DP_POLICY_DENIED"))
        bridge.activePkg = "com.google.android.permissioncontroller"
        assertTrue(postMcp("""{"jsonrpc":"2.0","id":7,"method":"tools/call","params":{"name":"screen_snapshot","arguments":{}}}""").body.contains("DP_POLICY_DENIED"))
    }
}
