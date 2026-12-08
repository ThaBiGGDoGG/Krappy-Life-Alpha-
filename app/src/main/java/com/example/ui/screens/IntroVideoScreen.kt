package com.example.ui.screens

import android.content.Context
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.ChalkWhite
import java.io.File

fun getIntroVideoFile(context: Context): File {
    val file = File(context.cacheDir, "intro_video.mp4")
    if (!file.exists() || file.length() == 0L) {
        runCatching {
            context.assets.open("intro_video.mp4").use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
    }
    return file
}

@Composable
fun IntroVideoScreen(
    onIntroFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val videoFile = remember { getIntroVideoFile(context) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack),
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoPath(videoFile.absolutePath)
                    setOnPreparedListener { mediaPlayer ->
                        mediaPlayer.isLooping = false
                        start()
                    }
                    setOnCompletionListener {
                        onIntroFinished()
                    }
                    setOnErrorListener { _, _, _ ->
                        onIntroFinished()
                        true
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        Button(
            onClick = onIntroFinished,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Black.copy(alpha = 0.6f),
                contentColor = ChalkWhite,
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(24.dp),
        ) {
            Text(
                text = "SKIP INTRO",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}
