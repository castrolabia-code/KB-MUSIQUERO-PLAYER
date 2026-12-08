package com.castrolabs.kbmusiquero

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableStateOf
import com.castrolabs.kbmusiquero.ui.KbRoot

class MainActivity : AppCompatActivity() {
    private val incoming = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) incoming.value = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data
        setContent { KbRoot(incomingUri = incoming.value, onIncomingConsumed = { incoming.value = null }) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_VIEW) incoming.value = intent.data
    }
}
