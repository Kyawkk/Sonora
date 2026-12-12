Ω!
W
StartupAndNavigationBenchmark com.kyawzinlinn.sonora.benchmarkhomeListScrollFramesÁ
Êjava.lang.IllegalStateException: Unable to acquire intent for package com.kyawzinlinn.sonora
	at androidx.benchmark.macro.MacrobenchmarkScope.startActivityAndWait(MacrobenchmarkScope.kt:183)
	at androidx.benchmark.macro.MacrobenchmarkScope.startActivityAndWait$default(MacrobenchmarkScope.kt:178)
	at com.kyawzinlinn.sonora.benchmark.StartupAndNavigationBenchmark.homeListScrollFrames$lambda$4(StartupAndNavigationBenchmark.kt:71)
	at com.kyawzinlinn.sonora.benchmark.StartupAndNavigationBenchmark$$ExternalSyntheticLambda2.invoke(D8$$SyntheticClass:0)
	at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmarkWithStartupMode$lambda$0(Macrobenchmark.kt:472)
	at androidx.benchmark.macro.MacrobenchmarkKt$$ExternalSyntheticLambda0.invoke(D8$$SyntheticClass:0)
	at androidx.benchmark.macro.MacrobenchmarkPhaseKt.runPhase(MacrobenchmarkPhase.kt:94)
	at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmark$lambda$3(Macrobenchmark.kt:304)
	at androidx.benchmark.macro.MacrobenchmarkKt$$ExternalSyntheticLambda2.invoke(D8$$SyntheticClass:0)
	at androidx.benchmark.TraceProcessorExtensions.runServer(TraceProcessorExtensions.kt:152)
	at androidx.benchmark.TraceProcessorExtensions.runServer$default(TraceProcessorExtensions.kt:149)
	at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmark(Macrobenchmark.kt:296)
	at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmarkWithStartupMode(Macrobenchmark.kt:435)
	at androidx.benchmark.macro.junit4.MacrobenchmarkRule.measureRepeated(MacrobenchmarkRule.kt:87)
	at com.kyawzinlinn.sonora.benchmark.StartupAndNavigationBenchmark.homeListScrollFrames(StartupAndNavigationBenchmark.kt:63)
java.lang.RuntimeExceptionﬂjava.lang.RuntimeException: java.lang.IllegalStateException: Unable to acquire intent for package com.kyawzinlinn.sonora
	at androidx.benchmark.macro.MacrobenchmarkScope.startActivityAndWait(MacrobenchmarkScope.kt:183)
	at androidx.benchmark.macro.MacrobenchmarkScope.startActivityAndWait$default(MacrobenchmarkScope.kt:178)
	at com.kyawzinlinn.sonora.benchmark.StartupAndNavigationBenchmark.homeListScrollFrames$lambda$4(StartupAndNavigationBenchmark.kt:71)
	at com.kyawzinlinn.sonora.benchmark.StartupAndNavigationBenchmark$$ExternalSyntheticLambda2.invoke(D8$$SyntheticClass:0)
	at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmarkWithStartupMode$lambda$0(Macrobenchmark.kt:472)
	at androidx.benchmark.macro.MacrobenchmarkKt$$ExternalSyntheticLambda0.invoke(D8$$SyntheticClass:0)
	at androidx.benchmark.macro.MacrobenchmarkPhaseKt.runPhase(MacrobenchmarkPhase.kt:94)
	at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmark$lambda$3(Macrobenchmark.kt:304)
	at androidx.benchmark.macro.MacrobenchmarkKt$$ExternalSyntheticLambda2.invoke(D8$$SyntheticClass:0)
	at androidx.benchmark.TraceProcessorExtensions.runServer(TraceProcessorExtensions.kt:152)
	at androidx.benchmark.TraceProcessorExtensions.runServer$default(TraceProcessorExtensions.kt:149)
	at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmark(Macrobenchmark.kt:296)
	at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmarkWithStartupMode(Macrobenchmark.kt:435)
	at androidx.benchmark.macro.junit4.MacrobenchmarkRule.measureRepeated(MacrobenchmarkRule.kt:87)
	at com.kyawzinlinn.sonora.benchmark.StartupAndNavigationBenchmark.homeListScrollFrames(StartupAndNavigationBenchmark.kt:63)

	at com.android.tools.androidtest.testengine.descriptor.AndroidDynamicTestDescriptor.execute(AndroidDynamicTestDescriptor.kt:77)
	at com.android.tools.androidtest.testengine.descriptor.AndroidDynamicTestDescriptor.execute(AndroidDynamicTestDescriptor.kt:38)
	at java.base/java.util.concurrent.ForkJoinTask.doExec(ForkJoinTask.java:511)
	at java.base/java.util.concurrent.ForkJoinPool$WorkQueue.topLevelExec(ForkJoinPool.java:1450)
	at java.base/java.util.concurrent.ForkJoinPool.runWorker(ForkJoinPool.java:2019)
	at java.base/java.util.concurrent.ForkJoinWorkerThread.run(ForkJoinWorkerThread.java:187)
"ı

logcatandroidﬂ
‹/Volumes/KingstonSSD1TB/MusicStreamingApp/Sonora/benchmark/build/outputs/androidTest-results/connected/benchmark/TB522FU - 17/logcat-com.kyawzinlinn.sonora.benchmark.StartupAndNavigationBenchmark-homeListScrollFrames.txt*™

device-infoandroidè
å/Volumes/KingstonSSD1TB/MusicStreamingApp/Sonora/benchmark/build/outputs/androidTest-results/connected/benchmark/TB522FU - 17/device-info.pb