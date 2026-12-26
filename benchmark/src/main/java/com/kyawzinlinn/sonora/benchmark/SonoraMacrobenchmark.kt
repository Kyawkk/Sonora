package com.kyawzinlinn.sonora.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SonoraMacrobenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun startupCold() = benchmarkRule.measureRepeated(
        packageName = PACKAGE_NAME,
        metrics = listOf(StartupTimingMetric()),
        iterations = 3,
        startupMode = StartupMode.COLD,
        compilationMode = CompilationMode.None(),
    ) {
        pressHome()
        startActivityAndWait()
    }

    @Test
    fun startupWarm() = benchmarkRule.measureRepeated(
        packageName = PACKAGE_NAME,
        metrics = listOf(StartupTimingMetric()),
        iterations = 3,
        startupMode = StartupMode.WARM,
        compilationMode = CompilationMode.None(),
    ) {
        pressHome()
        startActivityAndWait()
    }

    @Test
    fun homeScrollAndTabSwitch() = benchmarkRule.measureRepeated(
        packageName = PACKAGE_NAME,
        metrics = listOf(FrameTimingMetric()),
        iterations = 3,
        startupMode = StartupMode.WARM,
        compilationMode = CompilationMode.None(),
        setupBlock = {
            startActivityAndWait()
            device.waitForIdle()
        },
    ) {
        val displayW = device.displayWidth
        val displayH = device.displayHeight

        // Scroll Home feed down and back up.
        device.swipe(displayW / 2, (displayH * 0.72f).toInt(), displayW / 2, (displayH * 0.25f).toInt(), 20)
        device.waitForIdle()
        device.swipe(displayW / 2, (displayH * 0.30f).toInt(), displayW / 2, (displayH * 0.75f).toInt(), 20)
        device.waitForIdle()

        // Switch across top-level tabs if visible.
        listOf("Search", "Library", "Settings", "Home").forEach { label ->
            val tab = device.wait(Until.findObject(By.text(label)), 1_500L)
                ?: device.findObject(By.desc(label))
            if (tab != null) {
                tab.click()
                device.waitForIdle()
                val scrollable = device.findObject(By.scrollable(true))
                if (scrollable != null) {
                    scrollable.setGestureMargin(device.displayWidth / 8)
                    scrollable.fling(Direction.DOWN)
                    device.waitForIdle()
                }
            }
        }
    }

    private companion object {
        const val PACKAGE_NAME = "com.kyawzinlinn.sonora"
    }
}
