package com.example.voicecommander

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                launchVoiceRecognizer()
            } else {
                Toast.makeText(this, "Microphone permission is required", Toast.LENGTH_SHORT).show()
            }
        }

    private val speechLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val spoken = matches?.firstOrNull()?.trim().orEmpty()
                if (spoken.isNotEmpty()) {
                    handleCommand(spoken)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        val btnAccessibility = findViewById<Button>(R.id.btnAccessibility)
        val btnListen = findViewById<Button>(R.id.btnListen)

        btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        btnListen.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED
            ) {
                launchVoiceRecognizer()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun launchVoiceRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Boliyen command...")
        }
        speechLauncher.launch(intent)
    }

    private fun handleCommand(spoken: String) {
        val lower = spoken.lowercase(Locale.getDefault())
        tvStatus.text = "Heard: $spoken"

        when {
            lower.startsWith("type ") -> {
                val text = spoken.substringAfter(" ").trim()
                val ok = VoiceTypingService.instance?.typeTextIntoFocusedField(text) == true
                Toast.makeText(
                    this,
                    if (ok) "Typed: $text" else "Enable Accessibility & focus a text box",
                    Toast.LENGTH_SHORT
                ).show()
            }
            lower == "back" || lower == "peeche" -> {
                VoiceTypingService.instance?.clickBack()
            }
            lower.startsWith("call ") -> {
                val number = lower.removePrefix("call ").replace(Regex("[^0-9+]"), "")
                if (number.isNotEmpty()) {
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                }
            }
            else -> {
                val launchIntent = packageManager.getLaunchIntentForPackage(lower)
                if (launchIntent != null) {
                    startActivity(launchIntent)
                } else {
                    Toast.makeText(this, "Command not recognized: $spoken", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
