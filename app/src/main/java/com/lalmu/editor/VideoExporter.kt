package com.lalmu.editor

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import java.io.File

@OptIn(UnstableApi::class)
class VideoExporter(private val context: Context) {
 private val handler = Handler(Looper.getMainLooper())
 private var transformer: Transformer? = null
 private var poll: Runnable? = null
 fun cancel() { poll?.let { handler.removeCallbacks(it) }; transformer?.cancel(); transformer = null }
 fun export(uri: Uri, clips: List<Clip>, audio: Uri?, mute: Boolean, captions: List<Caption>, progress: (Int) -> Unit, complete: (File?, String?) -> Unit) {
  cancel()
  if (clips.isEmpty() || clips.any { it.startMs < 0 || it.endMs <= it.startMs }) { complete(null, "Invalid or empty edit plan"); return }
  val output = File(context.cacheDir, "lalmu-${System.currentTimeMillis()}.mp4")
  var offset = 0L
  val items = clips.map { clip ->
   val media = MediaItem.Builder().setUri(uri).setClippingConfiguration(
    MediaItem.ClippingConfiguration.Builder().setStartPositionMs(clip.startMs).setEndPositionMs(clip.endMs).build()
   ).build()
   val effects = captionEffects(captions, offset)
   offset += clip.duration
   EditedMediaItem.Builder(media).setRemoveAudio(mute).setEffects(effects).build()
  }
  val videoSequence = EditedMediaItemSequence(items)
  val composition = if (audio == null) Composition.Builder(videoSequence).build() else {
   val total = clips.sumOf { it.endMs - it.startMs }
   val retriever = android.media.MediaMetadataRetriever()
   val audioDuration = try {
    retriever.setDataSource(context, audio)
    retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
   } catch (_: Exception) { null } finally { retriever.release() }
   val audioBuilder = MediaItem.Builder().setUri(audio)
   if (audioDuration != null && audioDuration > total) {
    audioBuilder.setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setEndPositionMs(total).build())
   }
   val audioItem = audioBuilder.build()
   val track = EditedMediaItemSequence(listOf(EditedMediaItem.Builder(audioItem).setRemoveVideo(true).build()))
   Composition.Builder(videoSequence, track).build()
  }
  val t = Transformer.Builder(context).addListener(object : Transformer.Listener {
   override fun onCompleted(composition: Composition, exportResult: ExportResult) {
    poll?.let { handler.removeCallbacks(it) }; transformer = null; progress(100); complete(output, null)
   }
   override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
    poll?.let { handler.removeCallbacks(it) }; transformer = null; output.delete(); complete(null, exportException.message ?: "Export failed")
   }
  }).build()
  transformer = t
  val holder = ProgressHolder()
  val task = object : Runnable { override fun run() {
   if (transformer !== t) return
   if (t.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) progress(holder.progress)
   handler.postDelayed(this, 300)
  } }
  poll = task
  try { t.start(composition, output.absolutePath); handler.post(task) }
  catch (e: Exception) { transformer = null; output.delete(); complete(null, e.message ?: "Could not start export") }
 }
}
