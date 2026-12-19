package com.tuapp.voicecommands

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var resultText: TextView
    private lateinit var btnToggle: Button

    private var recognizer: VoskRecognizer? = null
    private var listening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        statusText = TextView(this).apply {
            text = "Listo"
            textSize = 18f
        }
        resultText = TextView(this).apply {
            text = "..."
            textSize = 24f
            setPadding(0, 32, 0, 32)
        }
        btnToggle = Button(this).apply {
            text = "Hablar"
            setOnClickListener { toggle() }
        }

        layout.addView(statusText)
        layout.addView(btnToggle)
        layout.addView(resultText)
        setContentView(layout)
    }

    private fun toggle() {
        if (listening) {
            recognizer?.finalizeResult()
            recognizer?.stop()
            recognizer = null
            listening = false
            btnToggle.text = "Hablar"
            statusText.text = "Detenido"
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return
        }

        startListening()
    }

    private fun startListening() {
        statusText.text = "Escuchando..."
        resultText.text = "..."
        listening = true
        btnToggle.text = "Detener"

        recognizer = VoskRecognizer(
            context = applicationContext,
            onPartial = { partial ->
                runOnUiThread { resultText.text = partial }
            },
            onResult = { text ->
                runOnUiThread { resultText.text = text }
            },
            onError = { err ->
                runOnUiThread { statusText.text = "Error: $err" }
            }
        )
        recognizer?.start()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else {
            statusText.text = "Permiso de micrófono denegado"
        }
    }

    override fun onDestroy() {
        recognizer?.stop()
        super.onDestroy()
    }
}
