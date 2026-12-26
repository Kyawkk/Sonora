package com.kyawzinlinn.sonora.benchmark

import com.kyawzinlinn.sonora.data.lyrics.LrcParser
import com.kyawzinlinn.sonora.data.lyrics.LyricsRomanizer
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * Cross-platform microbenchmarks for Sonora's shared hot paths.
 * Runs identically on Android (JVM), Desktop (JVM), and iOS (Kotlin/Native).
 */
class SonoraCoreBenchmarkTest {

    private val sampleLrc: String = buildString {
        appendLine("[offset:0]")
        for (i in 0 until 80) {
            val totalSeconds = i * 3
            val mm = (totalSeconds / 60).toString().padStart(2, '0')
            val ss = (totalSeconds % 60).toString().padStart(2, '0')
            val cc = ((i * 17) % 100).toString().padStart(2, '0')
            appendLine("[$mm:$ss.$cc] Line number $i walking through the midnight rain together")
        }
    }

    private val sampleWordTagLrc: String = buildString {
        for (i in 0 until 80) {
            val totalSeconds = i * 3
            val mm = (totalSeconds / 60).toString().padStart(2, '0')
            val ss = (totalSeconds % 60).toString().padStart(2, '0')
            appendLine("[$mm:$ss.00]<$mm:$ss.10>Words <$mm:$ss.40>drift <$mm:$ss.70>softly <$mm:$ss.95>across line $i")
        }
    }

    private val sampleMultiscriptLines: List<String> = List(80) { i ->
        when (i % 3) {
            0 -> "사랑해 너를 기억하고 있어 오늘도 밤하늘을 바라보며"
            1 -> "さくらが咲く季節に君を思い出す静かな夜"
            else -> "Every night the quiet stars remind me of line $i"
        }
    }

    @Test
    fun benchmarkLrcParsing() {
        val result = runBenchmark(
            name = "LrcParser.parse (80 lines x 1000)",
            warmupIterations = 5,
            measureIterations = 25,
        ) {
            var count = 0
            repeat(1_000) {
                count += LrcParser.parse(sampleLrc).size
            }
            assertTrue(count == 80_000)
        }
        println(result)
    }

    @Test
    fun benchmarkLrcWordTagParsing() {
        val result = runBenchmark(
            name = "LrcParser.parse word-tags (80 lines x 1000)",
            warmupIterations = 5,
            measureIterations = 25,
        ) {
            var count = 0
            repeat(1_000) {
                count += LrcParser.parse(sampleWordTagLrc).size
            }
            assertTrue(count == 80_000)
        }
        println(result)
    }

    @Test
    fun benchmarkLyricsRomanizer() {
        val result = runBenchmark(
            name = "LyricsRomanizer.romanize (80 lines x 500)",
            warmupIterations = 5,
            measureIterations = 25,
        ) {
            var chars = 0
            repeat(500) {
                for (line in sampleMultiscriptLines) {
                    chars += LyricsRomanizer.romanize(line).length
                }
            }
            assertTrue(chars > 0)
        }
        println(result)
    }

    private fun runBenchmark(
        name: String,
        warmupIterations: Int,
        measureIterations: Int,
        block: () -> Unit,
    ): String {
        repeat(warmupIterations) { block() }
        val samplesMs = DoubleArray(measureIterations)
        val clock = TimeSource.Monotonic
        repeat(measureIterations) { index ->
            val mark = clock.markNow()
            block()
            val elapsed: Duration = mark.elapsedNow()
            samplesMs[index] = elapsed.inWholeMicroseconds / 1_000.0
        }
        samplesMs.sort()
        val avg = samplesMs.average()
        val min = samplesMs.first()
        val max = samplesMs.last()
        val p95 = samplesMs[((measureIterations - 1) * 0.95).toInt()]
        return "[BENCH] $name | avg=${fmt(avg)}ms | min=${fmt(min)}ms | p95=${fmt(p95)}ms | max=${fmt(max)}ms"
    }

    private fun fmt(value: Double): String {
        val rounded = kotlin.math.round(value * 100.0) / 100.0
        return rounded.toString()
    }
}
