package dev.velkipo.bezeltv.data.helper

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.content.pm.PackageInfoCompat
import dev.velkipo.bezeltv.BuildConfig
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest

/**
 * Passive zero-permission IPC client for BezelTV Helper.
 * Only activates when the official Helper APK is installed and verified by SHA-256 signature.
 */
object HelperBridgeClient {

    const val HELPER_PACKAGE = "dev.velkipo.bezeltv.helper"
    const val HELPER_DEBUG_PACKAGE = "dev.velkipo.bezeltv.helper.debug"
    const val HELPER_SCREENSHOTS_PACKAGE = "dev.velkipo.bezeltv.helper.screenshots"

    /** Public SHA-256 certificate digest of official BezelTV Helper release builds. */
    const val HELPER_RELEASE_SHA256 =
        "A4634520C5780172E12C2F7EF4342C54451DC1F39E9B04DC196537E1D29E8BAE"

    /** Allowlist of official BezelTV Helper release SHA-256 certificates (add future store certs here). */
    val TRUSTED_HELPER_RELEASE_SHA256: Set<String> = setOf(
        HELPER_RELEASE_SHA256
    )

    private const val AUTHORITY_SUFFIX = ".ipc"
    private const val METHOD_GET_STATUS = "get_status"
    private const val METHOD_GET_CONFIG = "get_config"
    private const val METHOD_SET_CONFIG = "set_config"
    private const val METHOD_START_CAPTURE = "start_key_capture"
    private const val METHOD_POLL_CAPTURE = "poll_key_capture"
    private const val METHOD_CANCEL_CAPTURE = "cancel_key_capture"
    private const val METHOD_NOTIFY_HOME_FOCUSED = "notify_home_focused"
    private const val METHOD_SET_HIDDEN_PACKAGES = "set_hidden_packages"
    private const val METHOD_SYNC_COMPANION_INFO = "sync_companion_info"

    private const val KEY_OK = "ok"
    private const val KEY_STATUS_JSON = "status_json"
    private const val KEY_CONFIG_JSON = "config_json"
    private const val KEY_CAPTURING = "capturing"
    private const val KEY_CAPTURED_KEY_JSON = "captured_key_json"

    val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun normalizeDigest(hex: String): String =
        hex.replace(":", "").replace(" ", "").trim().uppercase()

    fun sha256Hex(certBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        return digest.joinToString(separator = "") { byte -> "%02X".format(byte) }
    }

    fun isDigestMatching(actualHex: String?, expectedHex: String): Boolean {
        if (actualHex.isNullOrBlank()) return false
        return normalizeDigest(actualHex) == normalizeDigest(expectedHex)
    }

    fun isDigestTrusted(
        actualHex: String?,
        allowedDigests: Set<String> = TRUSTED_HELPER_RELEASE_SHA256
    ): Boolean {
        if (actualHex.isNullOrBlank()) return false
        val normalizedActual = normalizeDigest(actualHex)
        return allowedDigests.any { normalizeDigest(it) == normalizedActual }
    }

    fun isAnyDigestTrusted(
        actualDigests: Iterable<String>,
        allowedDigests: Set<String> = TRUSTED_HELPER_RELEASE_SHA256
    ): Boolean = actualDigests.any { isDigestTrusted(it, allowedDigests) }

    data class VerifiedHelperPackage(
        val packageName: String,
        val versionCode: Long,
        val versionName: String
    )

    fun resolveVerifiedHelperInfo(context: Context): VerifiedHelperPackage? {
        return when (BuildConfig.BUILD_TYPE) {
            "screenshots" -> resolveTrustedPackageInfo(
                context,
                HELPER_SCREENSHOTS_PACKAGE,
                allowDebug = true
            )
            "debug" -> resolveTrustedPackageInfo(context, HELPER_DEBUG_PACKAGE, allowDebug = true)
                ?: resolveTrustedPackageInfo(context, HELPER_PACKAGE, allowDebug = false)
            else -> resolveTrustedPackageInfo(context, HELPER_PACKAGE, allowDebug = false)
        }
    }

    fun resolveVerifiedHelperPackage(context: Context): String? =
        resolveVerifiedHelperInfo(context)?.packageName

    fun fetchStatus(context: Context): HelperRemoteStatus? {
        val reply = callHelper(context, METHOD_GET_STATUS, null) ?: return null
        if (!reply.getBoolean(KEY_OK, false)) {
            BezelDebugLogger.log(context, "IPC", "$METHOD_GET_STATUS returned ok=false")
            return null
        }
        val raw = reply.getString(KEY_STATUS_JSON) ?: return null
        return runCatching { json.decodeFromString<HelperRemoteStatus>(raw) }
            .onFailure { BezelDebugLogger.log(context, "IPC", "decode $METHOD_GET_STATUS failed", it) }
            .getOrNull()
    }

