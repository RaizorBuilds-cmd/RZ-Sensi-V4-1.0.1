package com.example.engine

import com.example.model.AppliedProfileOverride
import com.example.model.CalculationMode
import com.example.model.CalibrationPreset
import com.example.model.CalibrationResult
import com.example.model.DeviceAnalysis
import com.example.model.DpiOverrideSource
import com.example.model.FireButtonRecommendation
import com.example.model.LoggerBufferBucket
import com.example.model.Playstyle
import com.example.model.ScopeSensitivity
import com.example.model.SensiScale
import com.example.model.StabilityRating
import kotlin.math.abs
import kotlin.math.roundToInt

object CalibrationEngine {

    const val MIN_DPI = 320
    const val MAX_DPI = 1200
    const val DEFAULT_DPI = 640
    const val DEFAULT_SENSI_200 = 186
    const val DEFAULT_RED_DOT_200 = 172

    // Discrete score anchors strictly mapping to Off, 64K, 256K, 1M, 4M, and 8M
    private val bufferScoreAnchors: List<Pair<LoggerBufferBucket, Int>> = listOf(
        LoggerBufferBucket.OFF to 35,
        LoggerBufferBucket.K64 to 95,
        LoggerBufferBucket.K256 to 155,
        LoggerBufferBucket.M1 to 215,
        LoggerBufferBucket.M4 to 280,
        LoggerBufferBucket.M8 to 350,
    )

    val presets: List<CalibrationPreset> = listOf(
        CalibrationPreset(
            id = "one_tap_pro",
            name = "One-Tap",
            tag = "Headshot",
            sensi200 = 194,
            redDot200 = 182,
            dpi = 660,
            mode = CalculationMode.BOTH_TO_BUFFER,
            playstyle = Playstyle.ONE_TAP,
        ),
        CalibrationPreset(
            id = "rusher_fast",
            name = "Rusher",
            tag = "Close Range",
            sensi200 = 188,
            redDot200 = 170,
            dpi = 640,
            mode = CalculationMode.BOTH_TO_BUFFER,
            playstyle = Playstyle.RUSHER,
        ),
        CalibrationPreset(
            id = "balanced",
            name = "Balanced",
            tag = "All-Rounder",
            sensi200 = 172,
            redDot200 = 156,
            dpi = 580,
            mode = CalculationMode.BOTH_TO_BUFFER,
            playstyle = Playstyle.BALANCED,
        ),
        CalibrationPreset(
            id = "sniper_precision",
            name = "AWM Pro",
            tag = "Long Range",
            sensi200 = 144,
            redDot200 = 122,
            dpi = 480,
            mode = CalculationMode.FROM_SENSITIVITY,
            playstyle = Playstyle.SNIPER,
        ),
        CalibrationPreset(
            id = "smooth_3gb",
            name = "Low-RAM",
            tag = "Device-Safe",
            sensi200 = 160,
            redDot200 = 144,
            dpi = 440,
            mode = CalculationMode.FROM_DPI,
            playstyle = Playstyle.BALANCED,
        ),
    )

