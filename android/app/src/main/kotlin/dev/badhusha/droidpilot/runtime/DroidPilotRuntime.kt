// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.runtime

import android.content.Context
import dev.badhusha.droidpilot.audit.AuditEventLog
import dev.badhusha.droidpilot.brand.ProductIdentity
import dev.badhusha.droidpilot.contracts.AuditRecord
import dev.badhusha.droidpilot.contracts.PendingApproval
import dev.badhusha.droidpilot.contracts.ServerConfigState
import dev.badhusha.droidpilot.contracts.VerificationStatus
import dev.badhusha.droidpilot.contracts.WorkflowRunSummary
import dev.badhusha.droidpilot.device.AccessibilityBridge
import dev.badhusha.droidpilot.device.DisconnectedAccessibilityBridge
import dev.badhusha.droidpilot.mcp.McpHttpServer
import dev.badhusha.droidpilot.mcp.ToolRegistry
import dev.badhusha.droidpilot.security.ApprovalStore
import dev.badhusha.droidpilot.security.IdempotencyGuard
import dev.badhusha.droidpilot.security.KeystoreSecretStore
import dev.badhusha.droidpilot.security.TokenAuthenticator
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Process-scoped runtime coordinating persistent policy preferences, encrypted Bearer token,
 * live AccessibilityBridge binding, SHA-256 approval queue, audit trail, and McpHttpServer.
 */
