package com.dreamedge.usewhatyouhave.domain.format

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * CODE PRD §12 asks for `UnitFormatter` across every currency/unit pair. Every number the
 * user ever sees goes through here, so a rounding slip or a missing separator is visible
 * on Home, Impact, Combine and the export bundle at once.
 */
class UnitFormatterTest {

    private val inrMetric = UnitFormatter(CurrencyCode.INR, UnitSystem.METRIC)
    private val inrImperial = UnitFormatter(CurrencyCode.INR, UnitSystem.IMPERIAL)
    private val gbpMetric = UnitFormatter(CurrencyCode.GBP, UnitSystem.METRIC)
    private val gbpImperial = UnitFormatter(CurrencyCode.GBP, UnitSystem.IMPERIAL)

    // --- money ---------------------------------------------------------------------

    @Test
    fun `rupees are whole and grouped in thousands`() {
        assertEquals("₹0", inrMetric.money(0))
        assertEquals("₹1", inrMetric.money(100))
        assertEquals("₹640", inrMetric.money(64_000))
        assertEquals("₹1,420", inrMetric.money(142_000))
        assertEquals("₹1,234,567", inrMetric.money(123_456_700))
    }

    @Test
    fun `rupees round to the nearest whole unit rather than truncating`() {
        assertEquals("₹2", inrMetric.money(150))
        assertEquals("₹1", inrMetric.money(149))
    }

    @Test
    fun `pounds keep two decimals`() {
        assertEquals("£0.00", gbpMetric.money(0))
        // The stored minor unit is always rupees; GBP is a presentation conversion.
        assertEquals(gbpMetric.money(142_000), gbpImperial.money(142_000))
        assertTrue(gbpMetric.money(142_000).startsWith("£"))
        assertEquals(2, gbpMetric.money(142_000).substringAfter('.').length)
    }

    @Test
    fun `the unit system never changes the money`() {
        assertEquals(inrMetric.money(64_000), inrImperial.money(64_000))
    }

    @Test
    fun `zero money can read as free`() {
        assertEquals("Free", inrMetric.moneyOrFree(0, "Free"))
        assertEquals("₹640", inrMetric.moneyOrFree(64_000, "Free"))
    }

    // --- mass ----------------------------------------------------------------------

    @Test
    fun `metric mass switches to grams below a tenth of a kilo`() {
        assertEquals("40 g", inrMetric.mass(40))
        assertEquals("0.1 kg", inrMetric.mass(100))
        assertEquals("3.4 kg", inrMetric.mass(3_400))
    }

    @Test
    fun `zero grams stays in kilos rather than reading as 0 g`() {
        assertEquals("0.0 kg", inrMetric.mass(0))
    }

    @Test
    fun `imperial mass is pounds at every size`() {
        assertEquals("0.1 lb", inrImperial.mass(40))
        assertEquals("7.5 lb", inrImperial.mass(3_400))
    }

    @Test
    fun `the currency never changes the mass`() {
        assertEquals(inrMetric.mass(3_400), gbpMetric.mass(3_400))
    }

    // --- duration ------------------------------------------------------------------

    @Test
    fun `duration drops the hour part when it is zero`() {
        assertEquals("45 min", inrMetric.duration(45, "min", "h"))
        assertEquals("2 h", inrMetric.duration(120, "min", "h"))
        assertEquals("2 h 30 min", inrMetric.duration(150, "min", "h"))
        assertEquals("0 min", inrMetric.duration(0, "min", "h"))
    }

    @Test
    fun `duration labels come from the caller so they can be localised`() {
        assertEquals("2 گھنٹے 30 منٹ", inrMetric.duration(150, minuteLabel = "منٹ", hourLabel = "گھنٹے"))
    }

    // --- percent and ratio ---------------------------------------------------------

    @Test
    fun `percent rounds to whole numbers`() {
        assertEquals("0%", inrMetric.percent(0.0))
        assertEquals("43%", inrMetric.percent(0.43))
        assertEquals("44%", inrMetric.percent(0.435))
        assertEquals("100%", inrMetric.percent(1.0))
    }

    @Test
    fun `ratio is stable for the zero case`() {
        assertEquals("0 / 8", inrMetric.ratio(0, 8))
        assertEquals("3 / 7", inrMetric.ratio(3, 7))
    }

    private fun assertTrue(actual: Boolean) = assertEquals(true, actual)
}