    fun calculate(
        mode: CalculationMode,
        scale: SensiScale,
        playstyle: Playstyle = Playstyle.ONE_TAP,
        inputSensi: Int,
        inputDpi: Int,
        inputRedDot: Int = (inputSensi * playstyle.redDotFactor).roundToInt(),
        device: DeviceAnalysis = DeviceAnalysis(),
        customDpiOverride: Int? = null,
        dpiSource: DpiOverrideSource = if (customDpiOverride != null) DpiOverrideSource.MODE else DpiOverrideSource.AUTO,
        lockedBufferBucket: LoggerBufferBucket? = null,
        appliedProfileOverride: AppliedProfileOverride? = null,
        preserveInputSensi: Boolean = false,
    ): CalibrationResult {
        val clampedSensiInput = inputSensi.coerceIn(0, scale.max)
        val clampedRedDotInput = inputRedDot.coerceIn(0, scale.max)
        val clampedDpiInput = (customDpiOverride ?: inputDpi).coerceIn(MIN_DPI, MAX_DPI)

        val baseSw = if (device.isManualOverrideActive) {
            device.effectiveBaseDpi.coerceIn(320, 720)
        } else {
            device.defaultSmallestWidthDp.coerceIn(320, 720)
        }
        val refreshFactor = when {
            device.effectiveRefreshRateHz >= 144 -> 0.96f
            device.effectiveRefreshRateHz >= 120 -> 0.97f
            device.effectiveRefreshRateHz >= 90 -> 0.99f
            else -> 1.00f
        }
        val refreshBufferBoost = when {
            device.effectiveRefreshRateHz >= 144 -> 1.16f
            device.effectiveRefreshRateHz >= 120 -> 1.12f
            device.effectiveRefreshRateHz >= 90 -> 1.05f
            else -> 1.00f
        }
        val ramFactor = when {
            device.isLowRamDevice -> 0.78f
            device.totalRamGb < 3.5f -> 0.88f
            device.totalRamGb < 5.5f -> 0.96f
            device.totalRamGb >= 7.5f -> 1.05f
            else -> 1.00f
        }
        val resolutionScale = (baseSw.toFloat() / 411f).coerceIn(0.86f, 1.24f)

        // Internal settings calibration trims for optimal headshot registration
        val animSensiTrim = when {
            device.animationScale == null -> 1.00f
            device.animationScale > 1.0f -> 1.02f
            device.animationScale <= 0.25f -> 0.99f
            else -> 1.00f
        }
        val ptrSensiTrim = when {
            device.pointerSpeed == null -> 1.00f
            device.pointerSpeed < 0 -> 1.03f
            device.pointerSpeed >= 4 -> 0.97f
            device.pointerSpeed >= 2 -> 0.99f
            else -> 1.00f
        }
        val ppiSensiTrim = when {
            device.physicalPpi >= 480 -> 0.98f
            device.physicalPpi <= 280 -> 1.03f
            else -> 1.00f
        }
        val touchDelayBufferTrim = when {
            device.longPressTimeoutMs == null -> 1.00f
            device.longPressTimeoutMs > 400 -> 0.96f
            device.longPressTimeoutMs <= 250 -> 1.03f
            else -> 1.00f
        }
        val internalSensiTrim = animSensiTrim * ptrSensiTrim * ppiSensiTrim

        val effectiveSensi: Int
        val effectiveRedDot: Int
        val rawDpi: Int
        var isDpiCappedSafe = false

        when (mode) {
            CalculationMode.FROM_SENSITIVITY -> {
                effectiveSensi = clampedSensiInput.coerceAtLeast(1)
                effectiveRedDot = clampedRedDotInput
                if (customDpiOverride != null) {
                    rawDpi = customDpiOverride.coerceIn(MIN_DPI, MAX_DPI)
                    isDpiCappedSafe = rawDpi > device.safeMaxDpi
                } else {
                    val sNorm = ((effectiveSensi * 0.60f) + (effectiveRedDot * 0.40f)) / scale.max.toFloat()
                    // Headshot-calibrated inverse curve using both General and Red Dot sensitivities
                    val targetDpi = ((baseSw + 440f) - (sNorm * 320f) + playstyle.dpiBias) *
                        (if (device.effectiveRefreshRateHz >= 120) 1.04f else 1.0f)
                    val rounded = targetDpi.roundToInt().coerceIn(MIN_DPI, MAX_DPI)
                    if (rounded > device.safeMaxDpi) {
                        rawDpi = device.safeMaxDpi
                        isDpiCappedSafe = true
                    } else {
                        rawDpi = rounded
                    }
                }
            }

            CalculationMode.FROM_DPI -> {
                rawDpi = clampedDpiInput
                isDpiCappedSafe = rawDpi > device.safeMaxDpi
                if (preserveInputSensi) {
                    effectiveSensi = clampedSensiInput
                    effectiveRedDot = clampedRedDotInput
                } else {
                    val dpiNorm = ((rawDpi - MIN_DPI).toFloat() / (MAX_DPI - MIN_DPI).toFloat())
                        .coerceIn(0f, 1f)
                    // Headshot-tuned range aligned to internal settings keeps vertical drag crisp
                    val baseSensiNorm = (0.98f - dpiNorm * 0.34f) *
                        playstyle.sensiMultiplier *
                        refreshFactor *
                        internalSensiTrim *
                        (1f / resolutionScale).coerceIn(0.93f, 1.07f)
                    effectiveSensi = (baseSensiNorm * scale.max.toFloat())
                        .roundToInt()
                        .coerceIn(10, scale.max)
                    effectiveRedDot = (effectiveSensi * playstyle.redDotFactor)
                        .roundToInt()
                        .coerceIn(0, scale.max)
                }
            }

            CalculationMode.BOTH_TO_BUFFER -> {
                // Keep exact user-entered General, Red Dot, and DPI unchanged
                effectiveSensi = clampedSensiInput
                effectiveRedDot = clampedRedDotInput
                rawDpi = clampedDpiInput
                isDpiCappedSafe = rawDpi > device.safeMaxDpi
            }
        }

        val general200 = (effectiveSensi.toFloat() / scale.max.toFloat()) * 200f
        val redDot200 = (effectiveRedDot.toFloat() / scale.max.toFloat()) * 200f

        val combinedSensi200 = if (mode == CalculationMode.BOTH_TO_BUFFER) {
            (general200 * 0.60f) + (redDot200 * 0.40f)
        } else {
            (general200 * 0.72f) + (redDot200 * 0.28f)
        }

        val responseIndex = (
            combinedSensi200 *
                (rawDpi.toFloat() / baseSw.toFloat()) *
                refreshBufferBoost *
                ramFactor *
                touchDelayBufferTrim
            ).roundToInt().coerceAtLeast(0)

        val autoBufferBucket = snapToNearestBufferPreset(responseIndex)
        val bufferBucket = lockedBufferBucket ?: appliedProfileOverride?.bufferBucket ?: autoBufferBucket
        val isBufferLocked = lockedBufferBucket != null || appliedProfileOverride != null

        val normalizedLoad = if (isBufferLocked) {
            bucketNormalizedLoad(bufferBucket)
        } else {
            (responseIndex / 380f).coerceIn(0.06f, 1f)
        }

        val resolvedDpiSource = when {
            dpiSource == DpiOverrideSource.HOST_MODIFIED -> DpiOverrideSource.HOST_MODIFIED
            dpiSource == DpiOverrideSource.DEFAULT_SCAN -> DpiOverrideSource.DEFAULT_SCAN
            customDpiOverride != null -> dpiSource
            else -> DpiOverrideSource.AUTO
        }

        val (stability, tip) = evaluateStability(
            mode = mode,
            playstyle = playstyle,
            combinedSensi200 = combinedSensi200,
            dpi = rawDpi,
            safeMaxDpi = device.safeMaxDpi,
            isDpiCappedSafe = isDpiCappedSafe,
            hasCustomDpi = customDpiOverride != null,
            isBufferLocked = isBufferLocked,
            dpiSource = resolvedDpiSource,
            refreshHz = device.effectiveRefreshRateHz,
            bufferBucket = bufferBucket,
        )

        val scopes = if (appliedProfileOverride != null) {
            ScopeSensitivity(
                general = effectiveSensi,
                redDot = effectiveRedDot,
                scope2x = convertScale(appliedProfileOverride.scope2x, appliedProfileOverride.scale, scale),
                scope4x = convertScale(appliedProfileOverride.scope4x, appliedProfileOverride.scale, scale),
                sniperScope = convertScale(appliedProfileOverride.sniperScope, appliedProfileOverride.scale, scale),
                freeLook = convertScale(appliedProfileOverride.freeLook, appliedProfileOverride.scale, scale),
            )
        } else {
            computeScopes(
                general = effectiveSensi,
                maxScale = scale.max,
                playstyle = playstyle,
                redDotOverride = if (mode == CalculationMode.BOTH_TO_BUFFER || mode == CalculationMode.FROM_SENSITIVITY || preserveInputSensi) {
                    effectiveRedDot
                } else {
                    null
                },
            )
        }

        val fireButton = if (appliedProfileOverride != null) {
            FireButtonRecommendation(
                percent = appliedProfileOverride.fireButtonPercent,
                sizeDp = appliedProfileOverride.fireButtonDp,
            )
        } else {
            computeFireButton(
                playstyle = playstyle,
                dpi = rawDpi,
                general200 = general200,
                baseSwDp = baseSw,
            )
        }

        return CalibrationResult(
            mode = mode,
            scale = scale,
            playstyle = playstyle,
            effectiveSensitivity = effectiveSensi,
            effectiveDpi = rawDpi,
            safeMaxDpi = device.safeMaxDpi,
            isDpiCappedSafe = isDpiCappedSafe,
            bufferBucket = bufferBucket,
            isBufferLocked = isBufferLocked,
            dpiSource = resolvedDpiSource,
            responseIndex = responseIndex,
            normalizedLoad = normalizedLoad,
            stability = stability,
            tip = tip,
            scopes = scopes,
            fireButton = fireButton,
        )
    }

