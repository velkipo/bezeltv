package dev.velkipo.bezeltv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.res.AssetManager
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import dev.velkipo.bezeltv.data.apps.AppArtLoader
import dev.velkipo.bezeltv.data.apps.InstalledApp
import dev.velkipo.bezeltv.data.apps.InstalledAppsRepository
import dev.velkipo.bezeltv.data.art.CustomArtManager
import dev.velkipo.bezeltv.data.helper.HelperBridgeClient
import dev.velkipo.bezeltv.data.inputs.TvInputItem
import dev.velkipo.bezeltv.data.inputs.TvInputsRepository
import dev.velkipo.bezeltv.data.locale.LauncherLocaleManager
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import dev.velkipo.bezeltv.data.settings.LauncherPreferencesRepository
import dev.velkipo.bezeltv.data.settings.LauncherSettings
import dev.velkipo.bezeltv.ui.home.LauncherHomeScreen
import dev.velkipo.bezeltv.ui.theme.BezelTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Single launcher entry point for Android TV, Google TV, and FireOS.
 */
class MainActivity : ComponentActivity() {

    private lateinit var appsRepository: InstalledAppsRepository
    private lateinit var inputsRepository: TvInputsRepository
    private lateinit var artLoader: AppArtLoader
    private lateinit var customArtManager: CustomArtManager
    private lateinit var preferencesRepository: LauncherPreferencesRepository

    private val installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val tvInputs = MutableStateFlow<List<TvInputItem>>(emptyList())
    private val pendingExternalAction = MutableStateFlow<String?>(null)
    private val resumeTick = MutableStateFlow(0L)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            artLoader.clear()
            refreshSystemCatalogue()
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LauncherLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appsRepository = InstalledAppsRepository(applicationContext)
        inputsRepository = TvInputsRepository(applicationContext)
        artLoader = AppArtLoader(applicationContext)
        customArtManager = CustomArtManager(applicationContext)
        preferencesRepository = LauncherPreferencesRepository(applicationContext)
        if (BezelDebugLogger.isEnabled(applicationContext)) {
            BezelDebugLogger.installCrashHandler(applicationContext)
            BezelDebugLogger.log(
                applicationContext,
                "Session",
                "onCreate version=${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE}) action=${intent?.action}\n${BezelDebugLogger.describeInputEnvironment(applicationContext)}"
            )
        }

        registerPackageChanges()
        refreshSystemCatalogue()
        pendingExternalAction.value = intent?.action

        setContent {
            val apps by installedApps.collectAsState()
            val inputs by tvInputs.collectAsState()
            val externalAction by pendingExternalAction.collectAsState()
            val currentResumeTick by resumeTick.collectAsState()
            val rawSettings by preferencesRepository.settings.collectAsState(initial = null)
            val settingsLoaded = rawSettings != null
            val settings = rawSettings ?: LauncherSettings()
            var activeLocaleTag by remember {
                mutableStateOf(LauncherLocaleManager.getSavedLocaleTag(this))
            }
            val localizedContext = remember(activeLocaleTag) {
                val configContext = LauncherLocaleManager.createLocalizedContext(this@MainActivity, activeLocaleTag)
                object : ContextWrapper(this@MainActivity) {
                    override fun getResources(): Resources = configContext.resources
                    override fun getAssets(): AssetManager = configContext.assets
                }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                BezelTheme {
                    LauncherHomeScreen(
                        installedApps = apps,
                        tvInputs = inputs,
                        settings = settings,
                        settingsLoaded = settingsLoaded,
                        currentLocaleTag = activeLocaleTag,
                        externalAction = externalAction,
                        resumeTick = currentResumeTick,
                        onConsumeExternalAction = { pendingExternalAction.value = null },
                        onChangeLocale = { newTag ->
                            if (newTag != activeLocaleTag) {
                                BezelDebugLogger.log(
                                    applicationContext,
                                    "Locale",
                                    "Changed locale from '${activeLocaleTag.ifBlank { "system" }}' to '${newTag.ifBlank { "system" }}'"
                                )
                                LauncherLocaleManager.setLocaleTag(this@MainActivity, newTag)
                                activeLocaleTag = LauncherLocaleManager.getSavedLocaleTag(this@MainActivity)
                                artLoader.clear()
                                refreshSystemCatalogue()
                            }
                        },
                        artLoader = artLoader,
                        customArtManager = customArtManager,
                        preferencesRepository = preferencesRepository,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        BezelDebugLogger.log(applicationContext, "Lifecycle", "onNewIntent action=${intent.action}")
        pendingExternalAction.value = when (intent.action) {
            Intent.ACTION_MAIN -> "dev.velkipo.bezeltv.action.APPLY_HOME_FOCUS"
            else -> intent.action
        }
    }

    override fun onResume() {
        super.onResume()
        BezelDebugLogger.log(applicationContext, "Lifecycle", "onResume apps=${installedApps.value.size} inputs=${tvInputs.value.size}")
        resumeTick.value += 1L
        refreshSystemCatalogue()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            resumeTick.value += 1L
            lifecycleScope.launch(Dispatchers.IO) {
                val notified = HelperBridgeClient.notifyHomeFocused(applicationContext)
                BezelDebugLogger.log(applicationContext, "IPC", "notifyHomeFocused -> $notified")
            }
        }
    }

    override fun onStart() {
        super.onStart()
        BezelDebugLogger.log(applicationContext, "Lifecycle", "onStart")
    }

    override fun onStop() {
        BezelDebugLogger.log(applicationContext, "Lifecycle", "onStop")
        super.onStop()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        BezelDebugLogger.log(applicationContext, "Memory", "onTrimMemory level=$level")
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageReceiver) }
        artLoader.clear()
        super.onDestroy()
    }

    private fun refreshSystemCatalogue() {
        lifecycleScope.launch {
            installedApps.value = appsRepository.loadInstalledApps()
            tvInputs.value = inputsRepository.loadTvInputs()
        }
    }

    private fun registerPackageChanges() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}
