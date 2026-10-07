package dev.focusdown.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Walks through what a new user does on first launch — the onboarding, the guided tour's
 * Timer steps, then each tab — so that code is in the app's baseline profile.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun firstRun() = rule.collect(packageName = "dev.focusdown.app", includeInStartupProfile = true) {
        // Start from nothing each time, so the onboarding and tour show as on a new install.
        device.executeShellCommand("pm clear $packageName")
        pressHome()
        startActivityAndWait()
        // The tour has endless animations; don't wait for the screen to fall idle.
        Configurator.getInstance().waitForIdleTimeout = 100

        // Onboarding: swipe through the pages, then start.
        repeat(3) {
            swipe(fromX = 0.85f, toX = 0.15f)
            Thread.sleep(800)
        }
        waitFor("Get started")?.click()

        // Tour: the first screen's peek and telescope, then the Timer steps. The test step
        // after them needs the phone to be physically flipped, so end the tour there.
        repeat(6) {
            waitFor("Next")?.click()
            Thread.sleep(900)
        }
        waitFor("Skip tour")?.click()
        Thread.sleep(1_000)

        // Each tab, scrolled through.
        for (tab in listOf("Stats", "Settings")) {
            navItem(tab)?.click()
            Thread.sleep(1_200)
            repeat(3) { swipe(fromY = 0.8f, toY = 0.2f, vertical = true); Thread.sleep(500) }
            repeat(3) { swipe(fromY = 0.2f, toY = 0.8f, vertical = true); Thread.sleep(500) }
        }
        navItem("Timer")?.click()
        Thread.sleep(800)
    }

    private fun MacrobenchmarkScope.waitFor(text: String): UiObject2? =
        device.wait(Until.findObject(By.text(text)), 8_000)

    /** The bottom-bar item labelled [text] (a screen title can share the label). */
    private fun MacrobenchmarkScope.navItem(text: String): UiObject2? =
        device.findObjects(By.text(text)).maxByOrNull { it.visibleBounds.bottom }

    private fun MacrobenchmarkScope.swipe(
        fromX: Float = 0.5f,
        toX: Float = 0.5f,
        fromY: Float = 0.5f,
        toY: Float = 0.5f,
        vertical: Boolean = false,
    ) {
        val w = device.displayWidth
        val h = device.displayHeight
        if (vertical) {
            device.swipe(w / 2, (h * fromY).toInt(), w / 2, (h * toY).toInt(), 20)
        } else {
            device.swipe((w * fromX).toInt(), h / 2, (w * toX).toInt(), h / 2, 20)
        }
    }
}