class DroidPilotRuntime(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secretStore = KeystoreSecretStore()
    private val random = SecureRandom()

    val auditLog = AuditEventLog()
    val approvalStore = ApprovalStore()
    val idempotencyGuard = IdempotencyGuard()

    private val rawToken: String = loadOrGenerateToken()
    @Volatile
    private var currentToken: String = rawToken
    val authenticator = TokenAuthenticator(rawToken)

    @Volatile
    private var accessibilityBridge: AccessibilityBridge = DisconnectedAccessibilityBridge

    private val _enabledTools = MutableStateFlow(loadEnabledTools())
    val enabledTools: StateFlow<Set<String>> = _enabledTools.asStateFlow()

    private val _serverState = MutableStateFlow(
        ServerConfigState(
            bindAddress = ProductIdentity.DEFAULT_BIND_ADDRESS,
            port = ProductIdentity.DEFAULT_PORT,
            running = false,
            accessibilityConnected = false,
            requireApprovalForMutations = prefs.getBoolean(KEY_REQUIRE_APPROVAL, true),
        ),
    )
    val serverState: StateFlow<ServerConfigState> = _serverState.asStateFlow()

    private val _pendingApprovals = MutableStateFlow<List<PendingApproval>>(emptyList())
    val pendingApprovals: StateFlow<List<PendingApproval>> = _pendingApprovals.asStateFlow()

    private val _auditEntries = MutableStateFlow<List<AuditRecord>>(emptyList())
    val auditEntries: StateFlow<List<AuditRecord>> = _auditEntries.asStateFlow()

    private val _workflowRuns = MutableStateFlow<List<WorkflowRunSummary>>(emptyList())
    val workflowRuns: StateFlow<List<WorkflowRunSummary>> = _workflowRuns.asStateFlow()

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var server: McpHttpServer? = null

    init {
        auditLog.append(
            "RUNTIME_READY",
            "Least-privilege defaults active (${ToolRegistry.offByDefaultTools.size} high-blast tools OFF).",
            VerificationStatus.VERIFIED,
        )
        syncState()
    }

    fun startServer(): Result<Unit> {
        ioScope.launch {
            runCatching {
                val active = server ?: McpHttpServer(
                    host = ProductIdentity.DEFAULT_BIND_ADDRESS,
                    port = ProductIdentity.DEFAULT_PORT,
                    authenticator = authenticator,
                    auditLog = auditLog,
                    approvalStore = approvalStore,
                    idempotencyGuard = idempotencyGuard,
                    bridgeProvider = { accessibilityBridge },
                    enabledToolsProvider = { _enabledTools.value },
                    requireApprovalForMutationsProvider = { _serverState.value.requireApprovalForMutations },
                    onStateChanged = { syncState() },
                ).also { server = it }
                active.start()
                _serverState.value = _serverState.value.copy(running = true)
                syncState()
            }.onFailure { err ->
                Log.e("DroidPilot", "Failed to start MCP server", err)
                _serverState.value = _serverState.value.copy(running = false)
                auditLog.append(
                    "SERVER_START_FAILED",
                    "${err::class.java.simpleName}: ${err.message.orEmpty()}",
                    VerificationStatus.FAILED,
                )
                syncState()
            }
        }
        return Result.success(Unit)
    }

    fun stopServer() {
        ioScope.launch {
            runCatching { server?.stop() }
                .onFailure { err -> Log.e("DroidPilot", "Failed to stop MCP server", err) }
            _serverState.value = _serverState.value.copy(running = false)
            syncState()
        }
    }

    fun setToolEnabled(toolName: String, enabled: Boolean) {
        val next = _enabledTools.value.toMutableSet().apply {
            if (enabled) add(toolName) else remove(toolName)
        }.toSet()
        _enabledTools.value = next
        prefs.edit().putStringSet(KEY_ENABLED_TOOLS, next).apply()
        auditLog.append(
            "POLICY_UPDATED",
            "Tool '$toolName' set to ${if (enabled) "ENABLED" else "DISABLED"}",
            VerificationStatus.VERIFIED,
        )
        syncState()
    }

    fun setRequireApprovalForMutations(required: Boolean) {
        prefs.edit().putBoolean(KEY_REQUIRE_APPROVAL, required).apply()
        _serverState.value = _serverState.value.copy(requireApprovalForMutations = required)
        auditLog.append(
            "POLICY_UPDATED",
            "Mutation approval gate set to ${if (required) "ON" else "OFF"}",
            if (required) VerificationStatus.VERIFIED else VerificationStatus.UNVERIFIED,
        )
        syncState()
    }

    fun rotateBearerToken(): String {
        val newToken = generateToken()
        currentToken = newToken
        authenticator.rotateToken(newToken)
        persistToken(newToken)
        auditLog.append("TOKEN_ROTATED", "Bearer token rotated live without server restart.", VerificationStatus.VERIFIED)
        syncState()
        return newToken
    }

    fun bearerTokenForDisplay(): String = currentToken

    fun maskedTokenPreview(): String =
        if (currentToken.length > 8) "${currentToken.take(4)}••••••••${currentToken.takeLast(4)}" else "••••••••"

    fun approve(approvalId: String, payloadHash: String) {
        val result = approvalStore.approve(approvalId, payloadHash)
        if (result.isSuccess) {
            auditLog.append("APPROVAL_GRANTED", "Human approved ${approvalId.take(8)}…", VerificationStatus.VERIFIED)
        } else {
            auditLog.append("APPROVAL_ERROR", result.exceptionOrNull()?.message.orEmpty(), VerificationStatus.BLOCKED)
        }
        syncState()
    }

    fun deny(approvalId: String) {
        if (approvalStore.deny(approvalId)) {
            auditLog.append("APPROVAL_DENIED", "Human denied ${approvalId.take(8)}…", VerificationStatus.BLOCKED)
            syncState()
        }
    }

    fun recordPlannedRun(goal: String, stepCount: Int) {
        val summary = WorkflowRunSummary(
            id = Instant.now().toEpochMilli().toString().takeLast(6),
            goal = goal,
            status = VerificationStatus.UNVERIFIED,
            completedSteps = 0,
            totalSteps = stepCount,
            timestampLabel = Instant.now().toString().take(19).replace('T', ' '),
        )
        _workflowRuns.value = (listOf(summary) + _workflowRuns.value).take(20)
        auditLog.append("PLAN_CREATED", "Planned $stepCount steps on device", VerificationStatus.VERIFIED)
        syncState()
    }

    fun attachAccessibilityBridge(bridge: AccessibilityBridge) {
        accessibilityBridge = bridge
        _serverState.value = _serverState.value.copy(accessibilityConnected = true)
        auditLog.append("ACCESSIBILITY_CONNECTED", "Accessibility bridge attached.", VerificationStatus.VERIFIED)
        syncState()
    }

    fun detachAccessibilityBridge(bridge: AccessibilityBridge) {
        if (accessibilityBridge === bridge) {
            accessibilityBridge = DisconnectedAccessibilityBridge
            _serverState.value = _serverState.value.copy(accessibilityConnected = false, activePackage = "")
            auditLog.append("ACCESSIBILITY_DISCONNECTED", "Accessibility bridge detached.", VerificationStatus.UNVERIFIED)
            syncState()
        }
    }

    fun updateActivePackage(pkg: String) {
        if (_serverState.value.activePackage != pkg) {
            _serverState.value = _serverState.value.copy(activePackage = pkg)
        }
    }

    private fun syncState() {
        _pendingApprovals.value = approvalStore.listPending()
        _auditEntries.value = auditLog.snapshot()
    }

    private fun loadEnabledTools(): Set<String> {
        val stored = prefs.getStringSet(KEY_ENABLED_TOOLS, null)
        return stored?.toSet() ?: ToolRegistry.defaultEnabledTools
    }

    private fun loadOrGenerateToken(): String {
        val encrypted = prefs.getString(KEY_ENC_TOKEN, null)
        if (!encrypted.isNullOrBlank()) {
            val decrypted = runCatching { secretStore.decrypt(encrypted) }.getOrNull()
            if (!decrypted.isNullOrBlank() && decrypted.length >= 24) return decrypted
        }
        val generated = generateToken()
        persistToken(generated)
        return generated
    }

    private fun persistToken(token: String) {
        runCatching {
            prefs.edit().putString(KEY_ENC_TOKEN, secretStore.encrypt(token)).apply()
        }.onFailure {
            auditLog.append(
                "KEYSTORE_WARNING",
                "Failed to persist encrypted Bearer token; using session-only token.",
                VerificationStatus.UNVERIFIED,
            )
        }
    }

    private fun generateToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    companion object {
        private const val PREFS_NAME = "droidpilot_policy"
        private const val KEY_ENABLED_TOOLS = "enabled_tools"
        private const val KEY_ENC_TOKEN = "enc_bearer_token"
        private const val KEY_REQUIRE_APPROVAL = "require_approval_mutations"
    }
}
