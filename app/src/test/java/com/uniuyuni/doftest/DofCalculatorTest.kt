package com.uniuyuni.doftest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class DofCalculatorTest {

    @Test
    fun calculate_returnsFiniteRangeForCloseSubject() {
        val result = DofCalculator.calculate(
            sensorFormat = FULL_FRAME,
            megapixels = 24.0,
            focalLengthMm = 50.0,
            aperture = 4.0,
            subjectDistanceM = 0.5,
            cocMode = CocMode.PRINT,
            considerAiryDisk = false,
        )

        assertTrue(result.cocMm > 0.0)
        assertTrue(result.hyperfocalMm > 0.0)
        assertTrue(result.nearLimitMm < 500.0)
        assertNotNull(result.farLimitMm)
        assertTrue(result.farLimitMm!! > 500.0)
    }

    @Test
    fun calculate_matchesNikon58mmDepthOfFieldTable() {
        val result = DofCalculator.calculate(
            sensorFormat = FULL_FRAME,
            megapixels = 24.0,
            focalLengthMm = 58.0,
            aperture = 1.4,
            subjectDistanceM = 1.0,
            cocMode = CocMode.PRINT,
            considerAiryDisk = false,
        )

        assertEquals(0.988, result.nearLimitMm / 1000.0, 0.001)
        assertEquals(1.012, result.farLimitMm!! / 1000.0, 0.001)
    }

    @Test
    fun calculate_matchesZeiss29mmDepthOfFieldTable() {
        val result = DofCalculator.calculate(
            sensorFormat = FULL_FRAME,
            megapixels = 24.0,
            focalLengthMm = 29.0,
            aperture = 1.52,
            subjectDistanceM = 1.0,
            cocMode = CocMode.PRINT,
            considerAiryDisk = false,
        )

        assertEquals(0.950, result.nearLimitMm / 1000.0, 0.001)
        assertEquals(1.055, result.farLimitMm!! / 1000.0, 0.001)
    }

    @Test
    fun calculate_usesFixedDistanceScaleCocForPrintModeAcrossSensors() {
        val fullFrame = DofCalculator.calculate(
            sensorFormat = FULL_FRAME,
            megapixels = 24.0,
            focalLengthMm = 50.0,
            aperture = 4.0,
            subjectDistanceM = 3.0,
            cocMode = CocMode.PRINT,
            considerAiryDisk = false,
        )
        val apsc = DofCalculator.calculate(
            sensorFormat = APS_C,
            megapixels = 24.0,
            focalLengthMm = 50.0,
            aperture = 4.0,
            subjectDistanceM = 3.0,
            cocMode = CocMode.PRINT,
            considerAiryDisk = false,
        )

        assertEquals(0.03, fullFrame.cocMm, 1e-9)
        assertEquals(0.03, apsc.cocMm, 1e-9)
    }

    @Test
    fun calculate_keepsPixelModeSensorDependent() {
        val fullFrame = DofCalculator.calculate(
            sensorFormat = FULL_FRAME,
            megapixels = 24.0,
            focalLengthMm = 50.0,
            aperture = 4.0,
            subjectDistanceM = 3.0,
            cocMode = CocMode.PIXEL,
            considerAiryDisk = false,
        )
        val apsc = DofCalculator.calculate(
            sensorFormat = APS_C,
            megapixels = 24.0,
            focalLengthMm = 50.0,
            aperture = 4.0,
            subjectDistanceM = 3.0,
            cocMode = CocMode.PIXEL,
            considerAiryDisk = false,
        )

        assertNotEquals(fullFrame.cocMm, apsc.cocMm, 1e-9)
    }

    @Test
    fun calculate_prefersAiryDiskWhenLargerThanDistanceScaleCoc() {
        val result = DofCalculator.calculate(
            sensorFormat = APS_C,
            megapixels = 24.0,
            focalLengthMm = 50.0,
            aperture = 32.0,
            subjectDistanceM = 3.0,
            cocMode = CocMode.PRINT,
            considerAiryDisk = true,
        )

        val airyDiskDiameterMm = 2.44 * 0.00055 * 32.0
        assertTrue(airyDiskDiameterMm > 0.03)
        assertEquals(airyDiskDiameterMm, result.cocMm, 1e-9)
    }

    @Test
    fun calculate_depthsUseClampedSubjectDistanceWhenCloserThanFocalLength() {
        // 135mm で 0.1m は焦点距離より近いので、計算は 136mm で行われる
        val result = DofCalculator.calculate(
            sensorFormat = FULL_FRAME,
            megapixels = 24.0,
            focalLengthMm = 135.0,
            aperture = 4.0,
            subjectDistanceM = 0.1,
            cocMode = CocMode.PRINT,
            considerAiryDisk = false,
        )

        assertEquals(136.0, result.subjectDistanceMm, 1e-9)
        assertEquals(result.subjectDistanceMm - result.nearLimitMm, result.frontDepthMm, 1e-9)
        assertEquals(result.farLimitMm!! - result.subjectDistanceMm, result.backDepthMm!!, 1e-9)
        assertTrue(result.frontDepthMm > 0.0)
    }

    @Test
    fun formatMegapixelsInput_usesDotRegardlessOfDefaultLocale() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("24", formatMegapixelsInput(24.0))
            assertEquals("45.7", formatMegapixelsInput(45.7))
            assertEquals(45.7, parseMegapixels(formatMegapixelsInput(45.7))!!, 1e-9)
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun parseMegapixels_rejectsValuesBelowMinimum() {
        assertNull(parseMegapixels("0"))
        assertNull(parseMegapixels("."))
        assertEquals(0.1, parseMegapixels("0.1")!!, 1e-9)
    }

    @Test
    fun parsePresets_roundTripsAndSkipsOnlyUnreadableItems() {
        val preset = DofPreset(
            id = 2L,
            name = "test",
            sensorLabel = "apsc",
            megapixels = 26.1,
            focalLengthMm = 35,
            aperture = 2.8,
            subjectDistanceM = 1.5,
            cocModeName = CocMode.PIXEL.name,
            considerAiryDisk = true,
        )
        val roundTrip = parsePresets(presetsToJson(listOf(preset)))
        assertEquals(listOf(preset), roundTrip.presets)
        assertEquals(0, roundTrip.droppedCount)

        // 2 件目は name が無い。1 件目は残り、2 件目だけ数えて飛ばす
        val raw = presetsToJson(listOf(preset)).dropLast(1) + """,{"id":1}]"""
        val partial = parsePresets(raw)
        assertEquals(listOf(preset), partial.presets)
        assertEquals(1, partial.droppedCount)

        val broken = parsePresets("not json")
        assertTrue(broken.presets.isEmpty())
        assertEquals(1, broken.droppedCount)
    }

    private companion object {
        val FULL_FRAME = SensorFormat("fullframe", R.string.sensor_fullframe, 36.0, 24.0)
        val APS_C = SensorFormat("apsc", R.string.sensor_apsc, 23.6, 15.7)
    }
}
