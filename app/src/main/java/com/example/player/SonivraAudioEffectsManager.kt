package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioEffectsCapabilities(
    val audioSessionId: Int = 0,
    val equalizerSupported: Boolean = false,
    val bassBoostSupported: Boolean = false,
    val virtualizerSupported: Boolean = false,
    val bandCenterFreqHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val minBandLevelMb: Int = -1500,
    val maxBandLevelMb: Int = 1500
)

/**
 * Manages real Android AudioEffect instances (Equalizer, BassBoost, Virtualizer)
 * bound strictly to the active ExoPlayer audioSessionId. Effects that fail hardware
 * initialization on a device are accurately reported as unsupported rather than faked.
 */
object SonivraAudioEffectsManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var attachedSessionId: Int = 0

    private val _capabilities = MutableStateFlow(AudioEffectsCapabilities())
    val capabilities: StateFlow<AudioEffectsCapabilities> = _capabilities.asStateFlow()

    @Synchronized
    fun attachToSession(
        audioSessionId: Int,
        enabled: Boolean,
        bandLevelsMb: List<Int>,
        bassStrength: Int,
        virtualizerStrength: Int,
        trebleBoostMb: Int
    ) {
        if (audioSessionId <= 0) return
        if (audioSessionId != attachedSessionId) {
            release()
            attachedSessionId = audioSessionId

            var eqSupported = false
            var bassSupported = false
            var virtSupported = false
            var freqs = listOf(60, 230, 910, 3600, 14000)
            var minMb = -1500
            var maxMb = 1500

            runCatching {
                val eq = Equalizer(0, audioSessionId)
                val numBands = eq.numberOfBands.toInt()
                if (numBands > 0) {
                    eqSupported = true
                    minMb = eq.bandLevelRange[0].toInt()
                    maxMb = eq.bandLevelRange[1].toInt()
                    freqs = (0 until numBands).map { b -> eq.getCenterFreq(b.toShort()) / 1000 }
                    equalizer = eq
                } else {
                    eq.release()
                }
            }

            runCatching {
                val bb = BassBoost(0, audioSessionId)
                if (bb.strengthSupported) {
                    bassSupported = true
                    bassBoost = bb
                } else {
                    bb.release()
                }
            }

            @Suppress("DEPRECATION")
            runCatching {
                val virt = Virtualizer(0, audioSessionId)
                if (virt.strengthSupported) {
                    virtSupported = true
                    virtualizer = virt
                } else {
                    virt.release()
                }
            }

            _capabilities.value = AudioEffectsCapabilities(
                audioSessionId = audioSessionId,
                equalizerSupported = eqSupported,
                bassBoostSupported = bassSupported,
                virtualizerSupported = virtSupported,
                bandCenterFreqHz = freqs,
                minBandLevelMb = minMb,
                maxBandLevelMb = maxMb
            )
        }

        applySettings(
            enabled = enabled,
            bandLevelsMb = bandLevelsMb,
            bassStrength = bassStrength,
            virtualizerStrength = virtualizerStrength,
            trebleBoostMb = trebleBoostMb
        )
    }

    @Synchronized
    fun applySettings(
        enabled: Boolean,
        bandLevelsMb: List<Int>,
        bassStrength: Int,
        virtualizerStrength: Int,
        trebleBoostMb: Int
    ) {
        val caps = _capabilities.value
        equalizer?.let { eq ->
            runCatching {
                eq.enabled = enabled
                if (enabled) {
                    val numBands = eq.numberOfBands.toInt()
                    for (bandIdx in 0 until numBands) {
                        val baseLevel = bandLevelsMb.getOrElse(bandIdx) { 0 }
                        val trebleAdjustment = when {
                            bandIdx == numBands - 1 -> trebleBoostMb
                            bandIdx == numBands - 2 -> trebleBoostMb / 2
                            else -> 0
                        }
                        val clamped = (baseLevel + trebleAdjustment)
                            .coerceIn(caps.minBandLevelMb, caps.maxBandLevelMb)
                        eq.setBandLevel(bandIdx.toShort(), clamped.toShort())
                    }
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                bb.enabled = enabled && bassStrength > 0
                if (enabled && bassStrength > 0) {
                    bb.setStrength(bassStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        @Suppress("DEPRECATION")
        virtualizer?.let { virt ->
            runCatching {
                virt.enabled = enabled && virtualizerStrength > 0
                if (enabled && virtualizerStrength > 0) {
                    virt.setStrength(virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        @Suppress("DEPRECATION")
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        attachedSessionId = 0
    }
}
