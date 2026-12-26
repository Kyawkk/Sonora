package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.common.currentTimeMillis
import com.kyawzinlinn.sonora.common.logWarn
import com.kyawzinlinn.sonora.playback.model.AudioOutputDeviceUi
import com.kyawzinlinn.sonora.playback.model.AudioOutputHolder
import com.kyawzinlinn.sonora.playback.model.AudioOutputKind
import com.kyawzinlinn.sonora.playback.model.AudioSignalHolder
import com.kyawzinlinn.sonora.playback.model.AudioSignalInfo
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.AVFoundation.AVPlayerItemFailedToPlayToEndTimeNotification
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionOptionKey
import platform.AVFAudio.AVAudioSessionInterruptionOptionShouldResume
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeEnded
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionPortAirPlay
import platform.AVFAudio.AVAudioSessionPortBluetoothA2DP
import platform.AVFAudio.AVAudioSessionPortBluetoothHFP
import platform.AVFAudio.AVAudioSessionPortBluetoothLE
import platform.AVFAudio.AVAudioSessionPortBuiltInSpeaker
import platform.AVFAudio.AVAudioSessionPortDescription
import platform.AVFAudio.AVAudioSessionPortHDMI
import platform.AVFAudio.AVAudioSessionPortHeadphones
import platform.AVFAudio.AVAudioSessionPortUSBAudio
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.AVFAudio.currentRoute
import platform.AVFAudio.outputNumberOfChannels
import platform.AVFAudio.sampleRate
import platform.AVFAudio.setActive
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerTimeControlStatusPaused
import platform.AVFoundation.timeControlStatus
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.rate
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.AVFoundation.AVAssetResourceLoader
import platform.AVFoundation.seekToTime
import platform.AVFoundation.setRate
import platform.AVFoundation.setVolume
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.valueForKey
import platform.darwin.NSEC_PER_SEC
import platform.darwin.dispatch_get_main_queue

/**
 * iOS audio through AVPlayer. Request headers go in as `AVURLAssetHTTPHeaderFieldsKey`.
 * Background playback also needs the "Audio" background mode in the iOS app's Info.plist.
 */
