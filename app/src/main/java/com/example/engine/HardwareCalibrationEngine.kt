package com.example.engine

import com.example.model.CalculationMode
import com.example.model.DeviceAnalysis
import com.example.model.DpiOverrideSource
import com.example.model.HardwareCalibrationProfile
import com.example.model.InternalSettingTweak
import com.example.model.LoggerBufferBucket
import com.example.model.Playstyle
import com.example.model.SensiScale
import com.example.model.TweakStatus
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full Internal Settings Scanner & Calibration Engine for headshots.
 * Exclusively uses real hardware readings (default native DPI from DENSITY_DEVICE_STABLE
 * and live host/modified DPI from Configuration.smallestScreenWidthDp) alongside the
 * selected playstyle to compute headshot-locked Sensitivity, DPI, Fire Button size, and
 * Logger Buffer Size strictly mapped to Off, 64K, 256K, 1M, 4M, and 8M.
 */
object HardwareCalibrationEngine {

    private val bufferScoreAnchors: List<Pair<LoggerBufferBucket, Int>> = listOf(
        LoggerBufferBucket.OFF to 35,
        LoggerBufferBucket.K64 to 95,
        LoggerBufferBucket.K256 to 155,
        LoggerBufferBucket.M1 to 215,
        LoggerBufferBucket.M4 to 280,
        LoggerBufferBucket.M8 to 350,
    )

    fun analyze(
        device: DeviceAnalysis,
        playstyle: Playstyle,
        scale: SensiScale,
        activeDpi: Int = device.detectedSmallestWidthDp,
    ): HardwareCalibrationProfile {
        val score = computeHardwareScore(device)
        val tierLabel = when {
            score >= 82 -> "Flagship"
            score >= 64 -> "Performance"
            score >= 44 -> "Mid-Range"
            device.isLowRamDevice || device.totalRamGb < 3.5f -> "Entry / Low-RAM"
            else -> "Entry"
        }

        val originalDefaultDpi = device.defaultSmallestWidthDp.coerceIn(
            CalibrationEngine.MIN_DPI,
            CalibrationEngine.MAX_DPI,
        )
        val hostCurrentDpi = device.detectedSmallestWidthDp.coerceIn(
            CalibrationEngine.MIN_DPI,
            CalibrationEngine.MAX_DPI,
        )
        val clampedActiveDpi = activeDpi.coerceIn(
            CalibrationEngine.MIN_DPI,
            CalibrationEngine.MAX_DPI,
        )

        val aligned = CalibrationEngine.calculate(
            mode = CalculationMode.FROM_DPI,
            scale = scale,
            playstyle = playstyle,
            inputSensi = CalibrationEngine.DEFAULT_SENSI_200,
            inputDpi = clampedActiveDpi,
            device = device,
            customDpiOverride = clampedActiveDpi,
            dpiSource = when {
                clampedActiveDpi == hostCurrentDpi && device.isHostDpiModified -> DpiOverrideSource.HOST_MODIFIED
                clampedActiveDpi == originalDefaultDpi -> DpiOverrideSource.DEFAULT_SCAN
                else -> DpiOverrideSource.MODE
            },
        )

        val tweaks = buildTweaks(
            device = device,
            alignedBuffer = aligned.bufferBucket,
            originalDefaultDpi = originalDefaultDpi,
            hostCurrentDpi = hostCurrentDpi,
        )

        val advisories = tweaks
            .filter { it.status == TweakStatus.NEEDS_TWEAK }
            .map { "${it.title}: ${it.currentValue} → ${it.targetValue}" }

        return HardwareCalibrationProfile(
            hardwareScore = score,
            tierLabel = tierLabel,
            originalDefaultDpi = originalDefaultDpi,
            hostCurrentDpi = hostCurrentDpi,
            isHostDpiModified = device.isHostDpiModified,
            alignedGeneral = aligned.scopes.general,
            alignedRedDot = aligned.scopes.redDot,
            alignedFireButtonPercent = aligned.fireButton.percent,
            alignedFireButtonDp = aligned.fireButton.sizeDp,
            alignedBufferBucket = aligned.bufferBucket,
            tweaks = tweaks,
            advisories = advisories,
        )
    }

