package com.dreamedge.usewhatyouhave.domain.format

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Currencies the user can pick in Settings. Both are offline, fixed-rate conversions. */
enum class CurrencyCode(val symbol: String, val label: String) {
    INR("₹", "INR ₹"),
    GBP("£", "GBP £"),
}

enum class UnitSystem(val label: String) {
    METRIC("Metric"),
    IMPERIAL("Imperial"),
}

/**
 * Every money, mass and duration string in the app goes through here — never
 * `String.format` at a call site. That is what lets a currency switch in Settings update
 * Home, My Stuff, Challenges, Impact, Completion, Surprise and What If from one place.
 *
 * Money is carried in **minor units** (paise) end to end so no rounding error can
 * accumulate; the conversion to GBP mirrors the design prototype's fixed 100:1 rate. No
 * network is involved — there are no live exchange rates in this app, by design.
 */
class UnitFormatter(
    private val currency: CurrencyCode = CurrencyCode.INR,
    private val units: UnitSystem = UnitSystem.METRIC,
) {

    /** `12300` → `"₹123"` (INR) or `"£1.23"` (GBP). Free is spelled out by the caller. */
    fun money(minor: Long): String = when (currency) {
        CurrencyCode.INR -> {
            val whole = (minor / MINOR_PER_MAJOR.toDouble()).roundToLong()
            currency.symbol + grouped(whole)
        }

        CurrencyCode.GBP -> {
            val pounds = minor / MINOR_PER_MAJOR.toDouble() / INR_PER_GBP
            currency.symbol + twoDecimals(pounds)
        }
    }

    /** `"about ₹1,180"`-style copy builds on [money]; the prefix is a string resource. */
    fun moneyOrFree(minor: Long, freeLabel: String): String =
        if (minor == 0L) freeLabel else money(minor)

    /** `900` → `"0.9 kg"` (metric) or `"2.0 lb"` (imperial). */
    fun mass(grams: Int): String = when (units) {
        UnitSystem.METRIC -> {
            val kg = grams / GRAMS_PER_KG
            if (kg < 0.1 && grams > 0) "$grams g" else oneDecimal(kg) + " kg"
        }

        UnitSystem.IMPERIAL -> oneDecimal(grams / GRAMS_PER_KG * LB_PER_KG) + " lb"
    }

    /**
     * `45` → `"45 min"`, `120` → `"2 h"`, `150` → `"2 h 30 min"`. Unit words come from the
     * caller so they can be localised; this only decides the shape.
     *
     * The labels used to default to English, and every one of the three call sites took the
     * default — so a project read "45 min" in Urdu, Arabic and Japanese alike while
     * `unit_minutes` sat translated in all thirty locales, unused. No defaults now: the
     * compiler asks, so the omission cannot come back quietly.
     */
    fun duration(minutes: Int, minuteLabel: String, hourLabel: String): String {
        if (minutes < MINUTES_PER_HOUR) return "$minutes $minuteLabel"
        val hours = minutes / MINUTES_PER_HOUR
        val rest = minutes % MINUTES_PER_HOUR
        return if (rest == 0) "$hours $hourLabel" else "$hours $hourLabel $rest $minuteLabel"
    }

    /** `0.43` → `"43%"`. */
    fun percent(fraction: Double): String = "${(fraction * 100).roundToInt()}%"

    /** `3` of `7` → `"3 / 7"`. Used by progress rows and challenge task counts. */
    fun ratio(done: Int, total: Int): String = "$done / $total"

    // --- helpers -------------------------------------------------------------------

    /** Indian-style grouping is not used; plain thousands separators match the design. */
    private fun grouped(value: Long): String {
        val sign = if (value < 0) "-" else ""
        val digits = abs(value).toString()
        val out = StringBuilder()
        for ((i, c) in digits.withIndex()) {
            if (i > 0 && (digits.length - i) % 3 == 0) out.append(',')
            out.append(c)
        }
        return sign + out
    }

    private fun oneDecimal(value: Double): String {
        val scaled = (value * 10).roundToLong()
        return "${scaled / 10}.${abs(scaled % 10)}"
    }

    private fun twoDecimals(value: Double): String {
        val scaled = (value * 100).roundToLong()
        val cents = abs(scaled % 100)
        return "${scaled / 100}.${if (cents < 10) "0$cents" else "$cents"}"
    }

    private companion object {
        const val MINOR_PER_MAJOR = 100
        /** Fixed offline rate, matching the design prototype. */
        const val INR_PER_GBP = 100.0
        const val GRAMS_PER_KG = 1000.0
        const val LB_PER_KG = 2.205
        const val MINUTES_PER_HOUR = 60
    }
}
