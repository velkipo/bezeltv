package dev.velkipo.bezeltv.data.system

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.tv.TvContract
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.data.inputs.TvInputKind
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger

/**
 * Zero-permission system launch helpers for apps, network settings, TV inputs, and default Home.
 */
object SystemActions {

    private const val ACTION_VIEW_TV_INPUTS = "com.android.tv.action.VIEW_INPUTS"

    fun launchApp(context: Context, app: InstalledApp) {
        val explicit = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        if (tryStartActivity(context, explicit)) {
            BezelDebugLogger.log(context, "LaunchApp", "Opened explicit ${app.packageName}/${app.activityName}")
            return
        }

        val leanback = context.packageManager.getLeanbackLaunchIntentForPackage(app.packageName)
        if (leanback != null && tryStartActivity(context, leanback)) {
            BezelDebugLogger.log(context, "LaunchApp", "Opened leanback ${app.packageName}")
            return
        }

        val standard = context.packageManager.getLaunchIntentForPackage(app.packageName)
        if (standard != null && tryStartActivity(context, standard)) {
            BezelDebugLogger.log(context, "LaunchApp", "Opened standard ${app.packageName}")
            return
        }

        BezelDebugLogger.log(context, "LaunchApp", "Failed to open ${app.packageName}/${app.activityName}")
        showError(context, context.getString(R.string.error_cannot_open, app.label))
    }

