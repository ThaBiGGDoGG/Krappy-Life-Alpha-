package com.example.ui.screens

import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.KrappySave
import com.example.ui.components.PixelPanel
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber

@Composable
fun SkyscraperHubScreen(
    save: KrappySave,
    syncedPlatform: String = "YouTube",
    syncedUrl: String = "https://www.youtube.com/embed/jfKfPfyJRdk",
    tickerMessage: String? = null,
    modifier: Modifier = Modifier,
) {
    var selectedPlatform by remember { mutableStateOf(syncedPlatform) }
    var streamUrl by remember { mutableStateOf(syncedUrl) }
    LaunchedEffect(syncedPlatform, syncedUrl) {
        selectedPlatform = syncedPlatform
        streamUrl = syncedUrl
    }
    var chatInput by remember { mutableStateOf("") }
    val chatMessages = remember {
        mutableStateOf(
            listOf(
                "DTLA_Kingpin: Welcome to the Skyscraper VIP Watch Lounge!",
                "ShatterProof99: Anyone watching the Skid Row police scanner feeds?",
                "ThaBiGGDoGG: Remember to lock your apartment doors on 6th St!",
                "AluottoPD: LAPD air unit orbiting Downtown LA.",
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header
        PixelPanel(borderColor = RainCyan) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Default.LocationCity, contentDescription = null, tint = RainCyan)
                    Text(
                        text = "THE SKYSCRAPER VIP WATCH LOUNGE",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChalkWhite,
                    )
                }
                Text(
                    text = "LIVE: ${selectedPlatform.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RainCyan,
                )
            }
        }

        if (!tickerMessage.isNullOrBlank()) {
            Surface(
                color = StreetAmber,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "ADMIN BROADCAST: $tickerMessage",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = AsphaltBlack,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        // Platform Selectors: YouTube, Rumble, Twitch, Kick, HLS
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val platforms = listOf(
                "YouTube" to "https://www.youtube.com/embed/jfKfPfyJRdk",
                "Rumble" to "https://rumble.com/embed/v3",
                "Twitch" to "https://player.twitch.tv/?channel=monstercat",
                "Kick" to "https://kick.com",
                "HLS Stream" to "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            )
            items(platforms) { (name, url) ->
                val isSelected = selectedPlatform == name
                Button(
                    onClick = {
                        selectedPlatform = name
                        streamUrl = url
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) RainCyan else SteelPanel,
                        contentColor = if (isSelected) AsphaltBlack else ChalkWhite,
                    ),
                    modifier = Modifier.height(32.dp),
                ) {
                    Text(text = name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp))
                }
            }
        }

        // Giant Jumbotron Interactive TV (WebView)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .border(2.dp, RainCyan, RoundedCornerShape(8.dp)),
            shape = RoundedCornerShape(8.dp),
            color = BrickDark,
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        webViewClient = WebViewClient()
                        loadUrl(streamUrl)
                    }
                },
                update = { webView ->
                    webView.loadUrl(streamUrl)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Live Chat & Emotes
        PixelPanel(borderColor = BorderPixel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "VIP PENTHOUSE CHAT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StreetAmber,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(chatMessages.value) { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = ChalkWhite.copy(alpha = 0.9f),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        placeholder = { Text("Send emote / message...", fontSize = 10.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = ChalkWhite),
                    )
                    Button(
                        onClick = {
                            if (chatInput.isNotBlank()) {
                                chatMessages.value = chatMessages.value + "Krappy: $chatInput"
                                chatInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
