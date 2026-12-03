package com.example.player

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

data class AudioVisualizationFrame(
    val waveform: List<Float> = List(64) { 0f },
    val spectrum: List<Float> = List(32) { 0f },
    val rmsEnergy: Float = 0f,
    val bassEnergy: Float = 0f,
    val isLiveSignal: Boolean = false
)

/**
 * Real-time PCM audio analyzer plugged into ExoPlayer's TeeAudioProcessor.
 * Computes genuine waveform samples, Radix-2 FFT frequency spectrum bins, and
 * RMS/bass energy directly from decoded playback PCM buffers without requiring
 * microphone permissions or faking animation curves.
 */
@UnstableApi
object SonivraAudioAnalyzer : TeeAudioProcessor.AudioBufferSink {

    private const val FFT_SIZE = 256
    private const val SPECTRUM_BINS = 32
    private const val WAVEFORM_POINTS = 64

    private val _frame = MutableStateFlow(AudioVisualizationFrame())
    val frame: StateFlow<AudioVisualizationFrame> = _frame.asStateFlow()

    @Volatile
    private var channelCount: Int = 2

    @Volatile
    private var encoding: Int = C.ENCODING_PCM_16BIT

    @Volatile
    private var lastEmitMs: Long = 0L

    private val smoothedSpectrum = FloatArray(SPECTRUM_BINS)
    private val realBuf = FloatArray(FFT_SIZE)
    private val imagBuf = FloatArray(FFT_SIZE)
    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
    }

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        this.channelCount = channelCount.coerceAtLeast(1)
        this.encoding = encoding
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        if (encoding != C.ENCODING_PCM_16BIT) return
        val now = System.currentTimeMillis()
        if (now - lastEmitMs < 28L) return // ~35 FPS cap for smooth, power-efficient UI updates

        val duplicate = buffer.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN)
        val remainingShorts = duplicate.remaining() / 2
        val framesAvailable = remainingShorts / channelCount
        if (framesAvailable < 32) return

        val sampleCount = minOf(FFT_SIZE, framesAvailable)
        var sumSq = 0.0
        val rawSamples = FloatArray(FFT_SIZE)

        for (i in 0 until sampleCount) {
            var mixed = 0f
            for (ch in 0 until channelCount) {
                if (duplicate.remaining() >= 2) {
                    mixed += duplicate.short / 32768f
                }
            }
            mixed /= channelCount.toFloat()
            rawSamples[i] = mixed
            sumSq += (mixed * mixed).toDouble()
            realBuf[i] = mixed * hannWindow[i]
            imagBuf[i] = 0f
        }
        for (i in sampleCount until FFT_SIZE) {
            realBuf[i] = 0f
            imagBuf[i] = 0f
        }

        fftInPlace(realBuf, imagBuf)

        val halfSize = FFT_SIZE / 2
        val spectrumOut = FloatArray(SPECTRUM_BINS)
        for (bin in 0 until SPECTRUM_BINS) {
            // Logarithmic bin spacing for musical frequency distribution
            val startIdx = ((bin.toFloat() / SPECTRUM_BINS).let { it * it } * (halfSize - 1)).toInt()
                .coerceIn(1, halfSize - 1)
            val endIdx = (((bin + 1).toFloat() / SPECTRUM_BINS).let { it * it } * (halfSize - 1)).toInt()
                .coerceIn(startIdx + 1, halfSize)
            var peak = 0f
            for (k in startIdx until endIdx) {
                val mag = sqrt(realBuf[k] * realBuf[k] + imagBuf[k] * imagBuf[k]) / (FFT_SIZE / 4f)
                if (mag > peak) peak = mag
            }
            val compressed = (ln(1.0 + peak * 18.0) / ln(19.0)).toFloat().coerceIn(0f, 1f)
            smoothedSpectrum[bin] = smoothedSpectrum[bin] * 0.48f + compressed * 0.52f
            spectrumOut[bin] = smoothedSpectrum[bin]
        }

        val waveformOut = List(WAVEFORM_POINTS) { idx ->
            val srcIndex = (idx * sampleCount) / WAVEFORM_POINTS
            rawSamples[srcIndex.coerceIn(0, FFT_SIZE - 1)].coerceIn(-1f, 1f)
        }

        val rms = sqrt(sumSq / sampleCount.toDouble()).toFloat().coerceIn(0f, 1f)
        val bass = ((spectrumOut[0] + spectrumOut[1] + spectrumOut[2] + spectrumOut[3]) / 4f)
            .coerceIn(0f, 1f)

        lastEmitMs = now
        _frame.value = AudioVisualizationFrame(
            waveform = waveformOut,
            spectrum = spectrumOut.toList(),
            rmsEnergy = (rms * 1.9f).coerceIn(0f, 1f),
            bassEnergy = bass,
            isLiveSignal = true
        )
    }

    fun clearSignal() {
        smoothedSpectrum.fill(0f)
        _frame.value = AudioVisualizationFrame(isLiveSignal = false)
    }

    private fun fftInPlace(real: FloatArray, imag: FloatArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val angle = -2.0 * PI / len
            val wLenReal = cos(angle).toFloat()
            val wLenImag = sin(angle).toFloat()
            var i = 0
            while (i < n) {
                var wReal = 1f
                var wImag = 0f
                val half = len shr 1
                for (k in 0 until half) {
                    val uR = real[i + k]
                    val uI = imag[i + k]
                    val vR = real[i + k + half] * wReal - imag[i + k + half] * wImag
                    val vI = real[i + k + half] * wImag + imag[i + k + half] * wReal
                    real[i + k] = uR + vR
                    imag[i + k] = uI + vI
                    real[i + k + half] = uR - vR
                    imag[i + k + half] = uI - vI
                    val nextWR = wReal * wLenReal - wImag * wLenImag
                    wImag = wReal * wLenImag + wImag * wLenReal
                    wReal = nextWR
                }
                i += len
            }
            len = len shl 1
        }
    }
}
