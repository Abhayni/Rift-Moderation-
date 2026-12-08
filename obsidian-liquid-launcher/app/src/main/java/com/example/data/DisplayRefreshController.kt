package com.example.data

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Choreographer
import android.view.Display
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class HardwareDisplayModeOption(
    val modeId: Int,
    val widthPx: Int,
    val heightPx: Int,
    val refreshRateHz: Float
) {
    val roundedHz: Int get() = refreshRateHz.roundToInt()
}

data class DisplayRefreshDiagnostics(
    val activeHz: Float = 60f,
    val supportedModes: List<HardwareDisplayModeOption> = emptyList(),
    val measuredFps: Float = 60f,
    val avgFrameTimeMs: Float = 16.6f,
    val supports90Hz: Boolean = false,
    val supports120Hz: Boolean = false,
    val supports144Hz: Boolean = false
)

class DisplayRefreshController(private val context: Context) {

    private val _diagnostics = MutableStateFlow(readDisplayModes())
    val diagnostics: StateFlow<DisplayRefreshDiagnostics> = _diagnostics.asStateFlow()

    private var sampling = false
    private var lastFrameNanos = 0L
    private val frameIntervalsMs = ArrayDeque<Float>(60)

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!sampling) return
            if (lastFrameNanos > 0L) {
                val dtMs = ((frameTimeNanos - lastFrameNanos) / 1_000_000f).coerceIn(1f, 200f)
                if (frameIntervalsMs.size >= 45) frameIntervalsMs.removeFirst()
                frameIntervalsMs.addLast(dtMs)
                val avg = frameIntervalsMs.average().toFloat().coerceAtLeast(1f)
                val fps = (1000f / avg).coerceIn(1f, 240f)
                _diagnostics.value = _diagnostics.value.copy(
                    measuredFps = fps,
                    avgFrameTimeMs = avg
                )
            }
            lastFrameNanos = frameTimeNanos
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun startSampling() {
        if (sampling) return
        sampling = true
        lastFrameNanos = 0L
        _diagnostics.value = readDisplayModes()
        runCatching { Choreographer.getInstance().postFrameCallback(frameCallback) }
    }

    fun stopSampling() {
        sampling = false
        runCatching { Choreographer.getInstance().removeFrameCallback(frameCallback) }
    }

    fun refreshModes() {
        val current = readDisplayModes()
        _diagnostics.value = _diagnostics.value.copy(
            activeHz = current.activeHz,
            supportedModes = current.supportedModes,
            supports90Hz = current.supports90Hz,
            supports120Hz = current.supports120Hz,
            supports144Hz = current.supports144Hz
        )
    }

    fun applyPreferredRefreshRate(activity: Activity, requestedHz: Int, explicitModeId: Int? = null): Boolean {
        val window = activity.window ?: return false
        val modes = readDisplayModes().supportedModes
        val targetMode = if (explicitModeId != null) {
            modes.firstOrNull { it.modeId == explicitModeId }
        } else {
            modes.minByOrNull { kotlin.math.abs(it.refreshRateHz - requestedHz) }
                ?.takeIf { kotlin.math.abs(it.refreshRateHz - requestedHz) <= 8f }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            runCatching {
                window.isFrameRatePowerSavingsBalanced = requestedHz <= 90
            }
        }
        return if (targetMode != null) {
            val lp = window.attributes
            lp.preferredDisplayModeId = targetMode.modeId
            window.attributes = lp
            refreshModes()
            true
        } else {
            false
        }
    }

    fun readDisplayModes(): DisplayRefreshDiagnostics {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val rawModes = display?.supportedModes?.map {
            HardwareDisplayModeOption(
                modeId = it.modeId,
                widthPx = it.physicalWidth,
                heightPx = it.physicalHeight,
                refreshRateHz = it.refreshRate
            )
        }?.distinctBy { "${it.widthPx}x${it.heightPx}@${it.roundedHz}" }
            ?.sortedByDescending { it.refreshRateHz }
            ?: emptyList()

        val activeRate = display?.mode?.refreshRate ?: 60f
        return DisplayRefreshDiagnostics(
            activeHz = activeRate,
            supportedModes = rawModes,
            measuredFps = activeRate,
            avgFrameTimeMs = (1000f / activeRate.coerceAtLeast(1f)),
            supports90Hz = rawModes.any { it.roundedHz in 85..95 },
            supports120Hz = rawModes.any { it.roundedHz in 115..125 },
            supports144Hz = rawModes.any { it.roundedHz >= 140 }
        )
    }
}
