package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.auth.AuthScreen
import com.example.scanner.PoliceScannerService
import com.example.scanner.ScannerAction
import com.example.scanner.ScannerServiceBridge
import com.example.ui.screens.IntroVideoScreen
import com.example.ui.screens.MainGameScreen
import com.example.ui.theme.KrappyLifeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleScannerIntent(intent)
        setContent {
            KrappyLifeTheme {
                KrappyAppRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleScannerIntent(intent)
    }

    private fun handleScannerIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(PoliceScannerService.EXTRA_OPEN_SCANNER, false) == true) {
            ScannerServiceBridge.emitAction(ScannerAction.OPEN_SCANNER)
        }
    }
}

@Composable
fun KrappyAppRoot() {
    var showIntro by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (showIntro) {
        IntroVideoScreen(onIntroFinished = { showIntro = false })
    } else {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        } else {
            key(user.uid) {
                val resolvedEmail = user.email?.takeIf { it.isNotBlank() }
                    ?: user.providerData.firstNotNullOfOrNull { it.email?.takeIf { e -> e.isNotBlank() } }.orEmpty()
                MainGameScreen(
                    currentUserId = user.uid,
                    currentUserEmail = resolvedEmail,
                    onSignedOut = { currentUser = null },
                )
            }
        }
    }
}