    private fun computeHardwareScore(device: DeviceAnalysis): Int {
        val refreshPts = when {
            device.effectiveRefreshRateHz >= 144 -> 28
            device.effectiveRefreshRateHz >= 120 -> 24
            device.effectiveRefreshRateHz >= 90 -> 18
            device.effectiveRefreshRateHz >= 60 -> 10
            else -> 6
        }
        val ramPts = when {
            device.isLowRamDevice -> 4
            device.totalRamGb < 3.5f -> 8
            device.totalRamGb < 5.5f -> 14
            device.totalRamGb < 7.5f -> 19
            device.totalRamGb < 11.0f -> 23
            else -> 26
        }
        val cpuPts = when {
            device.cpuCores >= 8 -> 16
            device.cpuCores >= 6 -> 12
            device.cpuCores >= 4 -> 8
            else -> 5
        }
        val minRes = minOf(device.widthPx, device.heightPx)
        val resPts = when {
            minRes >= 1400 -> 16
            minRes >= 1200 -> 14
            minRes >= 1000 -> 11
            minRes >= 700 -> 7
            else -> 4
        }
        val animPts = when {
            device.animationScale == null -> 5
            device.animationScale <= 0.5f -> 8
            device.animationScale <= 1.0f -> 5
            else -> 2
        }
        val ptrPts = when {
            device.pointerSpeed == null -> 4
            device.pointerSpeed >= 2 -> 6
            device.pointerSpeed >= 0 -> 4
            else -> 2
        }
        return (refreshPts + ramPts + cpuPts + resPts + animPts + ptrPts).coerceIn(10, 100)
    }

