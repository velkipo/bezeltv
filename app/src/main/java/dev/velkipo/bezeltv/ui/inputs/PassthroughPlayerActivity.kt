package dev.velkipo.bezeltv.ui.inputs

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.tv.TvContract
import android.media.tv.TvView
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.velkipo.bezeltv.R
import dev.velkipo.bezeltv.data.logging.BezelDebugLogger
import dev.velkipo.bezeltv.data.system.SystemActions

/**
 * Clean-room fullscreen [TvView] host for hardware passthrough TV inputs (HDMI, Composite, etc.).
 * Keeps BezelTV strictly at zero permissions while tuning physical ports natively without a chooser.
 */
class PassthroughPlayerActivity : ComponentActivity() {

    private var tvView: TvView? = null
    private var currentInputId: String? = null
    private var displayLabel: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val inputId = intent?.getStringExtra(EXTRA_INPUT_ID).orEmpty()
        displayLabel = intent?.getStringExtra(EXTRA_LABEL).orEmpty().ifBlank { inputId }
        if (inputId.isBlank()) {
            finish()
            return
        }
        currentInputId = inputId

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        val player = TvView(this).apply {
            setBackgroundColor(Color.BLACK)
            setCallback(
                object : TvView.TvInputCallback() {
                    override fun onConnectionFailed(failedId: String) {
                        BezelDebugLogger.log(this@PassthroughPlayerActivity, "Passthrough", "Connection failed id=$failedId")
                        handleTuneError()
                    }

                    override fun onDisconnected(disconnectedId: String) {
                        BezelDebugLogger.log(this@PassthroughPlayerActivity, "Passthrough", "Disconnected id=$disconnectedId")
                        finish()
                    }
                }
            )
        }
        tvView = player

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(
                player,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        val inputId = currentInputId ?: return
        val player = tvView ?: return
        val channelUri = runCatching {
            TvContract.buildChannelUriForPassthroughInput(inputId)
        }.getOrNull()
        if (channelUri == null) {
            BezelDebugLogger.log(this, "Passthrough", "Null channelUri for id=$inputId")
            handleTuneError()
            return
        }
        BezelDebugLogger.log(this, "Passthrough", "Tuning id=$inputId label=$displayLabel")
        runCatching {
            player.tune(inputId, channelUri)
        }.onFailure { err ->
            BezelDebugLogger.log(this, "Passthrough", "Tune exception for id=$inputId", err)
            handleTuneError()
        }
    }

    override fun onPause() {
        runCatching { tvView?.reset() }
        super.onPause()
    }

    override fun onDestroy() {
        runCatching { tvView?.reset() }
        tvView = null
        super.onDestroy()
    }

    private fun handleTuneError() {
        if (isFinishing || isDestroyed) return
        val message = if (SystemActions.isFireOs(this)) {
            getString(R.string.error_inputs_fireos_hdmi)
        } else {
            getString(R.string.error_cannot_open, displayLabel)
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finish()
    }

    companion object {
        private const val EXTRA_INPUT_ID = "dev.velkipo.bezeltv.extra.TV_INPUT_ID"
        private const val EXTRA_LABEL = "dev.velkipo.bezeltv.extra.TV_INPUT_LABEL"

        fun createIntent(context: Context, inputId: String, displayLabel: String): Intent {
            return Intent(context, PassthroughPlayerActivity::class.java).apply {
                putExtra(EXTRA_INPUT_ID, inputId)
                putExtra(EXTRA_LABEL, displayLabel)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