    private fun bucketNormalizedLoad(bucket: LoggerBufferBucket): Float = when (bucket) {
        LoggerBufferBucket.OFF -> 0.08f
        LoggerBufferBucket.K64 -> 0.24f
        LoggerBufferBucket.K256 -> 0.42f
        LoggerBufferBucket.M1 -> 0.62f
        LoggerBufferBucket.M4 -> 0.82f
        LoggerBufferBucket.M8 -> 1.0f
    }

    private fun snapToNearestBufferPreset(responseIndex: Int): LoggerBufferBucket {
        return bufferScoreAnchors.minByOrNull { (_, anchor) -> abs(responseIndex - anchor) }?.first
            ?: LoggerBufferBucket.K256
    }

    private fun evaluateStability(
        mode: CalculationMode,
        playstyle: Playstyle,
        combinedSensi200: Float,
        dpi: Int,
        safeMaxDpi: Int,
        isDpiCappedSafe: Boolean,
        hasCustomDpi: Boolean,
        isBufferLocked: Boolean,
        dpiSource: DpiOverrideSource,
        refreshHz: Int,
        bufferBucket: LoggerBufferBucket,
    ): Pair<StabilityRating, String> {
        val customNote = when {
            dpiSource == DpiOverrideSource.AI_PROFILE -> " (tuned profile)"
            dpiSource == DpiOverrideSource.HOST_MODIFIED -> " (host modified DPI)"
            dpiSource == DpiOverrideSource.DEFAULT_SCAN -> " (default DPI)"
            dpiSource == DpiOverrideSource.PRESET -> " (preset)"
            hasCustomDpi -> " (custom DPI)"
            else -> ""
        }
        val bufferSuffix = if (isBufferLocked) " Buffer locked: ${bufferBucket.displayLabel}." else " Buffer: ${bufferBucket.displayLabel}."
        return when {
            dpiSource == DpiOverrideSource.AI_PROFILE -> StabilityRating.OPTIMAL to
                "Applied ${playstyle.label} profile on ${refreshHz}Hz.$bufferSuffix"

            dpiSource == DpiOverrideSource.HOST_MODIFIED -> StabilityRating.OPTIMAL to
                "Aligned ${playstyle.label} to modified host DPI ($dpi dp) on ${refreshHz}Hz.$bufferSuffix"

            dpiSource == DpiOverrideSource.DEFAULT_SCAN -> StabilityRating.OPTIMAL to
                "Aligned to original default DPI ($dpi dp) on ${refreshHz}Hz.$bufferSuffix"

            bufferBucket == LoggerBufferBucket.OFF -> StabilityRating.CONSERVATIVE to
                "Minimal load on ${refreshHz}Hz$customNote.$bufferSuffix"

            mode == CalculationMode.FROM_SENSITIVITY && isDpiCappedSafe && !hasCustomDpi ->
                StabilityRating.AGGRESSIVE to
                    "DPI auto-capped at safe limit ($safeMaxDpi).$bufferSuffix"

            dpi > safeMaxDpi -> StabilityRating.EXTREME to
                "DPI $dpi exceeds safe max ($safeMaxDpi)$customNote.$bufferSuffix"

            playstyle == Playstyle.ONE_TAP -> StabilityRating.OPTIMAL to
                "Headshot drag profile on ${refreshHz}Hz$customNote.$bufferSuffix"

            dpi >= 840 || combinedSensi200 >= 182f -> StabilityRating.EXTREME to
                "High-velocity ${playstyle.label} setup on ${refreshHz}Hz$customNote.$bufferSuffix"

            else -> StabilityRating.OPTIMAL to
                "Calibrated ${playstyle.label} curve on ${refreshHz}Hz$customNote.$bufferSuffix"
        }
    }