    private fun buildTweaks(
        device: DeviceAnalysis,
        alignedBuffer: LoggerBufferBucket,
        originalDefaultDpi: Int,
        hostCurrentDpi: Int,
    ): List<InternalSettingTweak> {
        val list = mutableListOf<InternalSettingTweak>()

        // 1. Host DPI (Default vs User-Modified Smallest Width)
        if (device.isHostDpiModified) {
            val delta = hostCurrentDpi - originalDefaultDpi
            val deltaLabel = if (delta >= 0) "+$delta" else "$delta"
            val overSafeMax = hostCurrentDpi > device.safeMaxDpi
            list.add(
                InternalSettingTweak(
                    id = "host_dpi",
                    title = "Host DPI (Smallest Width)",
                    currentValue = "$hostCurrentDpi dp ($deltaLabel vs $originalDefaultDpi default)",
                    targetValue = if (overSafeMax) "≤ ${device.safeMaxDpi} dp safe" else "Calibrated live",
                    reason = if (overSafeMax) {
                        "User-modified DPI exceeds safe ceiling (${device.safeMaxDpi} dp); lower slightly to prevent UI glitches."
                    } else {
                        "User-modified host DPI detected and factored directly into sensitivity, fire button & buffer."
                    },
                    status = if (overSafeMax) TweakStatus.NEEDS_TWEAK else TweakStatus.INFO,
                ),
            )
        } else {
            list.add(
                InternalSettingTweak(
                    id = "host_dpi",
                    title = "Host DPI (Smallest Width)",
                    currentValue = "$hostCurrentDpi dp (Default)",
                    targetValue = "Native $originalDefaultDpi dp",
                    reason = "Running at factory default smallest width; engine matches native touch scaling.",
                    status = TweakStatus.OPTIMAL,
                ),
            )
        }

        // 2. Display Refresh Rate
        val maxHz = device.maxSupportedRefreshRateHz
        val activeHz = device.detectedRefreshRateHz
        if (!device.isManualOverrideActive && maxHz > activeHz + 5) {
            list.add(
                InternalSettingTweak(
                    id = "refresh_rate",
                    title = "Refresh Rate",
                    currentValue = "${activeHz}Hz",
                    targetValue = "${maxHz}Hz",
                    reason = "Enable high refresh rate in Display settings for cleaner drag tracking.",
                    status = TweakStatus.NEEDS_TWEAK,
                ),
            )
        } else {
            list.add(
                InternalSettingTweak(
                    id = "refresh_rate",
                    title = "Refresh Rate",
                    currentValue = "${device.effectiveRefreshRateHz}Hz",
                    targetValue = "${maxOf(maxHz, device.effectiveRefreshRateHz)}Hz",
                    reason = "Running at maximum detected panel refresh rate.",
                    status = TweakStatus.OPTIMAL,
                ),
            )
        }

        // 3. Animation Scales (Window / Transition / Animator)
        val animAvg = device.animationScale
        if (animAvg != null) {
            val parts = listOfNotNull(
                device.windowAnimScale?.let { "${it}x" },
                device.transitionAnimScale?.let { "${it}x" },
                device.animatorDurationScale?.let { "${it}x" },
            )
            val currentLabel = if (parts.size == 3) parts.joinToString("/") else "${animAvg}x avg"
            val needsTweak = animAvg > 0.5f ||
                (device.windowAnimScale ?: 0f) > 0.5f ||
                (device.transitionAnimScale ?: 0f) > 0.5f ||
                (device.animatorDurationScale ?: 0f) > 0.5f
            list.add(
                InternalSettingTweak(
                    id = "animation_scale",
                    title = "Animation Scales",
                    currentValue = currentLabel,
                    targetValue = "0.5x / Off",
                    reason = if (needsTweak) {
                        "Lower Window, Transition & Animator scales in Developer Options for faster response."
                    } else {
                        "Animation scales are already tuned low for minimal UI overhead."
                    },
                    status = if (needsTweak) TweakStatus.NEEDS_TWEAK else TweakStatus.OPTIMAL,
                ),
            )
        } else {
            list.add(
                InternalSettingTweak(
                    id = "animation_scale",
                    title = "Animation Scales",
                    currentValue = "Restricted",
                    targetValue = "0.5x / Off",
                    reason = "Verify Window, Transition & Animator scales inside Developer Options.",
                    status = TweakStatus.INFO,
                ),
            )
        }

        // 4. Pointer Speed
        val ptr = device.pointerSpeed
        if (ptr != null) {
            val status = when {
                ptr < 0 -> TweakStatus.NEEDS_TWEAK
                ptr < 2 -> TweakStatus.INFO
                else -> TweakStatus.OPTIMAL
            }
            list.add(
                InternalSettingTweak(
                    id = "pointer_speed",
                    title = "Pointer Speed",
                    currentValue = ptr.toString(),
                    targetValue = "+2 to +4",
                    reason = when (status) {
                        TweakStatus.NEEDS_TWEAK -> "Negative pointer speed slows upward flick drag velocity."
                        TweakStatus.INFO -> "Slightly increasing pointer speed tightens quick headshot snaps."
                        TweakStatus.OPTIMAL -> "Pointer velocity is well-tuned for rapid target tracking."
                    },
                    status = status,
                ),
            )
        } else {
            list.add(
                InternalSettingTweak(
                    id = "pointer_speed",
                    title = "Pointer Speed",
                    currentValue = "Restricted",
                    targetValue = "+2 to +4",
                    reason = "Check System → Languages & Input → Pointer Speed for crisp drags.",
                    status = TweakStatus.INFO,
                ),
            )
        }

        // 5. Touch & Hold Delay (Long-Press Timeout)
        val lpMs = device.longPressTimeoutMs
        if (lpMs != null) {
            val needsTweak = lpMs > 300
            list.add(
                InternalSettingTweak(
                    id = "long_press",
                    title = "Touch & Hold Delay",
                    currentValue = "${lpMs}ms",
                    targetValue = "Short (~200–300ms)",
                    reason = if (needsTweak) {
                        "Switch Touch & Hold Delay to Short in Accessibility for snappier taps."
                    } else {
                        "Touch & hold latency is already configured short."
                    },
                    status = if (needsTweak) TweakStatus.NEEDS_TWEAK else TweakStatus.OPTIMAL,
                ),
            )
        }

        // 6. Logger Buffer Size (strictly Off, 64K, 256K, 1M, 4M, 8M)
        list.add(
            InternalSettingTweak(
                id = "logger_buffer",
                title = "Logger Buffer Size",
                currentValue = "Dev Options",
                targetValue = alignedBuffer.displayLabel,
                reason = "Set Logger buffer sizes in Developer Options to ${alignedBuffer.displayLabel} to align with active DPI & playstyle.",
                status = TweakStatus.INFO,
            ),
        )

        // 7. RAM / Low-RAM Headroom
        val lowHeadroom = device.isLowRamDevice || device.totalRamGb < 3.5f || device.availRamGb < 1.5f
        list.add(
            InternalSettingTweak(
                id = "ram_headroom",
                title = "Memory Headroom",
                currentValue = "${device.availRamGb} / ${device.totalRamGb} GB",
                targetValue = if (lowHeadroom) "Free background apps" else "Optimal",
                reason = if (lowHeadroom) {
                    "Close background apps before launching to prevent frame drops and touch stalls."
                } else {
                    "Sufficient free RAM for stable high-FPS headshot registration."
                },
                status = if (lowHeadroom) TweakStatus.NEEDS_TWEAK else TweakStatus.OPTIMAL,
            ),
        )

        return list.sortedBy {
            when (it.status) {
                TweakStatus.NEEDS_TWEAK -> 0
                TweakStatus.INFO -> 1
                TweakStatus.OPTIMAL -> 2
            }
        }
    }

    fun snapToNearestBufferPreset(responseIndex: Int): LoggerBufferBucket {
        return bufferScoreAnchors.minByOrNull { (_, anchor) -> abs(responseIndex - anchor) }?.first
            ?: LoggerBufferBucket.K256
    }
}
