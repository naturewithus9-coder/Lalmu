package com.lalmu.editor

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AiPlan(val summary: String, val suggestions: List<String>, val captionDraft: String)

object AiPlanner {
 data class CutSuggestion(val startMs: Long, val endMs: Long)
 fun silenceCuts(samples: ShortArray, sampleRate: Int, threshold: Int = 500, windowMs: Int = 1000): List<CutSuggestion> {
  require(sampleRate > 0 && threshold in 0..32767 && windowMs > 0)
  val window = (sampleRate.toLong() * windowMs / 1000).coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
  val cuts = mutableListOf<CutSuggestion>()
  var i = 0
  while (i + window <= samples.size) {
   var peak = 0
   for (j in i until i + window) peak = maxOf(peak, kotlin.math.abs(samples[j].toInt()))
   if (peak < threshold) cuts.add(CutSuggestion(i.toLong() * 1000 / sampleRate, (i + window).toLong() * 1000 / sampleRate))
   i += window
  }
  return cuts
 }
 fun freePlan(durationMs: Long, instruction: String): AiPlan {
  require(durationMs > 0 && instruction.isNotBlank())
  val seconds = durationMs / 1000.0
  return AiPlan("निःशुल्क स्थानीय सम्पादन योजना", listOf("अनावश्यक भाग आफैं preview गरेर काट्नुहोस्।", "भिडियो अवधि: $seconds सेकेन्ड।", "सुरुमा छोटो शीर्षक राख्नुहोस्।", "संगीत र subtitle जाँचेर export गर्नुहोस्।"), instruction.take(80))
 }
 fun chatPrompt(durationMs: Long, instruction: String): String =
  "You are a Nepali video editing assistant. Video duration: $durationMs milliseconds. Goal: $instruction. Metadata only; no video/audio/transcript. Never invent scenes or speech. Reply ONLY JSON: {\"summary\":\"...\",\"suggestions\":[\"...\"],\"captionDraft\":\"short Nepali title, not transcript\"}"
 fun parseChat(raw: String): AiPlan {
  val clean = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
  require(clean.length <= 16000) { "Response too long" }
  val obj = JSONObject(clean)
  val list = obj.optJSONArray("suggestions") ?: JSONArray()
  return AiPlan(obj.getString("summary").take(1000), (0 until minOf(list.length(), 12)).map { list.getString(it).take(500) }, obj.optString("captionDraft").take(200))
 }
 fun plan(key: String, model: String, durationMs: Long, instruction: String): AiPlan {
  require(key.isNotBlank() && model.matches(Regex("[A-Za-z0-9._-]+"))) { "Enter API key and valid model name" }
  require(durationMs > 0 && instruction.isNotBlank()) { "Import a video and enter your editing goal" }
  val prompt = "You are a Nepali video editing assistant. Video duration: $durationMs milliseconds. User goal: $instruction. You have metadata only, no video, audio or transcript. Do not invent scene or speech details. Return JSON with summary (string), suggestions (array of strings), captionDraft (optional short Nepali title, not transcript). No markdown."
  val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
   .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
  val conn = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent").openConnection() as HttpURLConnection
  try {
   conn.requestMethod = "POST"
   conn.connectTimeout = 20000
   conn.readTimeout = 60000
   conn.doOutput = true
   conn.setRequestProperty("Content-Type", "application/json")
   conn.setRequestProperty("x-goog-api-key", key)
   conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
   val status = conn.responseCode
   if (status !in 200..299) throw IllegalStateException("AI request failed (HTTP $status). Check API access, model and network.")
   val response = conn.inputStream.bufferedReader().use { it.readText() }
   val raw = JSONObject(response).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
   val obj = JSONObject(raw)
   val list = obj.optJSONArray("suggestions") ?: JSONArray()
   return AiPlan(obj.getString("summary"), (0 until minOf(list.length(), 12)).map { list.getString(it) }, obj.optString("captionDraft").take(200))
  } finally { conn.disconnect() }
 }
}
