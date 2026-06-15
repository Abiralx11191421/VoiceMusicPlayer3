package com.example.voicemusicplayer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private var currentTrack = 1
    private lateinit var audioManager: AudioManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager

        checkPermission()
        setupSpeechRecognizer()

        setContent {
            MaterialTheme {
                VoiceMusicApp()
            }
        }

        Handler(Looper.getMainLooper()).postDelayed({
            startListening()
        }, 2000) // Tecno needs longer delay
    }

    private fun checkPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                100
            )
        }
    }

    private fun setupSpeechRecognizer() {

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech not supported on this device", Toast.LENGTH_LONG).show()
            return
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {

            override fun onResults(results: Bundle) {

                val matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)

                val command = matches?.firstOrNull()
                    ?.lowercase(Locale.getDefault()) ?: ""

                Toast.makeText(this@MainActivity, "Heard: $command", Toast.LENGTH_SHORT).show()

                handleVoiceCommand(command)

                restartListening()
            }

            override fun onError(error: Int) {
                restartListening()
            }

            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun restartListening() {
        Handler(Looper.getMainLooper()).postDelayed({
            startListening()
        }, 1200) // Tecno stability delay
    }

    private fun startListening() {

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                Locale.getDefault()
            )

            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        }

        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            restartListening()
        }
    }

    private fun handleVoiceCommand(command: String) {

        when {
            command.contains("track 1") || command.contains("one") -> playTrack(1)
            command.contains("track 2") || command.contains("two") -> playTrack(2)
            command.contains("track 3") || command.contains("three") -> playTrack(3)
            command.contains("track 4") || command.contains("four") -> playTrack(4)

            command.contains("play") -> playCurrent()
            command.contains("pause") -> pauseMusic()
            command.contains("stop") -> stopMusic()

            command.contains("volume up") -> volumeUp()
            command.contains("volume down") -> volumeDown()
        }
    }

    private fun playTrack(track: Int) {

        currentTrack = track
        stopMusic()

        val resId = when (track) {
            1 -> R.raw.track1
            2 -> R.raw.track2
            3 -> R.raw.track3
            4->R.raw.track4
            else -> R.raw.track1
        }

        mediaPlayer = MediaPlayer.create(this, resId)
        mediaPlayer?.start()

        Toast.makeText(this, "Playing Track $track", Toast.LENGTH_SHORT).show()
    }

    private fun playCurrent() {
        if (mediaPlayer == null) playTrack(currentTrack)
        else mediaPlayer?.start()
    }

    private fun pauseMusic() {
        mediaPlayer?.pause()
    }

    private fun stopMusic() {
        mediaPlayer?.let {
            try {
                if (it.isPlaying) it.stop()
            } catch (_: Exception) {}
            it.release()
        }
        mediaPlayer = null
    }

    private fun volumeUp() {
        audioManager.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
    }

    private fun volumeDown() {
        audioManager.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        speechRecognizer?.destroy()
    }
}

@Composable
fun VoiceMusicApp() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text("🎧 Voice Music Assistant")
        Spacer(modifier = Modifier.height(20.dp))
        Text("🟢 Always Listening")
        Spacer(modifier = Modifier.height(20.dp))

        Text("Commands:")
        Text("• track 1 / 2 / 3/4")
        Text("• play / pause / stop")
        Text("• volume up / down")
    }
}