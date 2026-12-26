package com.example.engine

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.example.model.DeviceAnalysis
import com.example.model.DeviceOverride
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

object DeviceAnalyzer {

    fun analyze(
        context: Context,
        override: DeviceOverride = DeviceOverride(),
    ): DeviceAnalysis {
        val displayMetrics = context.resources.displayMetrics
        val config = context.resources.configuration

        // Physical screen resolution reliably across API 24–37+
        val (widthPx, heightPx) = readScreenResolution(context, displayMetrics)
        val minWidthPx = minOf(widthPx, heightPx)
        val densityDpi = displayMetrics.densityDpi.coerceAtLeast(120)
        val density = displayMetrics.density.coerceAtLeast(0.75f)

        // Native factory density & default smallest width (immune to Developer Options changes)
        val stableDensityDpi = DisplayMetrics.DENSITY_DEVICE_STABLE.takeIf { it >= 120 } ?: densityDpi
        val stableDensity = stableDensityDpi / 160f
        val defaultSmallestWidthDp = (minWidthPx / stableDensity).roundToInt().coerceAtLeast(240)

        // Optional forced density override readable on many Android builds when user alters Smallest width
        val forcedDensityDpi = readForcedDensityDpi(context)

        // Current live host smallest width (reflects user-modified Developer Options -> Smallest width)
        val detectedSmallestWidthDp = config.smallestScreenWidthDp
            .takeIf { it > 0 }
            ?: ((minWidthPx / density).roundToInt()).coerceAtLeast(240)

        val isHostDpiModified = abs(detectedSmallestWidthDp - defaultSmallestWidthDp) >= 8 ||
            (forcedDensityDpi != null && abs(forcedDensityDpi - stableDensityDpi) >= 4)

        // Physical PPI and diagonal inches from display metrics
        val (physicalPpi, screenInches) = computePhysicalDisplayGeometry(
            widthPx = widthPx,
            heightPx = heightPx,
            displayMetrics = displayMetrics,
            fallbackDpi = stableDensityDpi,
        )

        // Display refresh rate & max panel mode exclusively via DisplayManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val detectedRefreshRate = defaultDisplay?.refreshRate?.roundToInt()?.coerceIn(30, 240) ?: 60
        val maxSupportedRefreshRate = readMaxSupportedRefreshRate(defaultDisplay, detectedRefreshRate)

        // Memory & compute telemetry
        val memStats = readMemoryStats(context)
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val socName = readSocName()

        // Internal Android system settings (with safe fallbacks when restricted)
        val animStats = readAnimationScales(context)
        val pointerSpeed = readPointerSpeed(context)
        val longPressTimeoutMs = readLongPressTimeout(context)
        val fontScale = ((config.fontScale.takeIf { it > 0f } ?: 1.0f) * 100f).roundToInt() / 100f
        val displaySizeRatio = readDisplaySizeRatio(densityDpi)
        val formFactor = classifyFormFactor(defaultSmallestWidthDp, screenInches, widthPx, heightPx)

        val effectiveBaseDpi = if (override.enabled) {
            override.baseDpi.coerceIn(320, 720)
        } else {
            detectedSmallestWidthDp
        }

        val effectiveRefreshRate = if (override.enabled) {
            override.refreshRateHz.coerceIn(60, 144)
        } else {
            detectedRefreshRate
        }

        val safeMaxDpi = computeSafeMaxDpi(
            smallestWidthDp = if (override.enabled) effectiveBaseDpi else defaultSmallestWidthDp,
            totalRamGb = memStats.totalRamGb,
            isLowRam = memStats.isLowRam,
            widthPx = minWidthPx,
            cpuCores = cpuCores,
        )

        return DeviceAnalysis(
            brandModel = buildDeviceName(),
            androidVersion = Build.VERSION.RELEASE ?: "?",
            widthPx = widthPx,
            heightPx = heightPx,
            densityDpi = densityDpi,
            stableDensityDpi = stableDensityDpi,
            forcedDensityDpi = forcedDensityDpi,
            density = density,
            physicalPpi = physicalPpi,
            screenInches = screenInches,
            defaultSmallestWidthDp = defaultSmallestWidthDp,
            detectedSmallestWidthDp = detectedSmallestWidthDp,
            isHostDpiModified = isHostDpiModified,
            detectedRefreshRateHz = detectedRefreshRate,
            maxSupportedRefreshRateHz = maxSupportedRefreshRate,
            totalRamGb = memStats.totalRamGb,
            availRamGb = memStats.availRamGb,
            isLowRamDevice = memStats.isLowRam,
            cpuCores = cpuCores,
            socName = socName,
            animationScale = animStats.average,
            windowAnimScale = animStats.window,
            transitionAnimScale = animStats.transition,
            animatorDurationScale = animStats.animator,
            pointerSpeed = pointerSpeed,
            longPressTimeoutMs = longPressTimeoutMs,
            fontScale = fontScale,
            displaySizeRatio = displaySizeRatio,
            formFactor = formFactor,
            effectiveBaseDpi = effectiveBaseDpi,
            effectiveRefreshRateHz = effectiveRefreshRate,
            safeMaxDpi = safeMaxDpi,
            isManualOverrideActive = override.enabled,
            scanTimestampMs = System.currentTimeMillis(),
        )
    }

