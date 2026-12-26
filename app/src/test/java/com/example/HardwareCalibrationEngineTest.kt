package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.engine.CalibrationEngine
import com.example.engine.HardwareCalibrationEngine
import com.example.model.CalculationMode
import com.example.model.DeviceAnalysis
import com.example.model.DpiOverrideSource
import com.example.model.LoggerBufferBucket
import com.example.model.Playstyle
import com.example.model.SensiScale
import com.example.model.TweakStatus
import com.example.viewmodel.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HardwareCalibrationEngineTest {

    private val allowedBuckets = setOf(
        LoggerBufferBucket.OFF,
        LoggerBufferBucket.K64,
        LoggerBufferBucket.K256,
        LoggerBufferBucket.M1,
        LoggerBufferBucket.M4,
        LoggerBufferBucket.M8,
    )

    @Test
    fun `scanner detects both native default DPI and user-modified host DPI accurately`() {
        val defaultNative = 392
        val modifiedHost = 540
        val device = DeviceAnalysis(
            widthPx = 1080,
            heightPx = 2400,
            physicalPpi = 400,
            screenInches = 6.5f,
            defaultSmallestWidthDp = defaultNative,
            detectedSmallestWidthDp = modifiedHost,
            isHostDpiModified = true,
            detectedRefreshRateHz = 60,
            maxSupportedRefreshRateHz = 120,
            totalRamGb = 6.0f,
            availRamGb = 1.2f,
            isLowRamDevice = false,
            cpuCores = 8,
            animationScale = 1.0f,
            windowAnimScale = 1.0f,
            transitionAnimScale = 1.0f,
            animatorDurationScale = 1.0f,
            pointerSpeed = -1,
            longPressTimeoutMs = 400,
            effectiveBaseDpi = modifiedHost,
            effectiveRefreshRateHz = 60,
            safeMaxDpi = 940,
        )

        val profile = HardwareCalibrationEngine.analyze(device, Playstyle.ONE_TAP, SensiScale.SCALE_200)
        assertEquals(defaultNative, profile.originalDefaultDpi)
        assertEquals(modifiedHost, profile.hostCurrentDpi)
        assertTrue(profile.isHostDpiModified)
        assertTrue(profile.alignedBufferBucket in allowedBuckets)

        val hostTweak = profile.tweaks.first { it.id == "host_dpi" }
        assertTrue(hostTweak.currentValue.contains("$modifiedHost"))
        assertTrue(hostTweak.currentValue.contains("$defaultNative"))

        val required = profile.tweaks.filter { it.status == TweakStatus.NEEDS_TWEAK }
        assertTrue(required.any { it.id == "refresh_rate" })
        assertTrue(required.any { it.id == "animation_scale" })
        assertTrue(required.any { it.id == "pointer_speed" })
        assertTrue(required.any { it.id == "long_press" })
        assertTrue(required.any { it.id == "ram_headroom" })
        assertEquals(TweakStatus.NEEDS_TWEAK, profile.tweaks.first().status)
    }

    @Test
    fun `modified host DPI shifts buffer index and sensitivity relative to native default`() {
        val baseDevice = DeviceAnalysis(
            defaultSmallestWidthDp = 411,
            detectedSmallestWidthDp = 411,
            isHostDpiModified = false,
            effectiveBaseDpi = 411,
            effectiveRefreshRateHz = 90,
            totalRamGb = 6.0f,
            isLowRamDevice = false,
            animationScale = 0.5f,
            pointerSpeed = 1,
            longPressTimeoutMs = 300,
            physicalPpi = 400,
        )
        val modifiedDevice = baseDevice.copy(
            detectedSmallestWidthDp = 620,
            isHostDpiModified = true,
            effectiveBaseDpi = 620,
        )

        val baseRes = CalibrationEngine.calculate(
            mode = CalculationMode.FROM_DPI,
            scale = SensiScale.SCALE_200,
            playstyle = Playstyle.ONE_TAP,
            inputSensi = 180,
            inputDpi = 411,
            device = baseDevice,
            customDpiOverride = 411,
            dpiSource = DpiOverrideSource.DEFAULT_SCAN,
        )
        val modRes = CalibrationEngine.calculate(
            mode = CalculationMode.FROM_DPI,
            scale = SensiScale.SCALE_200,
            playstyle = Playstyle.ONE_TAP,
            inputSensi = 180,
            inputDpi = 620,
            device = modifiedDevice,
            customDpiOverride = 620,
            dpiSource = DpiOverrideSource.HOST_MODIFIED,
        )

        assertTrue(modRes.responseIndex > baseRes.responseIndex)
        assertTrue(modRes.bufferBucket.index >= baseRes.bufferBucket.index)
        assertTrue(modRes.scopes.general < baseRes.scopes.general)
        assertTrue(modRes.fireButton.percent <= baseRes.fireButton.percent)
        assertEquals(DpiOverrideSource.HOST_MODIFIED, modRes.dpiSource)
        assertTrue(baseRes.bufferBucket in allowedBuckets)
        assertTrue(modRes.bufferBucket in allowedBuckets)
    }

    @Test
    fun `rescan syncs to live host DPI and user alterations reflect in real time with exact 1M buffer`() {
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        val hostDpi = vm.uiState.value.deviceAnalysis.detectedSmallestWidthDp

        // Alter DPI first
        vm.onDpiSliderChange(710)
        assertEquals(710, vm.uiState.value.result.effectiveDpi)
        assertEquals("710", vm.uiState.value.dpiInputText)

        // Rescan syncs to live host DPI
        vm.rescanHardware()
        val afterScan = vm.uiState.value
        assertEquals(hostDpi, afterScan.result.effectiveDpi)
        assertEquals(hostDpi.toString(), afterScan.dpiInputText)
        assertEquals(afterScan.hardwareProfile.originalDefaultDpi, afterScan.deviceAnalysis.defaultSmallestWidthDp)

        // Selecting exact 1M buffer syncs everywhere
        vm.selectLoggerBuffer(LoggerBufferBucket.M1)
        assertEquals(LoggerBufferBucket.M1, vm.uiState.value.result.bufferBucket)
        assertEquals("1M", vm.uiState.value.result.bufferBucket.displayLabel)
        assertTrue(vm.buildCopyableProfileText().contains("1M (1 MB)"))

        // Playstyle change aligns outputs synchronously
        val beforeGen = vm.uiState.value.result.scopes.general
        vm.setPlaystyle(Playstyle.SNIPER)
        assertTrue(vm.uiState.value.result.scopes.general != beforeGen)

        // Altering DPI in real time reflects immediately across state
        vm.onDpiTextChange("560")
        assertEquals(560, vm.uiState.value.result.effectiveDpi)
        assertEquals("560", vm.uiState.value.dpiInputText)
        assertEquals(DpiOverrideSource.MODE, vm.uiState.value.result.dpiSource)
    }
}
