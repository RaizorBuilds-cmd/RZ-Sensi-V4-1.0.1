package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.engine.CalibrationEngine
import com.example.model.AiHeadshotRecommendation
import com.example.model.CalculationMode
import com.example.model.DpiOverrideSource
import com.example.model.LoggerBufferBucket
import com.example.model.Playstyle
import com.example.model.SensiScale
import com.example.viewmodel.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainViewModelSyncTest {

    private fun newVm(): MainViewModel =
        MainViewModel(ApplicationProvider.getApplicationContext<Application>())

    @Test
    fun `selecting every logger buffer preset reflects immediately and stays locked`() {
        val vm = newVm()
        LoggerBufferBucket.entries.forEach { bucket ->
            vm.selectLoggerBuffer(bucket)
            val state = vm.uiState.value
            assertEquals(bucket, state.result.bufferBucket)
            assertEquals(bucket, state.lockedBufferBucket)
            assertTrue(state.result.isBufferLocked)
            assertTrue(vm.buildCopyableProfileText().contains(bucket.displayLabel))
        }

        vm.resetLoggerBufferAuto()
        assertFalse(vm.uiState.value.result.isBufferLocked)
    }

    @Test
    fun `all presets display their exact advertised dpi general and red dot`() {
        val vm = newVm()
        CalibrationEngine.presets.forEach { preset ->
            vm.setScale(SensiScale.SCALE_200)
            vm.applyPreset(preset)
            val state = vm.uiState.value
            assertEquals("preset=${preset.id} mode", preset.mode, state.mode)
            assertEquals("preset=${preset.id} playstyle", preset.playstyle, state.playstyle)
            assertEquals("preset=${preset.id} dpi", preset.dpi, state.result.effectiveDpi)
            assertEquals("preset=${preset.id} dpiText", preset.dpi.toString(), state.dpiInputText)
            assertEquals("preset=${preset.id} general", preset.sensi200, state.result.scopes.general)
            assertEquals("preset=${preset.id} redDot", preset.redDot200, state.result.scopes.redDot)
            assertEquals("preset=${preset.id} source", DpiOverrideSource.PRESET, state.result.dpiSource)
        }
    }

    @Test
    fun `playstyle and mode custom dpi never silently shadow each other`() {
        val vm = newVm()
        vm.setMode(CalculationMode.BOTH_TO_BUFFER)
        vm.setCustomModeDpi(CalculationMode.BOTH_TO_BUFFER, 640)
        assertEquals(640, vm.uiState.value.result.effectiveDpi)
        assertEquals(DpiOverrideSource.MODE, vm.uiState.value.result.dpiSource)

        vm.setCustomPlaystyleDpi(vm.uiState.value.playstyle, 740)
        assertEquals(740, vm.uiState.value.result.effectiveDpi)
        assertEquals("740", vm.uiState.value.dpiInputText)
        assertEquals(DpiOverrideSource.PLAYSTYLE, vm.uiState.value.result.dpiSource)

        vm.resetCustomPlaystyleDpi(vm.uiState.value.playstyle)
        assertEquals(640, vm.uiState.value.result.effectiveDpi)
        assertEquals(DpiOverrideSource.MODE, vm.uiState.value.result.dpiSource)

        vm.resetCustomModeDpi(CalculationMode.BOTH_TO_BUFFER)
        assertEquals(DpiOverrideSource.DEFAULT_SCAN, vm.uiState.value.result.dpiSource)
        assertEquals(vm.uiState.value.hardwareProfile.originalDefaultDpi, vm.uiState.value.result.effectiveDpi)
    }

    @Test
    fun `applying ai recommendation preserves every exact field verbatim`() {
        val vm = newVm()
        val rec = AiHeadshotRecommendation(
            general = 195,
            redDot = 183,
            scope2x = 152,
            scope4x = 128,
            sniperScope = 91,
            freeLook = 144,
            recommendedDpi = 712,
            bufferBucket = LoggerBufferBucket.M4,
            fireButtonPercent = 52,
            fireButtonDp = 58,
            summary = "Test summary",
            dragTechnique = "Crisp vertical pull",
            scale = SensiScale.SCALE_200,
            playstyle = Playstyle.RUSHER,
        )

        vm.applyAiRecommendation(rec)
        val r = vm.uiState.value.result
        assertEquals(Playstyle.RUSHER, r.playstyle)
        assertEquals(195, r.scopes.general)
        assertEquals(183, r.scopes.redDot)
        assertEquals(152, r.scopes.scope2x)
        assertEquals(128, r.scopes.scope4x)
        assertEquals(91, r.scopes.sniperScope)
        assertEquals(144, r.scopes.freeLook)
        assertEquals(712, r.effectiveDpi)
        assertEquals(LoggerBufferBucket.M4, r.bufferBucket)
        assertEquals(52, r.fireButton.percent)
        assertEquals(58, r.fireButton.sizeDp)
        assertEquals(DpiOverrideSource.AI_PROFILE, r.dpiSource)
    }

    @Test
    fun `typing partial dpi digits does not commit 320 prematurely`() {
        val vm = newVm()
        vm.setMode(CalculationMode.BOTH_TO_BUFFER)
        vm.setCustomModeDpi(CalculationMode.BOTH_TO_BUFFER, 620)

        vm.onDpiTextChange("6")
        assertEquals("6", vm.uiState.value.dpiInputText)
        assertEquals(620, vm.uiState.value.result.effectiveDpi)

        vm.onDpiTextChange("64")
        assertEquals("64", vm.uiState.value.dpiInputText)
        assertEquals(620, vm.uiState.value.result.effectiveDpi)

        vm.onDpiTextChange("640")
        assertEquals("640", vm.uiState.value.dpiInputText)
        assertEquals(640, vm.uiState.value.result.effectiveDpi)
    }

    @Test
    fun `switching between modes and scales keeps text inputs and results synchronized`() {
        val vm = newVm()
        vm.setMode(CalculationMode.FROM_SENSITIVITY)
        vm.onSensitivitySliderChange(180)
        val expectedDpi = vm.uiState.value.result.effectiveDpi
        assertEquals(expectedDpi.toString(), vm.uiState.value.dpiInputText)

        vm.setMode(CalculationMode.FROM_DPI)
        vm.onDpiSliderChange(760)
        val expectedSensi = vm.uiState.value.result.effectiveSensitivity
        assertEquals(expectedSensi.toString(), vm.uiState.value.sensiInputText)
        assertEquals(vm.uiState.value.result.scopes.redDot.toString(), vm.uiState.value.redDotInputText)

        vm.setScale(SensiScale.SCALE_100)
        assertTrue(vm.uiState.value.result.effectiveSensitivity <= 100)
        assertEquals(vm.uiState.value.result.effectiveSensitivity.toString(), vm.uiState.value.sensiInputText)
    }
}