    private data class MemoryStats(
        val totalRamGb: Float,
        val availRamGb: Float,
        val isLowRam: Boolean,
    )

    private data class AnimationScales(
        val window: Float?,
        val transition: Float?,
        val animator: Float?,
        val average: Float?,
    )

    private fun readScreenResolution(context: Context, fallback: DisplayMetrics): Pair<Int, Int> {
        return try {
            val wm = context.getSystemService(WindowManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
                val bounds = wm.maximumWindowMetrics.bounds
                val w = bounds.width().coerceAtLeast(1)
                val h = bounds.height().coerceAtLeast(1)
                minOf(w, h) to maxOf(w, h)
            } else {
                val outMetrics = DisplayMetrics()
                @Suppress("DEPRECATION")
                wm?.defaultDisplay?.getRealMetrics(outMetrics)
                val w = outMetrics.widthPixels.takeIf { it > 0 } ?: fallback.widthPixels
                val h = outMetrics.heightPixels.takeIf { it > 0 } ?: fallback.heightPixels
                minOf(w, h) to maxOf(w, h)
            }
        } catch (_: Exception) {
            val w = fallback.widthPixels.coerceAtLeast(480)
            val h = fallback.heightPixels.coerceAtLeast(800)
            minOf(w, h) to maxOf(w, h)
        }
    }

    private fun computePhysicalDisplayGeometry(
        widthPx: Int,
        heightPx: Int,
        displayMetrics: DisplayMetrics,
        fallbackDpi: Int,
    ): Pair<Int, Float> {
        val xdpi = displayMetrics.xdpi.takeIf { it in 100f..900f } ?: fallbackDpi.toFloat()
        val ydpi = displayMetrics.ydpi.takeIf { it in 100f..900f } ?: fallbackDpi.toFloat()
        val physicalPpi = ((xdpi + ydpi) / 2f).roundToInt().coerceIn(120, 800)
        val widthIn = widthPx / xdpi
        val heightIn = heightPx / ydpi
        val rawInches = hypot(widthIn.toDouble(), heightIn.toDouble())
        val inches = if (rawInches in 3.0..18.0) {
            ((rawInches * 10.0).roundToInt() / 10.0).toFloat()
        } else {
            val diagPx = hypot(widthPx.toDouble(), heightPx.toDouble())
            ((diagPx / fallbackDpi * 10.0).roundToInt() / 10.0).toFloat().coerceIn(4.0f, 15.0f)
        }
        return physicalPpi to inches
    }

    private fun readMaxSupportedRefreshRate(display: Display?, activeHz: Int): Int {
        return try {
            val maxMode = display?.supportedModes
                ?.maxOfOrNull { it.refreshRate }
                ?.roundToInt()
                ?.coerceIn(30, 240)
            maxOf(maxMode ?: activeHz, activeHz)
        } catch (_: Exception) {
            activeHz
        }
    }

