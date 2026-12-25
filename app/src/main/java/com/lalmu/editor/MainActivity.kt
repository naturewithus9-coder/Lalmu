package com.lalmu.editor

import android.net.Uri
import android.os.Bundle
import android.media.MediaMetadataRetriever
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
 var clips by remember { mutableStateOf<List<Clip>>(emptyList()) }
 var audio by remember { mutableStateOf<Uri?>(null) }
 var captions by remember { mutableStateOf<List<Caption>>(emptyList()) }
 var captionText by remember { mutableStateOf("") }
 var startText by remember { mutableStateOf("0") }
 var endText by remember { mutableStateOf("5") }
 var fontSize by remember { mutableFloatStateOf(48f) }
 var colorIndex by remember { mutableIntStateOf(0) }
 var boldText by remember { mutableStateOf(true) }
 var mute by remember { mutableStateOf(false) }
 var result by remember { mutableStateOf<Uri?>(null) }
 var status by remember { mutableStateOf("") }
 var progress by remember { mutableIntStateOf(-1) }
 val context = androidx.compose.ui.platform.LocalContext.current
 val exporter = remember { VideoExporter(context) }
 DisposableEffect(exporter) { onDispose { exporter.cancel() } }
 val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { dest ->
  if (dest != null) try { result?.let { src -> context.contentResolver.openOutputStream(dest)?.use { out -> java.io.File(src.path!!).inputStream().use { it.copyTo(out) } } }; status = "Saved" } catch (e: Exception) { status = e.message ?: "Save failed" }
 }
 val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) { audio = uri; result = null } }
 val voicePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { response -> response.data?.data?.let { audio = it; result = null } }
 val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) { video = uri; val retriever = MediaMetadataRetriever(); try { retriever.setDataSource(this, uri); duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L } catch (_: Exception) { duration = 0L } finally { retriever.release(); clips = if (duration > 0) listOf(Clip(1, 0, duration)) else emptyList(); result = null } } }
 MaterialTheme(colorScheme = darkColorScheme()) {
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
     if (screen == "Manual Editor" && duration > 0) {
      Timeline(duration, clips) { clips = it; result = null }
Text("Text / नेपाली Subtitle", style = MaterialTheme.typography.titleMedium)
OutlinedTextField(value = captionText, onValueChange = { captionText = it }, label = { Text("Text / Subtitle") }, modifier = Modifier.fillMaxWidth())
Row { OutlinedTextField(value = startText, onValueChange = { startText = it }, label = { Text("Start sec") }, modifier = Modifier.weight(1f)); OutlinedTextField(value = endText, onValueChange = { endText = it }, label = { Text("End sec") }, modifier = Modifier.weight(1f)) }
Text("Font size: " + fontSize.toInt())
Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 24f..96f)
val colors = listOf(android.graphics.Color.WHITE, android.graphics.Color.YELLOW, android.graphics.Color.CYAN)
Row { listOf("White", "Yellow", "Cyan").forEachIndexed { i, name -> FilterChip(selected = colorIndex == i, onClick = { colorIndex = i }, label = { Text(name) }) } }
Row { Checkbox(checked = boldText, onCheckedChange = { boldText = it }); Text("Bold") }
Button(onClick = {
 val start = startText.toDoubleOrNull(); val end = endText.toDoubleOrNull(); val total = clips.sumOf { it.duration }
 if (captionText.isBlank() || start == null || end == null || start < 0 || end <= start || end * 1000 > total) status = "Enter text and valid subtitle times within edited duration"
 else { captions = captions + Caption(captionText, (start * 1000).toLong(), (end * 1000).toLong(), fontSize, colors[colorIndex], boldText); captionText = ""; result = null; status = "Subtitle added" }
}) { Text("Add subtitle") }
captions.forEachIndexed { i, c -> Row { Text(c.text, modifier = Modifier.weight(1f)); TextButton(onClick = { captions = captions.filterIndexed { j, _ -> i != j }; result = null }) { Text("Remove") } } }
Text("Clip transition: Hard cut")
      Text("Audio / Music")
      Button(onClick = { audioPicker.launch("audio/*") }) { Text("Import music") }
      Button(onClick = { try { voicePicker.launch(android.content.Intent(android.provider.MediaStore.Audio.Media.RECORD_SOUND_ACTION)) } catch (e: Exception) { status = "No voice recorder available: ${e.message}" } }) { Text("Record voice-over") }
      Text(if (audio == null) "No added audio" else "Audio selected")
      Button(onClick = { audio = null; result = null }) { Text("Remove added audio") }
      Row { Checkbox(checked = mute, onCheckedChange = { mute = it; result = null }); Text("Mute original video") }
      Button(onClick = { progress = 0; status = "Exporting"; exporter.export(video!!, clips, audio, mute, captions, { progress = it }, { file, error -> progress = -1; status = error ?: "Export ready"; result = file?.let { Uri.fromFile(it) } }) }, enabled = clips.isNotEmpty() && progress < 0) { Text("Export MP4") }
      if (progress >= 0) { Text("Rendering ${progress}%"); Button(onClick = { exporter.cancel(); progress = -1; status = "Cancelled" }) { Text("Cancel") } }
      if (status.isNotEmpty()) Text(status)
      result?.let { VideoPreview(it); Button(onClick = { save.launch("Lalmu.mp4") }) { Text("Save MP4") } }
     }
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
