// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot.security

/**
 * Shared sensitive-app policy blocking self-control-plane, password managers,
 * authenticators, wallets, and banking packages from automated agent interaction.
 */
object SensitivePackagePolicy {
    private val explicitDenylist = setOf(
        "dev.badhusha.droidpilot",
        "dev.badhusha.droidpilot.debug",
        "com.google.android.apps.authenticator2",
        "com.authy.authy",
        "com.x8bit.bitwarden",
        "com.onepassword.android",
        "com.lastpass.lpandroid",
        "keepass2android.keepass2android",
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
        // System permission & package-installer gates (never auto-approve permissions or installs)
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
    )

    private val sensitivePatterns = listOf(
        Regex("bank", RegexOption.IGNORE_CASE),
        Regex("wallet", RegexOption.IGNORE_CASE),
        Regex("authenticator", RegexOption.IGNORE_CASE),
        Regex("password", RegexOption.IGNORE_CASE),
        Regex("keychain", RegexOption.IGNORE_CASE),
        Regex("bitwarden", RegexOption.IGNORE_CASE),
        Regex("1password", RegexOption.IGNORE_CASE),
        Regex("onepassword", RegexOption.IGNORE_CASE),
        Regex("paytm", RegexOption.IGNORE_CASE),
        Regex("phonepe", RegexOption.IGNORE_CASE),
        Regex("upi", RegexOption.IGNORE_CASE),
        Regex("paypal", RegexOption.IGNORE_CASE),
        Regex("stripe", RegexOption.IGNORE_CASE),
        Regex("brokerage", RegexOption.IGNORE_CASE),
    )

    fun isBlocked(packageName: String?, extraDenylist: Set<String> = emptySet()): Boolean {
        if (packageName.isNullOrBlank()) return false
        val normalized = packageName.trim().lowercase()
        if (normalized in explicitDenylist) return true
        if (extraDenylist.any { it.equals(normalized, ignoreCase = true) }) return true
        return sensitivePatterns.any { it.containsMatchIn(normalized) }
    }
}