    private fun readMemoryStats(context: Context): MemoryStats {
        return try {
            val am = context.getSystemService(ActivityManager::class.java)
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            val totalGb = info.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
            val availGb = info.availMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
            val roundedTotal = if (totalGb > 0.5) ((totalGb * 10.0).roundToInt() / 10.0).toFloat() else 4.0f
            val roundedAvail = if (availGb > 0.1) ((availGb * 10.0).roundToInt() / 10.0).toFloat() else (roundedTotal * 0.45f)
            val isLowRam = (am?.isLowRamDevice == true) || roundedTotal < 3.2f
            MemoryStats(
                totalRamGb = roundedTotal,
                availRamGb = roundedAvail.coerceAtMost(roundedTotal),
                isLowRam = isLowRam,
            )
        } catch (_: Exception) {
            MemoryStats(totalRamGb = 4.0f, availRamGb = 2.0f, isLowRam = false)
        }
    }

    private fun readSocName(): String {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL?.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                ?: Build.HARDWARE
        } else {
            Build.HARDWARE
        }
        return raw?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown"
    }

    private fun readAnimationScales(context: Context): AnimationScales {
        val cr = context.contentResolver
        val w = runCatching { Settings.Global.getFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE) }.getOrNull()
        val t = runCatching { Settings.Global.getFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE) }.getOrNull()
        val a = runCatching { Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE) }.getOrNull()
        val present = listOfNotNull(w, t, a)
        val avg = if (present.isNotEmpty()) {
            ((present.average() * 100.0).roundToInt() / 100.0).toFloat()
        } else {
            null
        }
        return AnimationScales(window = w, transition = t, animator = a, average = avg)
    }

    private fun readPointerSpeed(context: Context): Int? {
        return try {
            Settings.System.getInt(context.contentResolver, "pointer_speed")
        } catch (_: Exception) {
            null
        }
    }

    private fun readLongPressTimeout(context: Context): Int? {
        return try {
            Settings.Secure.getInt(context.contentResolver, "long_press_timeout")
                .takeIf { it in 100..2000 }
        } catch (_: Exception) {
            android.view.ViewConfiguration.getLongPressTimeout().takeIf { it in 100..2000 }
        }
    }

    private fun readForcedDensityDpi(context: Context): Int? {
        return try {
            Settings.Secure.getString(context.contentResolver, "display_density_forced")
                ?.trim()
                ?.toIntOrNull()
                ?.takeIf { it in 120..1200 }
        } catch (_: Exception) {
            null
        }
    }

    private fun readDisplaySizeRatio(densityDpi: Int): Float? {
        return try {
            val stable = DisplayMetrics.DENSITY_DEVICE_STABLE
            if (stable > 0) {
                (((densityDpi.toFloat() / stable.toFloat()) * 100f).roundToInt() / 100f)
                    .coerceIn(0.5f, 2.0f)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun classifyFormFactor(
        smallestWidthDp: Int,
        screenInches: Float,
        widthPx: Int,
        heightPx: Int,
    ): String {
        val aspect = maxOf(widthPx, heightPx).toFloat() / minOf(widthPx, heightPx).coerceAtLeast(1).toFloat()
        return when {
            smallestWidthDp >= 600 || screenInches >= 7.8f -> "Tablet"
            aspect >= 2.15f -> "Tall"
            screenInches <= 5.8f || smallestWidthDp <= 360 -> "Compact"
            else -> "Standard"
        }
    }

    private fun computeSafeMaxDpi(
        smallestWidthDp: Int,
        totalRamGb: Float,
        isLowRam: Boolean,
        widthPx: Int,
        cpuCores: Int,
    ): Int {
        val ramCap = when {
            isLowRam || totalRamGb < 3.5f -> 600
            totalRamGb < 5.5f -> 720
            totalRamGb < 7.5f -> 860
            else -> 980
        }
        val resolutionBonus = when {
            widthPx >= 1200 -> 140
            widthPx >= 1000 -> 80
            else -> 0
        }
        val cpuBonus = if (cpuCores >= 8 && !isLowRam) 20 else 0
        val baseSafeFloor = (smallestWidthDp + 160).coerceAtLeast(540)
        return (ramCap + resolutionBonus + cpuBonus).coerceIn(baseSafeFloor, 1120)
    }

    private fun buildDeviceName(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        val model = Build.MODEL?.trim().orEmpty()
        return when {
            model.isEmpty() && manufacturer.isEmpty() -> "Android Device"
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model".trim()
        }
    }
}
