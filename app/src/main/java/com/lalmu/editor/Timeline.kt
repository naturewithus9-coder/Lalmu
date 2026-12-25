package com.lalmu.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class Clip(val id: Long, val startMs: Long, val endMs: Long) {
 val duration get() = endMs - startMs
}
fun splitClip(clips: List<Clip>, id: Long, at: Long): List<Clip> {
 val c = clips.find { it.id == id } ?: return clips
 if (at <= c.startMs || at >= c.endMs) return clips
 val nextId = (clips.maxOfOrNull { it.id } ?: 0L) + 1
 return clips.flatMap { if (it.id == id) listOf(c.copy(endMs = at), Clip(nextId, at, c.endMs)) else listOf(it) }
}
@Composable fun Timeline(durationMs: Long) {
 var clips by remember(durationMs) { mutableStateOf(if (durationMs > 0) listOf(Clip(1, 0, durationMs)) else emptyList()) }
 var selected by remember { mutableLongStateOf(1) }
 var cursor by remember(durationMs) { mutableLongStateOf(durationMs / 2) }
 val clip = clips.find { it.id == selected }
 Text("Timeline · ${durationMs / 1000}s")
 LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
  items(clips, key = { it.id }) { c ->
   FilterChip(selected = selected == c.id, onClick = { selected = c.id }, label = { Text("${c.startMs / 1000}–${c.endMs / 1000}s") })
  }
 }
 Text("Split position: ${cursor / 1000}s")
 if (durationMs > 0) Slider(value = cursor.toFloat(), onValueChange = { cursor = it.toLong() }, valueRange = 0f..durationMs.toFloat())
 Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
  Button(onClick = { clips = splitClip(clips, selected, cursor) }, enabled = clip != null) { Text("Split") }
  OutlinedButton(onClick = { clips = clips.filterNot { it.id == selected } }, enabled = clip != null) { Text("Remove") }
 }
 clip?.let { c ->
  Text("Trim selected clip start: ${c.startMs / 1000}s")
  if (c.endMs > 0) Slider(value = c.startMs.toFloat(), onValueChange = { clips = clips.map { if (it.id == c.id) it.copy(startMs = it.startMs.coerceAtMost(c.endMs - 1)) else it } }, valueRange = 0f..c.endMs.toFloat())
  Text("Trim selected clip end: ${c.endMs / 1000}s")
  if (c.endMs > 0) Slider(value = c.endMs.toFloat(), onValueChange = { clips = clips.map { if (it.id == c.id) it.copy(endMs = it.endMs.coerceAtLeast(c.startMs + 1)) else it } }, valueRange = 0f..durationMs.toFloat())
 }
 Text("Edit plan only. Preview and export do not yet apply these changes.", style = MaterialTheme.typography.bodySmall)
}