    fun openAppInfo(context: Context, packageName: String, label: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!tryStartActivity(context, intent)) {
            showError(context, context.getString(R.string.error_cannot_open, label))
        }
    }

    fun openNetworkSettings(context: Context) {
        val wifiIntent = Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStartActivity(context, wifiIntent)) {
            BezelDebugLogger.log(context, "System", "Opened ACTION_WIFI_SETTINGS")
            return
        }

        val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStartActivity(context, fallback)) {
            BezelDebugLogger.log(context, "System", "Opened ACTION_SETTINGS fallback for Wi-Fi")
            return
        }
        BezelDebugLogger.log(context, "System", "Failed to open Network settings")
        showError(context, context.getString(R.string.error_cannot_open, context.getString(R.string.action_network)))
    }

    fun openBluetoothSettings(context: Context) {
        val actions = listOf(
            Settings.ACTION_BLUETOOTH_SETTINGS,
            ACTION_CONTROLLERS_SETTINGS,
            ACTION_FIRE_CONTROLLERS_SETTINGS,
            Settings.ACTION_SETTINGS
        )
        for (action in actions) {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStartActivity(context, intent)) {
                BezelDebugLogger.log(context, "System", "Opened Bluetooth settings via $action")
                return
            }
        }
        BezelDebugLogger.log(context, "System", "Failed to open Bluetooth settings")
        showError(context, context.getString(R.string.error_cannot_open, context.getString(R.string.action_bluetooth)))
    }

    fun hasSystemInputSwitcher(context: Context): Boolean {
        val intent = Intent(ACTION_VIEW_TV_INPUTS)
        val resolved = runCatching {
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull().orEmpty()
        return resolved.any { info ->
            val pkg = info.activityInfo?.packageName.orEmpty()
            info.activityInfo?.exported == true &&
                info.activityInfo?.permission == null &&
                pkg.isNotEmpty() &&
                pkg != "android"
        }
    }

    private const val ACTION_CONTROLLERS_SETTINGS = "android.settings.CONTROLLERS_SETTINGS"
    private const val ACTION_FIRE_CONTROLLERS_SETTINGS = "com.amazon.device.settings.action.CONTROLLERS"

    fun hasBluetoothHardware(context: Context): Boolean {
        val pm = context.packageManager
        val hasFeature = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) ||
            pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        if (!hasFeature) return false
        return resolvesExportedActivity(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) ||
            resolvesExportedActivity(context, Intent(ACTION_CONTROLLERS_SETTINGS)) ||
            resolvesExportedActivity(context, Intent(ACTION_FIRE_CONTROLLERS_SETTINGS)) ||
            resolvesExportedActivity(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun hasNetworkSettings(context: Context): Boolean =
        resolvesExportedActivity(context, Intent(Settings.ACTION_WIFI_SETTINGS)) ||
            resolvesExportedActivity(context, Intent(Settings.ACTION_SETTINGS))

    fun hasDefaultHomeSettings(context: Context): Boolean {
        if (isFireOs(context)) return false
        return resolvesExportedActivity(context, Intent(Settings.ACTION_HOME_SETTINGS))
    }

    private fun resolvesExportedActivity(context: Context, intent: Intent): Boolean {
        val resolved = runCatching {
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull().orEmpty()
        return resolved.any { info ->
            info.activityInfo?.exported == true && info.activityInfo?.permission == null
        }
    }

    fun openTvInputs(context: Context) {
        val intent = Intent(ACTION_VIEW_TV_INPUTS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStartActivity(context, intent)) {
            BezelDebugLogger.log(context, "LaunchInput", "Opened system ACTION_VIEW_TV_INPUTS")
        } else {
            BezelDebugLogger.log(context, "LaunchInput", "ACTION_VIEW_TV_INPUTS unavailable")
            showError(context, context.getString(R.string.error_inputs_unavailable))
        }
    }

    fun launchTvInput(context: Context, input: TvInputItem, displayLabel: String) {
        val fireOs = isFireOs(context)
        if (input.isPassthrough) {
            val playerIntent = dev.velkipo.bezeltv.ui.inputs.PassthroughPlayerActivity.createIntent(
                context = context,
                inputId = input.id,
                displayLabel = displayLabel
            )
            if (tryStartActivity(context, playerIntent)) {
                BezelDebugLogger.log(context, "LaunchInput", "Opened passthrough player id=${input.id} label=$displayLabel")
                return
            }
        }

        if (input.kind == TvInputKind.TUNER) {
            if (fireOs) {
                val fireLiveTv = Intent(ACTION_AMAZON_YAC_LAUNCH).apply {
                    setPackage(PACKAGE_AMAZON_LIVETV)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                if (tryStartTargetedTvActivity(context, fireLiveTv)) {
                    BezelDebugLogger.log(context, "LaunchInput", "Opened Fire OS YAC_LAUNCH for tuner id=${input.id}")
                    return
                }
                if (tryLaunchPackage(context, PACKAGE_FIRE_FREEVIEW_TV)) {
                    BezelDebugLogger.log(context, "LaunchInput", "Opened Freeview package for tuner id=${input.id}")
                    return
                }
            }
            val channelsIntent = Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartTargetedTvActivity(context, channelsIntent)) {
                BezelDebugLogger.log(context, "LaunchInput", "Opened Channels CONTENT_URI for tuner id=${input.id}")
                return
            }
        }

        val switcher = Intent(ACTION_VIEW_TV_INPUTS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStartTargetedTvActivity(context, switcher)) {
            BezelDebugLogger.log(context, "LaunchInput", "Opened ACTION_VIEW_TV_INPUTS fallback for id=${input.id}")
            return
        }

        BezelDebugLogger.log(context, "LaunchInput", "Failed to open input id=${input.id} kind=${input.kind} fireOs=$fireOs")
        showError(context, context.getString(R.string.error_cannot_open, displayLabel))
    }

    private const val ACTION_AMAZON_YAC_LAUNCH = "com.amazon.tv.livetv.action.YAC_LAUNCH"
    private const val PACKAGE_AMAZON_LIVETV = "com.amazon.tv.livetv"
    private const val PACKAGE_FIRE_FREEVIEW_TV = "com.vewd.core.tvapp"

    private fun tryLaunchPackage(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        val leanback = pm.getLeanbackLaunchIntentForPackage(packageName)
        if (leanback != null && tryStartActivity(context, leanback)) return true
        val standard = pm.getLaunchIntentForPackage(packageName)
        if (standard != null && tryStartActivity(context, standard)) return true
        if (packageName == PACKAGE_FIRE_FREEVIEW_TV) {
            val direct = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(PACKAGE_FIRE_FREEVIEW_TV, "$PACKAGE_FIRE_FREEVIEW_TV.TvActivity")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            if (tryStartActivity(context, direct)) return true
        }
        return false
    }

    private fun tryStartTargetedTvActivity(context: Context, intent: Intent): Boolean {
        val pm = context.packageManager
        val resolved = runCatching {
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull().orEmpty()
        val candidates = resolved.filter { info ->
            val pkg = info.activityInfo?.packageName.orEmpty()
            val exported = info.activityInfo?.exported == true
            val protectedPerm = info.activityInfo?.permission != null
            exported &&
                !protectedPerm &&
                pkg.isNotEmpty() &&
                pkg != "android" &&
                !pkg.contains("documentsui")
        }
        if (candidates.isEmpty()) return false
        val preferred = candidates.firstOrNull {
            val pkg = it.activityInfo.packageName
            pkg == PACKAGE_AMAZON_LIVETV ||
                pkg.contains("google.android.tv") ||
                pkg.contains("vewd.core.tvapp")
        } ?: candidates.first()
        val targeted = Intent(intent).apply {
            component = ComponentName(preferred.activityInfo.packageName, preferred.activityInfo.name)
        }
        return tryStartActivity(context, targeted)
    }

    fun isFireOs(context: Context): Boolean {
        val pm = context.packageManager
        return Build.MANUFACTURER.equals("Amazon", ignoreCase = true) ||
            pm.hasSystemFeature("amazon.hardware.fire_tv") ||
            pm.hasSystemFeature("com.amazon.software.fireos")
    }

    fun openWebUrl(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStartActivity(context, intent)
    }

    fun openDefaultHomeSettings(context: Context) {
        val homeSettings = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStartActivity(context, homeSettings)) {
            BezelDebugLogger.log(context, "System", "Opened ACTION_HOME_SETTINGS")
            return
        }

        val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStartActivity(context, fallback)) {
            BezelDebugLogger.log(context, "System", "Opened ACTION_SETTINGS fallback for default Home")
            return
        }
        BezelDebugLogger.log(context, "System", "Failed to open Default Home settings")
        showError(
            context,
            context.getString(R.string.error_cannot_open, context.getString(R.string.settings_default_launcher_label))
        )
    }

    fun openSystemSettings(context: Context) {
        if (isFireOs(context)) {
            val fireCandidates = listOf(
                ComponentName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity"),
                ComponentName("com.amazon.tv.settings.v2", "com.amazon.tv.settings.v2.tv.device.DeviceActivity")
            )
            for (cmp in fireCandidates) {
                val fireIntent = Intent(Intent.ACTION_MAIN).apply {
                    component = cmp
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (tryStartActivity(context, fireIntent)) {
                    BezelDebugLogger.log(context, "System", "Opened Fire OS Settings ${cmp.flattenToShortString()}")
                    return
                }
            }
        }
        val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStartActivity(context, intent)) {
            BezelDebugLogger.log(context, "System", "Opened ACTION_SETTINGS")
            return
        }
        BezelDebugLogger.log(context, "System", "Failed to open System Settings")
        showError(
            context,
            context.getString(R.string.error_cannot_open, context.getString(R.string.quick_menu_system_settings))
        )
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun showError(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
