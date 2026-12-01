package com.dreamedge.uwyh.bp

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test

/**
 * Records the baseline profile CODE PRD §11 asks for.
 *
 * What is walked here is what gets compiled AOT, so it walks the journey a first run
 * actually takes rather than a synthetic loop: the splash and funnel, then Home, then the
 * three tabs a new user lands on. Screens behind a permission prompt (the scanner) are
 * deliberately left out — a dialog the harness cannot dismiss would stall the run, and the
 * camera path is not on the cold-start critical path anyway.
 *
 * Every interaction is guarded by a `wait`, never a sleep. Baseline profile runs happen on
 * whatever device is plugged in; a fixed delay that is generous on this phone is a flake on
 * a slower one, and a run that silently walked nothing still produces a profile — just an
 * almost empty one.
 */
class ProfileGen {

    @get:Rule
    val rule = BaselineProfileRule()

    /**
     * The startup profile: launch and first frame, nothing else.
     *
     * Kept separate from [fullJourney] on purpose. The startup profile drives dex layout —
     * its value comes from being the *small* set of classes cold start actually needs, so
     * they land contiguously in the dex file. Folding the whole app into it, which is what
     * a single `collect` with `includeInStartupProfile = true` does, makes it identical to
     * the baseline profile and gives the layout pass nothing to order by.
     */
    @Test
    fun startup() = rule.collect(
        packageName = PACKAGE,
        maxIterations = 4,
        stableIterations = 2,
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()
    }

    /**
     * The rest of the profile: the funnel and the tabs a first session touches. Compiled
     * AOT, but deliberately out of the startup set.
     */
    @Test
    fun fullJourney() = rule.collect(
        packageName = PACKAGE,
        maxIterations = 4,
        stableIterations = 2,
        includeInStartupProfile = false,
    ) {
        pressHome()
        startActivityAndWait()

        // --- funnel: only present on a genuinely first run ------------------------------
        // A profile from a device that has already been through onboarding would miss every
        // class behind it, so the run starts from a wiped app and steps through if it is
        // there. `clickIfPresent` keeps a later iteration — where the funnel is gone —
        // from failing the whole capture.
        clickIfPresent("Next", times = 3)
        clickIfPresent("Skip")
        clickIfPresent("Not now")

        device.waitForIdle()

        // --- the tabs a first session touches ------------------------------------------
        for (tab in listOf("My Stuff", "Discover", "Profile", "Home")) {
            val selector = By.text(tab)
            if (device.wait(Until.hasObject(selector), TIMEOUT_MS)) {
                // findObject can still come back null right after the wait: the node was
                // there when we asked and gone by the time we looked.
                try {
                    device.findObject(selector)?.click() ?: continue
                } catch (_: StaleObjectException) {
                    continue
                }
                device.waitForIdle()
                scrollOnce()
            }
        }
    }

    private fun androidx.benchmark.macro.MacrobenchmarkScope.clickIfPresent(
        text: String,
        times: Int = 1,
    ) = repeat(times) {
        val selector = By.text(text)
        if (device.wait(Until.hasObject(selector), SHORT_TIMEOUT_MS)) {
            device.findObject(selector)?.click()
            device.waitForIdle()
        }
    }

    /**
     * Scrolling is what pulls lazy-list and image classes into the profile; without it the
     * capture only ever sees the first screenful of each tab.
     *
     * Best-effort by design. A Compose list recomposes while UiAutomator is holding a
     * handle to it, so `fling` can throw [StaleObjectException] between finding the node
     * and acting on it — losing one screen's worth of coverage is a far better outcome
     * than losing the whole profile to a flake.
     */
    private fun androidx.benchmark.macro.MacrobenchmarkScope.scrollOnce() {
        repeat(2) {
            try {
                val scrollable = device.findObject(By.scrollable(true)) ?: return
                scrollable.setGestureMargin(device.displayWidth / 5)
                scrollable.fling(Direction.DOWN)
                device.waitForIdle()
                return
            } catch (_: StaleObjectException) {
                device.waitForIdle()
            }
        }
    }

    private companion object {
        const val PACKAGE = "com.dreamedge.usewhatyouhave"
        const val TIMEOUT_MS = 5_000L
        const val SHORT_TIMEOUT_MS = 1_500L
    }
}
