package com.lalmu.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Effects

data class Caption(val text: String, val startMs: Long, val endMs: Long, val size: Float = 48f, val color: Int = Color.WHITE, val bold: Boolean = true)

@OptIn(UnstableApi::class)
fun captionEffects(captions: List<Caption>, clipOffset: Long): Effects {
 val overlays: List<TextureOverlay> = captions.filter { it.text.isNotBlank() }.map { caption ->
  val bitmap = Bitmap.createBitmap(1024, 256, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)
  val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
   color = caption.color
   textSize = caption.size
   textAlign = Paint.Align.CENTER
   typeface = Typeface.create("sans-serif", if (caption.bold) Typeface.BOLD else Typeface.NORMAL)
   setShadowLayer(4f, 2f, 2f, Color.BLACK)
  }
  val lines = caption.text.split("\n")
  val step = caption.size * 1.25f
  val first = 128f - (lines.size - 1) * step / 2f - (paint.ascent() + paint.descent()) / 2f
  lines.forEachIndexed { i, line -> canvas.drawText(line, 512f, first + i * step, paint) }
  object : BitmapOverlay() {
   private val transparent = Bitmap.createBitmap(1024, 256, Bitmap.Config.ARGB_8888)
   override fun getBitmap(presentationTimeUs: Long): Bitmap {
    val globalMs = clipOffset + presentationTimeUs / 1000
    return if (globalMs >= caption.startMs && globalMs < caption.endMs) bitmap else transparent
   }
  }
 }
 return Effects(emptyList(), if (overlays.isEmpty()) emptyList() else listOf(OverlayEffect(overlays.toMutableList())))
}