    fun fetchConfig(context: Context): HelperRemoteConfig? {
        val reply = callHelper(context, METHOD_GET_CONFIG, null) ?: return null
        if (!reply.getBoolean(KEY_OK, false)) {
            BezelDebugLogger.log(context, "IPC", "$METHOD_GET_CONFIG returned ok=false")
            return null
        }
        val raw = reply.getString(KEY_CONFIG_JSON) ?: return null
        return runCatching { json.decodeFromString<HelperRemoteConfig>(raw) }
            .onFailure { BezelDebugLogger.log(context, "IPC", "decode $METHOD_GET_CONFIG failed", it) }
            .getOrNull()
    }

    fun saveConfig(context: Context, config: HelperRemoteConfig): Boolean {
        val encoded = json.encodeToString(config)
        val reply = callHelper(context, METHOD_SET_CONFIG, encoded) ?: return false
        return reply.getBoolean(KEY_OK, false)
    }

    fun startKeyCapture(context: Context): Boolean {
        val reply = callHelper(context, METHOD_START_CAPTURE, null) ?: return false
        return reply.getBoolean(KEY_OK, false)
    }

    fun pollKeyCapture(context: Context): HelperCapturePoll? {
        val reply = callHelper(context, METHOD_POLL_CAPTURE, null) ?: return null
        if (!reply.getBoolean(KEY_OK, false)) return null
        val raw = reply.getString(KEY_CAPTURED_KEY_JSON) ?: return HelperCapturePoll(
            capturing = reply.getBoolean(KEY_CAPTURING, false)
        )
        return runCatching { json.decodeFromString<HelperCapturePoll>(raw) }
            .onFailure { BezelDebugLogger.log(context, "IPC", "decode $METHOD_POLL_CAPTURE failed", it) }
            .getOrNull()
    }

    fun cancelKeyCapture(context: Context) {
        callHelper(context, METHOD_CANCEL_CAPTURE, null)
    }

    fun notifyHomeFocused(context: Context): Boolean {
        val reply = callHelper(context, METHOD_NOTIFY_HOME_FOCUSED, null) ?: return false
        return reply.getBoolean(KEY_OK, false)
    }

    fun syncHiddenPackages(context: Context, hiddenPackages: Set<String>): Boolean {
        val encoded = json.encodeToString(hiddenPackages.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted())
        val reply = callHelper(context, METHOD_SET_HIDDEN_PACKAGES, encoded) ?: return false
        return reply.getBoolean(KEY_OK, false)
    }

    fun syncCompanionInfo(context: Context, payload: CompanionUpdateInfoPayload): Boolean {
        val encoded = json.encodeToString(payload)
        val reply = callHelper(context, METHOD_SYNC_COMPANION_INFO, encoded) ?: return false
        return reply.getBoolean(KEY_OK, false)
    }

    fun openHelperApp(context: Context): Boolean {
        val pkg = resolveVerifiedHelperPackage(context) ?: return false
        val intent = context.packageManager.getLeanbackLaunchIntentForPackage(pkg)
            ?: context.packageManager.getLaunchIntentForPackage(pkg)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun callHelper(context: Context, method: String, arg: String?): Bundle? {
        val pkg = resolveVerifiedHelperPackage(context) ?: return null
        val uri = Uri.parse("content://$pkg$AUTHORITY_SUFFIX")
        return runCatching {
            context.contentResolver.call(uri, method, arg, null)
        }.onFailure { err ->
            BezelDebugLogger.log(context, "IPC", "callHelper method=$method pkg=$pkg failed", err)
        }.getOrNull()
    }

    private fun resolveTrustedPackageInfo(
        context: Context,
        packageName: String,
        allowDebug: Boolean
    ): VerifiedHelperPackage? {
        val info = getPackageSigningInfo(context, packageName) ?: return null
        val digests = extractSha256Digests(info)
        val trusted = if (allowDebug) digests.isNotEmpty() else isAnyDigestTrusted(digests)
        if (!trusted) {
            if (!allowDebug) {
                BezelDebugLogger.log(context, "IPC", "Helper signature mismatch pkg=$packageName digests=${digests.size}")
            }
            return null
        }
        val code = PackageInfoCompat.getLongVersionCode(info)
        val name = info.versionName?.trim().orEmpty().ifEmpty { code.toString() }
        return VerifiedHelperPackage(
            packageName = packageName,
            versionCode = code,
            versionName = name
        )
    }

    @Suppress("DEPRECATION")
    private fun getPackageSigningInfo(context: Context, packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val flags = PackageManager.GET_SIGNING_CERTIFICATES.toLong()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(flags)
                    )
                } else {
                    context.packageManager.getPackageInfo(
                        packageName,
                        PackageManager.GET_SIGNING_CERTIFICATES
                    )
                }
            } else {
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSha256Digests(packageInfo: PackageInfo): List<String> {
        val signatures: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = packageInfo.signingInfo ?: return emptyList()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            packageInfo.signatures ?: emptyArray()
        }
        return signatures.map { sha256Hex(it.toByteArray()) }
    }
}
