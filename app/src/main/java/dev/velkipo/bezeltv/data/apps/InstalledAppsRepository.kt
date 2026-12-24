package dev.velkipo.bezeltv.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import dev.velkipo.bezeltv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator

/**
 * Loads installed launchable applications directly from the Android system via [PackageManager],
 * strictly offline and without distributing third-party logos in the APK.
 */
class InstalledAppsRepository(context: Context) {

    private val packageManager: PackageManager = context.packageManager

    suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val leanbackResolved = queryCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val standardResolved = queryCategory(Intent.CATEGORY_LAUNCHER)

        val leanbackApps = leanbackResolved.mapNotNull { info -> toInstalledApp(info, isLeanback = true) }
        val standardApps = standardResolved.mapNotNull { info -> toInstalledApp(info, isLeanback = false) }

        val extraExcluded = if (BuildConfig.BUILD_TYPE == "screenshots") {
            SCREENSHOTS_EXTRA_EXCLUDED_PACKAGES
        } else {
            emptySet()
        }
        mergeAndSortApps(
            leanbackApps = leanbackApps,
            standardApps = standardApps,
            excludedPackage = BuildConfig.APPLICATION_ID,
            excludedPackages = setOf(BuildConfig.APPLICATION_ID) +
                PERMANENTLY_EXCLUDED_PACKAGES +
                extraExcluded
        )
    }

    private fun queryCategory(category: String): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
    }

    private fun toInstalledApp(info: ResolveInfo, isLeanback: Boolean): InstalledApp? {
        val activityInfo = info.activityInfo ?: return null
        val packageName = activityInfo.packageName ?: return null
        val activityName = activityInfo.name ?: return null
        val label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
            .ifEmpty { packageName }
        return InstalledApp(
            packageName = packageName,
            activityName = activityName,
            label = label,
            isLeanback = isLeanback
        )
    }

    companion object {
        val PERMANENTLY_EXCLUDED_PACKAGES: Set<String> = setOf(
            "dev.velkipo.bezeltv.helper",
            "dev.velkipo.bezeltv.helper.debug",
            "dev.velkipo.bezeltv.helper.screenshots"
        )

        private val SCREENSHOTS_EXTRA_EXCLUDED_PACKAGES: Set<String> = setOf(
            "dev.velkipo.bezeltv",
            "dev.velkipo.bezeltv.debug"
        )

        /**
         * Deduplicates Leanback and standard launcher entries by package name (preferring Leanback),
         * excludes [excludedPackage] and [PERMANENTLY_EXCLUDED_PACKAGES], and sorts alphabetically.
         */
        fun mergeAndSortApps(
            leanbackApps: List<InstalledApp>,
            standardApps: List<InstalledApp>,
            excludedPackage: String,
            excludedPackages: Set<String> = setOf(excludedPackage) + PERMANENTLY_EXCLUDED_PACKAGES
        ): List<InstalledApp> {
            val byPackage = LinkedHashMap<String, InstalledApp>()
            for (app in leanbackApps) {
                if (app.packageName !in excludedPackages && !byPackage.containsKey(app.packageName)) {
                    byPackage[app.packageName] = app
                }
            }
            for (app in standardApps) {
                if (app.packageName !in excludedPackages && !byPackage.containsKey(app.packageName)) {
                    byPackage[app.packageName] = app
                }
            }
            val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
            return byPackage.values.sortedWith { a, b ->
                val cmp = collator.compare(a.label, b.label)
                if (cmp != 0) cmp else a.packageName.compareTo(b.packageName)
            }
        }
    }
}
