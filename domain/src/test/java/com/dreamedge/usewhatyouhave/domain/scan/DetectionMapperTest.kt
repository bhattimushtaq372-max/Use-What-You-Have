package com.dreamedge.usewhatyouhave.domain.scan

import com.dreamedge.usewhatyouhave.domain.model.DetectedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionMapperTest {

    private val labels = mapOf(
        "bottle" to "bottle",
        "plastic bottle" to "bottle",
        "water bottle" to "bottle",
        "jar" to "jar",
        "tin can" to "can",
    )

    private val names = mapOf(
        "bottle" to "Plastic bottle",
        "jar" to "Glass jar",
        "can" to "Tin can",
    )

    private val mapper = DetectionMapper(labels) { names[it] }

    @Test
    fun `high confidence detections are mapped and auto-selected`() {
        val result = mapper.map(listOf(RawDetection("Jar", 0.96f)))
        val only = result.single()
        assertTrue(only is DetectedItem.Known)
        assertEquals("Glass jar", (only as DetectedItem.Known).name)
        assertTrue(mapper.isAutoSelected(only))
    }

    @Test
    fun `mid confidence is kept but never auto-selected`() {
        val result = mapper.map(listOf(RawDetection("Jar", 0.64f)))
        val only = result.single()
        assertTrue(only is DetectedItem.Known)
        assertFalse("0.64 must require confirmation", mapper.isAutoSelected(only))
    }

    @Test
    fun `below the floor is discarded silently`() {
        val result = mapper.map(listOf(RawDetection("Jar", 0.49f)))
        assertTrue("a 49% guess is worse than no guess", result.isEmpty())
    }

    @Test
    fun `the boundary values land on the documented side`() {
        assertTrue(mapper.map(listOf(RawDetection("Jar", 0.50f))).isNotEmpty())
        assertTrue(mapper.isAutoSelected(mapper.map(listOf(RawDetection("Jar", 0.80f))).single()))
        assertFalse(mapper.isAutoSelected(mapper.map(listOf(RawDetection("Jar", 0.79f))).single()))
    }

    @Test
    fun `matching is case-insensitive and many-to-one`() {
        val result = mapper.map(
            listOf(
                RawDetection("BOTTLE", 0.9f),
                RawDetection("Plastic Bottle", 0.85f),
                RawDetection("water bottle", 0.82f),
            )
        )
        assertEquals("three labels for one thing is still one row", 1, result.size)
        assertEquals("bottle", (result.single() as DetectedItem.Known).itemId)
    }

    @Test
    fun `the best sighting of a label wins`() {
        val result = mapper.map(
            listOf(
                RawDetection("Jar", 0.55f),
                RawDetection("Jar", 0.91f),
            )
        )
        assertEquals(0.91f, result.single().confidence)
    }

    @Test
    fun `unmapped labels survive for the user to name`() {
        val result = mapper.map(listOf(RawDetection("Biscuit tin", 0.88f)))
        val only = result.single()
        assertTrue(only is DetectedItem.Unknown)
        assertEquals("Biscuit tin", (only as DetectedItem.Unknown).rawLabel)
        assertFalse("an unknown can never be auto-ticked", mapper.isAutoSelected(only))
    }

    /** The seed test makes this unshippable, but a live scan must never crash over it. */
    @Test
    fun `a label pointing at a missing catalogue id degrades to unknown`() {
        val broken = DetectionMapper(mapOf("ghost" to "not_in_catalogue")) { names[it] }
        val result = broken.map(listOf(RawDetection("Ghost", 0.95f)))
        assertTrue(result.single() is DetectedItem.Unknown)
    }

    @Test
    fun `the single-object path applies a higher bar`() {
        val raw = listOf(RawDetection("Jar", 0.60f))
        assertTrue(mapper.map(raw).isNotEmpty())
        assertTrue(
            "0.60 should not survive the single-object threshold",
            mapper.map(raw, DetectionMapper.SINGLE_OBJECT_THRESHOLD).isEmpty(),
        )
    }

    @Test
    fun `results come back most confident first`() {
        val result = mapper.map(
            listOf(
                RawDetection("Tin can", 0.71f),
                RawDetection("Jar", 0.93f),
                RawDetection("Bottle", 0.84f),
            )
        )
        assertEquals(listOf(0.93f, 0.84f, 0.71f), result.map { it.confidence })
    }
}