@OptIn(ExperimentalForeignApi::class)
class AvPlayerAudioEngine(
    private val isPrimary: Boolean = true,
) : AudioEngine {
    override var listener: AudioEngine.Listener? = null

    private val player = AVPlayer()
    private var rate: Float = 1f
    private var observer: Any? = null
    private var failObserver: Any? = null
    private var interruptionObserver: Any? = null
    private var routeObserver: Any? = null
    private var wantsPlaying = false
    private var interruptedWhilePlaying = false
    private var readyReported = false
    private var endedReported = false
    private var errorReported = false
    private var loadStartedMs = 0L
    private var chunkLoader: ChunkedResourceLoader? = null

    /**
     * The song's real length from the stream link's own `dur=` value (YouTube states it there). Some
     * streams make AVPlayer report double that length, so the song would play on in silence and never end.
     */
    private var declaredDurationMs = 0L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    init {
        if (isPrimary) {
            runCatching {
                val session = AVAudioSession.sharedInstance()
                session.setCategory(AVAudioSessionCategoryPlayback, null)
                session.setActive(true, null)
            }.onFailure { logWarn("Sonora.Playback", "Audio session setup failed", it) }
            interruptionObserver = NSNotificationCenter.defaultCenter.addObserverForName(
                name = AVAudioSessionInterruptionNotification,
                `object` = null,
                queue = NSOperationQueue.mainQueue,
            ) { note ->
                val type = (note?.userInfo?.get(AVAudioSessionInterruptionTypeKey) as? Number)?.toLong()
                when (type) {
                    AVAudioSessionInterruptionTypeBegan.toLong() -> {
                        if (wantsPlaying) {
                            interruptedWhilePlaying = true
                            wantsPlaying = false
                            pausedTicks = 0
                            player.pause()
                            listener?.onExternalPlayStateChanged(false)
                        }
                    }
                    AVAudioSessionInterruptionTypeEnded.toLong() -> {
                        val options = (note?.userInfo?.get(AVAudioSessionInterruptionOptionKey) as? Number)?.toLong() ?: 0L
                        val shouldResume = (options and AVAudioSessionInterruptionOptionShouldResume.toLong()) != 0L
                        if (interruptedWhilePlaying && shouldResume) {
                            interruptedWhilePlaying = false
                            runCatching { AVAudioSession.sharedInstance().setActive(true, null) }
                            wantsPlaying = true
                            player.play()
                            player.setRate(rate)
                            listener?.onExternalPlayStateChanged(true)
                        } else {
                            interruptedWhilePlaying = false
                        }
                    }
                }
            }
            routeObserver = NSNotificationCenter.defaultCenter.addObserverForName(
                name = AVAudioSessionRouteChangeNotification,
                `object` = null,
                queue = NSOperationQueue.mainQueue,
            ) { note ->
                publishIosAudioRouteAndSignal()
                val reason = (note?.userInfo?.get(AVAudioSessionRouteChangeReasonKey) as? Number)?.toLong()
                if (reason == AVAudioSessionRouteChangeReasonOldDeviceUnavailable.toLong() && wantsPlaying) {
                    wantsPlaying = false
                    pausedTicks = 0
                    player.pause()
                    listener?.onExternalPlayStateChanged(false)
                }
            }
            AudioOutputHolder.onRefreshDevices = { publishIosAudioRouteAndSignal() }
            publishIosAudioRouteAndSignal()
        }
        // Readiness, failure and the end of a track are checked on a timer as well as through
        // notifications, so a missed notification never leaves a finished song hanging.
        scope.launch {
            while (isActive) {
                pollState()
                checkEnded()
                checkLoadTimeout()
                // Nothing changes quickly while a song sits paused or nothing is loaded: check less often.
                delay(if (player.currentItem == null || (readyReported && !wantsPlaying)) 1_000L else 400L)
            }
        }
    }

    private fun publishIosAudioRouteAndSignal() {
        runCatching {
            val session = AVAudioSession.sharedInstance()
            val sampleRateHz = session.sampleRate.toInt().takeIf { it > 0 }
            val channels = session.outputNumberOfChannels.toInt().coerceAtLeast(2)
            AudioSignalHolder.update(
                AudioSignalInfo(
                    codec = "AAC / Stream",
                    sampleRateHz = sampleRateHz,
                    channelCount = channels,
                    outputFormat = "CoreAudio Float32",
                ),
            )
            val outputs = session.currentRoute.outputs.mapIndexedNotNull { idx, raw ->
                val port = raw as? AVAudioSessionPortDescription ?: return@mapIndexedNotNull null
                val kind = when (port.portType) {
                    AVAudioSessionPortBuiltInSpeaker -> AudioOutputKind.SPEAKER
                    AVAudioSessionPortHeadphones -> AudioOutputKind.WIRED
                    AVAudioSessionPortUSBAudio -> AudioOutputKind.USB_DAC
                    AVAudioSessionPortBluetoothA2DP,
                    AVAudioSessionPortBluetoothLE,
                    AVAudioSessionPortBluetoothHFP -> AudioOutputKind.BLUETOOTH
                    AVAudioSessionPortHDMI,
                    AVAudioSessionPortAirPlay -> AudioOutputKind.HDMI
                    else -> AudioOutputKind.OTHER
                }
                val typeLabel = when (kind) {
                    AudioOutputKind.USB_DAC -> "USB DAC"
                    AudioOutputKind.BLUETOOTH -> "Bluetooth"
                    AudioOutputKind.HDMI -> "AirPlay / HDMI"
                    AudioOutputKind.WIRED -> "Wired"
                    AudioOutputKind.SPEAKER -> "Speaker"
                    AudioOutputKind.OTHER -> "Audio Output"
                }
                AudioOutputDeviceUi(
                    id = idx,
                    name = port.portName,
                    typeLabel = typeLabel,
                    kind = kind,
                    sampleRatesHz = listOfNotNull(sampleRateHz),
                )
            }
            AudioOutputHolder.updateDevices(outputs)
            AudioOutputHolder.updateSelectedDevice(outputs.firstOrNull()?.id)
        }
    }

    /** A song that never becomes ready (unsupported format, dead link) fails so the queue moves on. */
    private fun checkLoadTimeout() {
        if (readyReported || errorReported || loadStartedMs == 0L || player.currentItem == null) return
        if (currentTimeMillis() - loadStartedMs > LOAD_TIMEOUT_MS) {
            errorReported = true
            println("Sonora: load timeout")
            listener?.onError("This track took too long to load.")
        }
    }

    private fun reportEnded() {
        if (endedReported) return
        endedReported = true
        println("Sonora: track ended at ${rawPositionMs()} ms of ${durationMs} ms")
        wantsPlaying = false
        listener?.onEnded()
    }

    private var pausedTicks = 0

    private fun checkEnded() {
        if (interruptedWhilePlaying || endedReported || !readyReported || !wantsPlaying) {
            pausedTicks = 0
            return
        }
        val duration = durationMs
        val position = rawPositionMs()
        if (duration > 0L && position >= duration - 1_000L && player.rate == 0f) {
            reportEnded()
            return
        }
        // AVPlayer overstated the length and keeps "playing" silence after the real end.
        if (declaredDurationMs > 0L && duration == declaredDurationMs && position >= declaredDurationMs - 300L) {
            reportEnded()
            return
        }
        // Only treat an unexpected pause as end-of-track when we're near the real end (or duration
        // is unknown); external pauses (video playback, Control Center) must never skip tracks.
        val nearEndOrUnknown = duration <= 0L || position >= duration - 2_000L
        if (nearEndOrUnknown && player.timeControlStatus == AVPlayerTimeControlStatusPaused && position > 1_000L) {
            pausedTicks++
            if (pausedTicks >= 3) reportEnded()
        } else {
            pausedTicks = 0
        }
    }

    private fun rawPositionMs(): Long {
        val seconds = CMTimeGetSeconds(player.currentTime())
        return if (seconds.isNaN()) 0L else (seconds * 1000).toLong()
    }

    override fun load(uri: String, headers: Map<String, String>, autoPlay: Boolean, startPositionMs: Long) {
        val url = NSURL.URLWithString(uri)
        if (url == null) {
            listener?.onError("This track could not be played.")
            return
        }
        observer?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        failObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        readyReported = false
        endedReported = false
        errorReported = false
        loadStartedMs = currentTimeMillis()
        declaredDurationMs = Regex("[?&]dur=([0-9]+(?:\\.[0-9]+)?)").find(uri)
            ?.groupValues?.get(1)?.toDoubleOrNull()?.let { (it * 1000).toLong() } ?: 0L
        wantsPlaying = autoPlay
        val options: Map<Any?, *> = if (headers.isEmpty()) {
            emptyMap<Any?, Any?>()
        } else {
            mapOf("AVURLAssetHTTPHeaderFieldsKey" to headers)
        }
        // YouTube's CDN stalls on open-ended requests: stream those through the chunked loader.
        chunkLoader?.close()
        chunkLoader = null
        val asset = if (url.host?.endsWith("googlevideo.com") == true) {
            val loader = ChunkedResourceLoader(uri, headers)
            chunkLoader = loader
            val privateUrl = NSURL.URLWithString("sonoraloader://stream/audio.m4a")!!
            AVURLAsset.URLAssetWithURL(privateUrl, emptyMap<Any?, Any?>()).also {
                // Read through key-value coding: the Kotlin binding for this property isn't generated.
                (it.valueForKey("resourceLoader") as? AVAssetResourceLoader)
                    ?.setDelegate(loader, queue = dispatch_get_main_queue())
            }
        } else {
            AVURLAsset.URLAssetWithURL(url, options)
        }
        val item = AVPlayerItem.playerItemWithAsset(asset)
        observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = item,
            queue = NSOperationQueue.mainQueue,
        ) { _ -> reportEnded() }
        failObserver = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemFailedToPlayToEndTimeNotification,
            `object` = item,
            queue = NSOperationQueue.mainQueue,
        ) { _ ->
            if (!errorReported) {
                errorReported = true
                listener?.onError("Playback stopped unexpectedly.")
            }
        }
        player.replaceCurrentItemWithPlayerItem(item)
        if (startPositionMs > 0L) seekTo(startPositionMs)
        listener?.onBuffering(true)
        if (autoPlay) {
            player.play()
            player.setRate(rate)
        }
    }

    /** AVPlayer reports readiness and failure through KVO; polling the item keeps this simple. */
    fun pollState() {
        val item = player.currentItem ?: return
        when (item.status) {
            AVPlayerItemStatusReadyToPlay -> if (!readyReported) {
                readyReported = true
                println("Sonora: ready, player length=${durationMs} ms, rate=${player.rate}")
                listener?.onBuffering(false)
                listener?.onReady(durationMs)
            }
            AVPlayerItemStatusFailed -> if (!errorReported) {
                errorReported = true
                readyReported = true
                listener?.onError(item.error?.localizedDescription ?: "This track could not be played.")
            }
            else -> Unit
        }
    }

    override fun play() {
        interruptedWhilePlaying = false
        wantsPlaying = true
        player.play()
        player.setRate(rate)
    }

    override fun pause() {
        interruptedWhilePlaying = false
        wantsPlaying = false
        player.pause()
    }

    override fun stop() {
        interruptedWhilePlaying = false
        wantsPlaying = false
        player.pause()
        player.replaceCurrentItemWithPlayerItem(null)
    }

    override fun seekTo(positionMs: Long) {
        player.seekToTime(CMTimeMakeWithSeconds(positionMs / 1000.0, NSEC_PER_SEC.toInt()))
    }

    override fun setSpeed(speed: Float) {
        rate = speed
        if (wantsPlaying) player.setRate(speed)
    }

    private var currentVolume = 1f

    override fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        currentVolume = clamped
        scope.launch { player.setVolume(clamped) }
    }

    override val positionMs: Long
        get() = rawPositionMs()

    override val bufferedPositionMs: Long get() = positionMs

    override val durationMs: Long
        get() {
            val item = player.currentItem ?: return 0L
            // Only the item's own value: reading the asset's duration blocks the main thread while a
            // large or slow file is still loading.
            val seconds = CMTimeGetSeconds(item.duration)
            val itemMs = if (seconds.isNaN() || seconds.isInfinite() || seconds < 0.0) 0L else (seconds * 1000).toLong()
            val declared = declaredDurationMs
            return when {
                declared <= 0L -> itemMs
                itemMs <= 0L -> declared
                // Trust the stream's declared length when AVPlayer disagrees by more than a few percent.
                kotlin.math.abs(itemMs - declared) * 100 > declared * 3 -> declared
                else -> itemMs
            }
        }

    override fun release() {
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        interruptionObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        routeObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        failObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        observer?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        player.pause()
        chunkLoader?.close()
        chunkLoader = null
    }

    private companion object {
        const val LOAD_TIMEOUT_MS = 25_000L
    }
}
