package com.lalmu.editor

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AiPlan(val summary: String, val suggestions: List<String>, val captionDraft: String)

object AiPlanner {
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
