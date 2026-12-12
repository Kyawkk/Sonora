package com.kyawzinlinn.sonora.benchmark

import android.content.Intent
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
class StartupAndNavigationBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun coldStartup() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        iterations = 5,
        startupMode = StartupMode.COLD,
        compilationMode = CompilationMode.Partial(),
    ) {
        pressHome()
        startActivityAndWait()
    }

    @Test
    fun scrollAndTabNavigationFrames() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        iterations = 4,
        startupMode = StartupMode.WARM,
        compilationMode = CompilationMode.None(),
        setupBlock = {
            pressHome()
            startActivityAndWait()
        },
    ) {
        device.wait(Until.hasObject(By.text("Search")), 3_000)
        listOf("Search", "Library", "Settings", "Home").forEach { tab ->
            device.findObject(By.text(tab))?.click()
            device.waitForIdle()
        }

        val scrollable = device.findObject(By.scrollable(true))
        if (scrollable != null) {
            scrollable.setGestureMargin(device.displayWidth / 5)
            scrollable.fling(Direction.DOWN)
            device.waitForIdle()
            scrollable.fling(Direction.UP)
            device.waitForIdle()
        }
    }

    @Test
    fun homeListScrollFrames() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        iterations = 4,
        startupMode = StartupMode.WARM,
        compilationMode = CompilationMode.None(),
        setupBlock = {
            pressHome()
            val launchIntent = Intent(Intent.ACTION_MAIN).apply {
                setClassName(TARGET_PACKAGE, "$TARGET_PACKAGE.MainActivity")
                addCategory(Intent.CATEGORY_LAUNCHER)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            startActivityAndWait(launchIntent)
            device.wait(Until.hasObject(By.scrollable(true)), 6_000)
            device.waitForIdle()
        },
    ) {
        repeat(2) {
            device.findObject(By.scrollable(true))?.apply {
                setGestureMargin(device.displayWidth / 5)
                fling(Direction.DOWN)
            }
            device.waitForIdle()
        }
        repeat(2) {
            device.findObject(By.scrollable(true))?.apply {
                setGestureMargin(device.displayWidth / 5)
                fling(Direction.UP)
            }
            device.waitForIdle()
        }
    }

    private companion object {
        const val TARGET_PACKAGE = "com.kyawzinlinn.sonora"
    }
}
