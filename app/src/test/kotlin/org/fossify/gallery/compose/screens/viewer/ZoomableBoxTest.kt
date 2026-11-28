package org.fossify.gallery.compose.screens.viewer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomableBoxTest {

    @Test
    fun `computeFillScale fills 16x9 landscape video on 9x20 portrait viewport`() {
        val viewWidth = 1080f
        val viewHeight = 2400f
        val contentAspect = 16f / 9f

        val fill = computeFillScale(viewWidth, viewHeight, contentAspect)
        val expected = (16f / 9f) / (1080f / 2400f)

        assertEquals(expected, fill, 0.001f)
        // At this scale, the letterboxed display height matches viewport height exactly.
        val (_, dispH) = computeDisplaySize(viewWidth, viewHeight, contentAspect)
        assertEquals(viewHeight, dispH * fill, 0.5f)
    }

    @Test
    fun `computeFillScale fills 9x16 portrait video on 20x9 landscape viewport`() {
        val viewWidth = 2400f
        val viewHeight = 1080f
        val contentAspect = 9f / 16f

        val fill = computeFillScale(viewWidth, viewHeight, contentAspect)
        val expected = (2400f / 1080f) / (9f / 16f)

        assertEquals(expected, fill, 0.001f)
        val (dispW, _) = computeDisplaySize(viewWidth, viewHeight, contentAspect)
        assertEquals(viewWidth, dispW * fill, 0.5f)
    }

    @Test
    fun `computeFillScale falls back to default zoom when video matches viewport aspect`() {
        val fill = computeFillScale(1080f, 1920f, 9f / 16f)
        assertEquals(DEFAULT_DOUBLE_TAP_ZOOM, fill, 0.001f)
    }

    @Test
    fun `computeFillScale falls back to default zoom when dimensions or aspect are unknown`() {
        assertEquals(DEFAULT_DOUBLE_TAP_ZOOM, computeFillScale(0f, 1920f, 16f / 9f), 0.001f)
        assertEquals(DEFAULT_DOUBLE_TAP_ZOOM, computeFillScale(1080f, 0f, 16f / 9f), 0.001f)
        assertEquals(DEFAULT_DOUBLE_TAP_ZOOM, computeFillScale(1080f, 1920f, 0f), 0.001f)
    }

    @Test
    fun `computeMaxZoomScale expands above ZOOM_MAX for ultra-wide landscape video`() {
        val ultraWideFill = computeFillScale(1080f, 2400f, 21f / 9f)
        val maxScale = computeMaxZoomScale(ultraWideFill)

        assertTrue("Ultra-wide fill scale should exceed 5x", ultraWideFill > 5f)
        assertTrue("Max zoom should allow zooming past fill", maxScale > ultraWideFill * 1.5f)
        assertTrue("Max zoom should exceed default ZOOM_MAX", maxScale > ZOOM_MAX)
    }

    @Test
    fun `computeMaxZoomScale preserves ZOOM_MAX floor for moderate fill scales`() {
        assertEquals(ZOOM_MAX, computeMaxZoomScale(2f), 0.001f)
    }

    @Test
    fun `computeFillScale fills 16x9 video cleanly on 16x10 tablet landscape`() {
        // Lenovo Legion Y700 (2023) landscape: 2560 x 1600 (16:10 = 1.60)
        val viewWidth = 2560f
        val viewHeight = 1600f
        val contentAspect = 16f / 9f

        val fill = computeFillScale(viewWidth, viewHeight, contentAspect)
        val expected = (16f / 9f) / (2560f / 1600f) // ~1.111x

        assertEquals(expected, fill, 0.001f)
        val (_, dispH) = computeDisplaySize(viewWidth, viewHeight, contentAspect)
        assertEquals(viewHeight, dispH * fill, 0.5f)
    }

    @Test
    fun `computeFillScale fills 16x9 video cleanly on 16x10 tablet portrait`() {
        // Lenovo Legion Y700 (2023) portrait: 1600 x 2560 (10:16 = 0.625)
        val viewWidth = 1600f
        val viewHeight = 2560f
        val contentAspect = 16f / 9f

        val fill = computeFillScale(viewWidth, viewHeight, contentAspect)
        val expected = (16f / 9f) / (1600f / 2560f) // ~2.844x

        assertEquals(expected, fill, 0.001f)
        val (_, dispH) = computeDisplaySize(viewWidth, viewHeight, contentAspect)
        assertEquals(viewHeight, dispH * fill, 0.5f)
    }

    @Test
    fun `computeOneHandedZoomFactor zooms in on downward drag and out on upward drag`() {
        assertEquals(1f, computeOneHandedZoomFactor(0f), 0.0001f)
        assertTrue(computeOneHandedZoomFactor(120f) > 1.5f)
        assertTrue(computeOneHandedZoomFactor(-120f) < 0.7f)
    }

    @Test
    fun `resolveEffectiveVideoSpeed boosts to 2x when active and preserves higher base speed`() {
        assertEquals(1f, resolveEffectiveVideoSpeed(1f, boostActive = false), 0.001f)
        assertEquals(2f, resolveEffectiveVideoSpeed(1f, boostActive = true), 0.001f)
        assertEquals(2f, resolveEffectiveVideoSpeed(1.5f, boostActive = true), 0.001f)
        assertEquals(3f, resolveEffectiveVideoSpeed(3f, boostActive = true), 0.001f)
    }

    @Test
    fun `scaling zoom constant matches Media3 RESIZE_MODE_ZOOM`() {
        assertEquals(4, SCALING_ZOOM)
    }
}
