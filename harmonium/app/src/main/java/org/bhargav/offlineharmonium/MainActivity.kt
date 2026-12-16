package org.bhargav.offlineharmonium

import android.app.Activity
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.sin

class MainActivity : Activity() {
    private var reedCount = 1
    private var octave = 4
    private val sampleRate = 44100
    private val noteNames = listOf("સા", "કોમળ રે", "રે", "કોમળ ગ", "ગ", "મ", "તીવ્ર મ", "પ", "કોમળ ધ", "ધ", "કોમળ નિ", "નિ", "સા′")
    private val semitones = intArrayOf(0,1,2,3,4,5,6,7,8,9,10,11,12)
    private val activeTracks = mutableListOf<AudioTrack>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 20, 18, 16)
            setBackgroundColor(Color.rgb(247, 243, 232))
        }
        val title = TextView(this).apply {
            text = "સ્વર હાર્મોનિયમ"
            textSize = 27f
            setTextColor(Color.rgb(75, 42, 20))
            gravity = Gravity.CENTER
            contentDescription = "સ્વર હાર્મોનિયમ"
        }
        root.addView(title, LinearLayout.LayoutParams(-1, -2))
        val subtitle = TextView(this).apply {
            text = "સંપૂર્ણ ઑફલાઇન • હાર્મોનિયમના સ્વરો"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
        }
        root.addView(subtitle)
        val reedLabel = TextView(this).apply {
            text = "રીડની પસંદગી"
            textSize = 19f
            setTextColor(Color.BLACK)
            setPadding(0, 22, 0, 8)
        }
        root.addView(reedLabel)
        val modes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf(1,2,3).forEach { n ->
            val b = Button(this).apply {
                text = "$n રીડ"
                contentDescription = "$n રીડનો અવાજ પસંદ કરો"
                setOnClickListener { reedCount = n; updateModeButtons(modes) }
            }
            modes.addView(b, LinearLayout.LayoutParams(0, 58, 1f).apply { setMargins(4, 2, 4, 2) })
        }
        root.addView(modes)
        updateModeButtons(modes)
        val octaveRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val lower = Button(this).apply { text = "મન્દ્ર સપ્તક"; setOnClickListener { octave = 3; updateOctave(octaveText) } }
        val higher = Button(this).apply { text = "તાર સપ્તક"; setOnClickListener { octave = 5; updateOctave(octaveText) } }
        octaveRow.addView(lower, LinearLayout.LayoutParams(0, 54, 1f))
        octaveRow.addView(higher, LinearLayout.LayoutParams(0, 54, 1f))
        root.addView(octaveRow)
        val octaveText = TextView(this).apply { text = "હાલનું સપ્તક: મધ્ય"; textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.BLACK) }
        root.addView(octaveText)
        val instruction = TextView(this).apply {
            text = "સ્વર વગાડવા માટે નીચેની કી દબાવો"
            textSize = 17f
            setTextColor(Color.BLACK)
            setPadding(0, 22, 0, 10)
        }
        root.addView(instruction)
        val scroll = ScrollView(this)
        val grid = GridLayout(this).apply { columnCount = 3; useDefaultMargins = true }
        noteNames.forEachIndexed { i, name ->
            val button = Button(this).apply {
                text = name
                textSize = 17f
                contentDescription = "$name સ્વર વગાડો"
                setOnClickListener { playNote(261.6256 * Math.pow(2.0, semitones[i] / 12.0) * Math.pow(2.0, octave - 4.0)) }
            }
            grid.addView(button, GridLayout.LayoutParams().apply {
                width = 0; height = 82; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(3,3,3,3)
            })
        }
        scroll.addView(grid)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val stop = Button(this).apply {
            text = "અવાજ બંધ કરો"
            contentDescription = "ચાલતો અવાજ બંધ કરો"
            setOnClickListener { stopAll() }
        }
        root.addView(stop, LinearLayout.LayoutParams(-1, 58))
        setContentView(root)
    }

    private lateinit var octaveText: TextView
    private fun updateOctave(view: TextView) {
        octaveText = view
        view.text = "હાલનું સપ્તક: " + when (octave) { 3 -> "મન્દ્ર"; 5 -> "તાર"; else -> "મધ્ય" }
    }

    private fun updateModeButtons(row: LinearLayout) {
        for (i in 0 until row.childCount) {
            val b = row.getChildAt(i) as Button
            b.isSelected = i + 1 == reedCount
            b.text = if (i + 1 == reedCount) "✓ ${i + 1} રીડ" else "${i + 1} રીડ"
        }
    }

    private fun playNote(baseFrequency: Double) {
        val duration = 2.4
        val count = (sampleRate * duration).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val fadeIn = (i / (sampleRate * 0.025)).coerceIn(0.0, 1.0)
            val fadeOut = ((count - i) / (sampleRate * 0.18)).coerceIn(0.0, 1.0)
            var mixed = 0.0
            for (reed in 0 until reedCount) {
                val detune = when (reedCount) {
                    1 -> 0.0
                    2 -> if (reed == 0) -0.0018 else 0.0018
                    else -> (reed - 1) * 0.0022
                }
                val f = baseFrequency * (1.0 + detune)
                val tone = sin(2 * PI * f * t) * 0.62 +
                    sin(2 * PI * f * 2 * t) * 0.23 +
                    sin(2 * PI * f * 3 * t) * 0.10 +
                    sin(2 * PI * f * 4 * t) * 0.05
                mixed += tone / reedCount
            }
            val envelope = fadeIn * fadeOut
            samples[i] = (mixed * envelope * 12500).toInt().coerceIn(-32767,32767).toShort()
        }
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            synchronized(activeTracks) { activeTracks.add(track) }
            track.setNotificationMarkerPosition(samples.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack) { synchronized(activeTracks) { activeTracks.remove(t) }; t.release() }
                override fun onPeriodicNotification(t: AudioTrack) {}
            })
            track.play()
        } catch (_: Exception) { }
    }

    private fun stopAll() {
        synchronized(activeTracks) {
            activeTracks.forEach { try { it.pause(); it.flush(); it.release() } catch (_: Exception) {} }
            activeTracks.clear()
        }
    }

    override fun onDestroy() { stopAll(); super.onDestroy() }
}
