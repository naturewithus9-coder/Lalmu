package com.lalmu.editor

import android.net.Uri
import android.os.Bundle
import android.media.MediaMetadataRetriever
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { Lalmu() } }
}
@Composable fun Lalmu() {
 var screen by remember { mutableStateOf("Home") }
 var video by remember { mutableStateOf<Uri?>(null) }
 var duration by remember { mutableLongStateOf(0L) }
 val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) { video = uri; val retriever = MediaMetadataRetriever(); try { retriever.setDataSource(this, uri); duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L } catch (_: Exception) { duration = 0L } finally { retriever.release() } } }
 MaterialTheme(colorScheme = darkColorScheme()) {
  Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
   Text("Lalmu", style = MaterialTheme.typography.headlineLarge)
   Text(screen, style = MaterialTheme.typography.titleLarge)
   if (screen == "Home") {
    listOf("New Project", "AI Editor", "Manual Editor", "My Projects", "Settings").forEach { label ->
     Button(onClick = { screen = label }, modifier = Modifier.fillMaxWidth()) { Text(label) }
    }
   } else {
    OutlinedButton(onClick = { screen = "Home" }) { Text("Home") }
    if (screen == "New Project" || screen == "AI Editor" || screen == "Manual Editor") {
     Button(onClick = { picker.launch("video/*") }) { Text("Import video") }
     video?.let { VideoPreview(it) }
     if (screen == "AI Editor") Text("AI planning and approval: not implemented yet.")
     if (screen == "Manual Editor" && duration > 0) Timeline(duration)
    } else Text("Coming in a future phase.")
   }
  }
 }
}
@Composable fun VideoPreview(uri: Uri) {
 val context = androidx.compose.ui.platform.LocalContext.current
 val player = remember(uri) { ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(uri)); prepare() } }
 DisposableEffect(player) { onDispose { player.release() } }
 AndroidView(factory = { PlayerView(it).apply { this.player = player } }, modifier = Modifier.fillMaxWidth().height(260.dp))
}