    private fun computeScopes(
        general: Int,
        maxScale: Int,
        playstyle: Playstyle,
        redDotOverride: Int? = null,
    ): ScopeSensitivity {
        fun pct(factor: Float): Int = (general * factor).roundToInt().coerceIn(0, maxScale)
        return ScopeSensitivity(
            general = general,
            redDot = redDotOverride?.coerceIn(0, maxScale) ?: pct(playstyle.redDotFactor),
            scope2x = pct(playstyle.scope2xFactor),
            scope4x = pct(playstyle.scope4xFactor),
            sniperScope = pct(playstyle.sniperFactor),
            freeLook = pct(playstyle.freeLookFactor),
        )
    }

    private fun computeFireButton(
        playstyle: Playstyle,
        dpi: Int,
        general200: Float,
        baseSwDp: Int,
    ): FireButtonRecommendation {
        val dpiAdjust = when {
            dpi >= 820 -> -3
            dpi >= 650 -> -2
            dpi >= 540 -> -1
            dpi <= 420 -> 2
            else -> 0
        }
        val sensiAdjust = if (general200 >= 180f && playstyle == Playstyle.ONE_TAP) -1 else 0
        val percent = (playstyle.baseFireButtonPct + dpiAdjust + sensiAdjust).coerceIn(40, 66)
        val sizeDp = (baseSwDp * (percent / 100f) * 0.27f).roundToInt().coerceIn(42, 76)
        return FireButtonRecommendation(percent = percent, sizeDp = sizeDp)
    }

    fun convertScale(value: Int, from: SensiScale, to: SensiScale): Int {
        if (from == to) return value.coerceIn(0, to.max)
        return ((value.toFloat() / from.max.toFloat()) * to.max.toFloat())
            .roundToInt()
            .coerceIn(0, to.max)
    }
}
