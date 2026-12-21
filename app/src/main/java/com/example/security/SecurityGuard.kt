package com.example.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import java.io.File
import java.security.MessageDigest

/**
 * Runtime integrity and anti-tamper report displayed in Security Settings
 * and used to gate sensitive cloud actions if known patcher/hooking tools are detected.
 */
data class SecurityReport(
    val isTampered: Boolean,
    val reasons: List<String>,
    val signatureSha256: String,
    val isDebugBuild: Boolean,
    val isDebuggerAttached: Boolean,
    val sslEnforced: Boolean = true,
    val backupBlocked: Boolean = true
)

object SecurityGuard {

    /**
     * Optional: Once you sign a Release APK with your permanent upload keystore,
     * paste its uppercase SHA-256 hex (without colons) here to lock the Release build
     * strictly against repackaging. Leave blank to allow your own debug/CI builds.
     */
    private const val EXPECTED_RELEASE_SHA256: String = ""

    private val KNOWN_PATCHER_PACKAGES = listOf(
        "com.chelpus.lackypatch",
        "com.dimonvideo.luckypatcher",
        "com.android.vending.billing.InAppBillingService.COIN",
        "com.android.vending.billing.InAppBillingService.LUCK",
        "com.forpda.lp",
        "ru.aaaaacca.installer",
        "cc.madkite.freedom",
        "com.charles.lpoqasert",
        "de.robv.android.xposed.installer",
        "org.meowcat.edxposed.manager",
        "org.lsposed.manager",
        "com.saurik.substrate",
        "catch_.me_.if_.you_.can_"
    )

    private val HOOK_INDICATORS = listOf(
        "de.robv.android.xposed",
        "io.github.lsposed",
        "org.meowcat.edxposed",
        "com.saurik.substrate",
        "frida"
    )

    fun inspect(context: Context): SecurityReport {
        val appContext = context.applicationContext
        val isDebugBuild = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val isDebuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
        val sha256 = readSigningCertificateSha256(appContext)
        val reasons = mutableListOf<String>()

        if (!isDebugBuild && EXPECTED_RELEASE_SHA256.isNotBlank()) {
            val normalizedCurrent = sha256.replace(":", "").uppercase()
            val normalizedExpected = EXPECTED_RELEASE_SHA256.replace(":", "").uppercase()
            if (normalizedCurrent.isBlank() || normalizedCurrent != normalizedExpected) {
                reasons.add("signature_mismatch")
            }
        }

        val detectedPatcher = findInstalledPatcher(appContext.packageManager)
        if (detectedPatcher != null) {
            reasons.add("patcher_detected")
        }

        if (hasRuntimeHookArtifacts()) {
            reasons.add("hook_framework_detected")
        }

        return SecurityReport(
            isTampered = reasons.isNotEmpty(),
            reasons = reasons,
            signatureSha256 = sha256,
            isDebugBuild = isDebugBuild,
            isDebuggerAttached = isDebuggerAttached,
            sslEnforced = true,
            backupBlocked = true
        )
    }

    fun readSigningCertificateSha1(context: Context): String =
        readSigningCertificateDigest(context, "SHA-1")

    private fun readSigningCertificateSha256(context: Context): String =
        readSigningCertificateDigest(context, "SHA-256")

    @Suppress("DEPRECATION")
    private fun readSigningCertificateDigest(context: Context, algorithm: String): String {
        return runCatching {
            val pm = context.packageManager
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo ?: return@runCatching ""
                val sigs = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                sigs.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return@runCatching ""

            val digest = MessageDigest.getInstance(algorithm).digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrDefault("")
    }

    private fun findInstalledPatcher(pm: PackageManager): String? {
        for (pkg in KNOWN_PATCHER_PACKAGES) {
            val found = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
            if (found) return pkg
        }
        return null
    }

    private fun hasRuntimeHookArtifacts(): Boolean {
        val stackHooked = runCatching {
            Throwable().stackTrace.any { frame ->
                val cls = frame.className.lowercase()
                HOOK_INDICATORS.any { cls.contains(it) }
            }
        }.getOrDefault(false)
        if (stackHooked) return true

        val mapsHooked = runCatching {
            val mapsFile = File("/proc/self/maps")
            if (!mapsFile.canRead()) return@runCatching false
            mapsFile.useLines { lines ->
                lines.any { line ->
                    val lower = line.lowercase()
                    lower.contains("frida-agent") ||
                        lower.contains("frida-gadget") ||
                        lower.contains("xposedbridge") ||
                        lower.contains("liblsposed") ||
                        lower.contains("libsubstrate")
                }
            }
        }.getOrDefault(false)

        return mapsHooked
    }
}
