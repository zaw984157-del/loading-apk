package com.loading.recap

import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LoadingStudioApp()
        }
    }
}

private val BgDark = Color(0xFF0E1116)
private val CardDark = Color(0xFF171C24)
private val Gold = Color(0xFFE5B53B)
private val TextLight = Color(0xFFF3F4F6)
private val TextMuted = Color(0xFF9CA3AF)

@Composable
fun LoadingStudioApp() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var selectedPart by remember { mutableIntStateOf(1) }
    var scriptText by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Ready - Step 1/6") }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
                ttsReady = true
            }
        }
        engine
    }

    DisposableEffect(Unit) {
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            statusMessage = "Video selected: ${uri.lastPathSegment ?: "movie.mp4"}"
        }
    }

    val txtPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                scriptText = content
                statusMessage = "Loaded ${content.lines().size} script lines"
            }
        }
    }

    val masterPrompt = """
        Summarize Part $selectedPart of this movie recap in clear Burmese with timestamps [00:00].
        Keep narration concise, engaging, and ready for voiceover.
    """.trimIndent()

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BgDark)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Loading",
                color = Gold,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Movie Recap Studio (Free AI + Local Engine)",
                color = TextMuted,
                fontSize = 13.sp
            )

            StudioCard(title = "1. Video Source") {
                Text(
                    text = selectedVideoUri?.lastPathSegment ?: "No video selected yet",
                    color = TextLight,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { videoPicker.launch("video/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black)
                ) {
                    Text("Select Video", fontWeight = FontWeight.SemiBold)
                }
            }

            StudioCard(title = "2. Part Selector") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..4).forEach { part ->
                        FilterChip(
                            selected = selectedPart == part,
                            onClick = { selectedPart = part },
                            label = { Text("Part $part") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Gold,
                                selectedLabelColor = Color.Black,
                                labelColor = TextLight
                            )
                        )
                    }
                }
            }

            StudioCard(title = "3. Free AI Prompt") {
                Text(text = masterPrompt, color = TextMuted, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(masterPrompt))
                        statusMessage = "Master prompt copied for Part $selectedPart"
                    }) {
                        Text("Copy Prompt", color = Gold)
                    }
                    OutlinedButton(onClick = { txtPicker.launch("text/*") }) {
                        Text("Import .TXT", color = Gold)
                    }
                }
            }

            StudioCard(title = "4. Script & Free TTS Preview") {
                OutlinedTextField(
                    value = scriptText,
                    onValueChange = { scriptText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    placeholder = { Text("Paste or import recap script here...", color = TextMuted) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val sample = scriptText.take(250).ifBlank { "Loading studio voice test ready." }
                            if (ttsReady) {
                                tts?.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "preview")
                                statusMessage = "Playing TTS preview"
                            } else {
                                statusMessage = "TTS engine initializing"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black)
                    ) {
                        Text("Test Voice", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(onClick = {
                        val lines = parseScriptLines(scriptText)
                        statusMessage = "Parsed ${lines.size} segments"
                    }) {
                        Text("Parse Lines", color = Gold)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Gold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .background(CardDark, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text(text = statusMessage, color = TextLight, fontSize = 13.sp)
            }
        }
    }
}

private fun parseScriptLines(raw: String): List<String> {
    return raw.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

@Composable
private fun StudioCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, color = Gold, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}
