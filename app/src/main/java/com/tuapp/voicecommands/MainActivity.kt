package com.tuapp.voicecommands

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val textView = TextView(this).apply {
            text = "VoiceCommands funcionando 🎤"
            textSize = 24f
        }
        setContentView(textView)
    }
}
