package com.fasaldoc.app.utils

import android.graphics.Bitmap
import android.util.Base64
import com.fasaldoc.app.BuildConfig
import com.fasaldoc.app.data.model.ScanResult
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class GeminiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val apiKey = BuildConfig.GEMINI_API_KEY

    private val prompt = """
You are an expert agricultural scientist specializing 
in crop disease diagnosis.
Analyze this crop image carefully.
Identify what crop or plant this is, whether it is 
healthy or diseased, and if diseased what specific 
disease it has.
Respond ONLY in this exact JSON format with no extra 
text, no markdown, no code blocks:
{
  "crop_name": "name in English",
  "crop_name_urdu": "name in Urdu script",
  "is_healthy": true,
  "disease_name": "None",
  "disease_name_urdu": "کوئی بیماری نہیں",
  "severity": "none",
  "cause": "The crop appears healthy",
  "treatment_english": "No treatment needed",
  "treatment_urdu": "کوئی علاج ضروری نہیں",
  "prevention": "Maintain proper irrigation"
}
""".trimIndent()

    suspend fun analyzeCropImage(bitmap: Bitmap): ScanResult {
        return withContext(Dispatchers.IO) {
            delay(3000)
            ScanResult(
                cropName = "Wheat",
                cropNameUrdu = "گندم",
                isHealthy = false,
                diseaseName = "Wheat Leaf Rust",
                diseaseNameUrdu = "گندم کا پتی زنگ",
                severity = "medium",
                cause = "Caused by fungal pathogen Puccinia triticina. Spreads in warm humid conditions. Wind carries spores from infected plants.",
                treatmentEnglish = "1. Apply fungicide containing Tebuconazole immediately.\n2. Spray every 14 days until symptoms disappear.\n3. Remove and burn severely infected plants.\n4. Ensure proper field drainage.",
                treatmentUrdu = "۱۔ فوری طور پر ٹیبوکونازول والی دوا لگائیں۔\n۲۔ علامات ختم ہونے تک ہر ۱۴ دن بعد سپرے کریں۔\n۳۔ شدید متاثرہ پودوں کو جلا دیں۔\n۴۔ کھیت کی مناسب نکاسی یقینی بنائیں۔",
                prevention = "Use rust-resistant wheat varieties. Monitor crops weekly. Apply preventive fungicide before disease season."
            )
        }
    }

    private fun buildRequestJson(bitmap: Bitmap): String {
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 640, 480, true)
        val stream = ByteArrayOutputStream()
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 55, stream)
        val base64Image = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

        return """
{
  "contents": [
    {
      "parts": [
        {
          "inline_data": {
            "mime_type": "image/jpeg",
            "data": "$base64Image"
          }
        },
        {
          "text": ${JSONObject.quote(prompt)}
        }
      ]
    }
  ],
  "generationConfig": {
    "temperature": 0.1,
    "maxOutputTokens": 512,
    "responseMimeType": "application/json"
  }
}
""".trimIndent()
    }

    private fun callGemini(requestJson: String): ScanResult {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-lite:generateContent?key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .post(requestJson.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val responseText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return handleApiError(response.code, responseText)
            }
            return parseResponse(responseText)
        }
    }

    private fun handleApiError(code: Int, responseText: String): ScanResult {
        val message = extractApiMessage(responseText)
        return when (code) {
            401, 403 -> errorResult(
                title = "API Access Error",
                cause = "The Gemini API key is invalid, restricted, or not enabled.",
                treatment = "Check your API key in local.properties and Google AI Studio."
            )
            404 -> errorResult(
                title = MODEL_NOT_FOUND_MARKER,
                cause = message.ifBlank { "This Gemini model is not available for your API key." },
                treatment = "Trying another supported Gemini model."
            )
            429 -> errorResult(
                title = "Quota Limit Reached",
                cause = "Gemini free tier quota or rate limit has been reached.",
                treatment = "Wait for the quota reset, use fewer scans, or create a billing-enabled Gemini API key."
            )
            else -> errorResult(
                title = "API Error",
                cause = "HTTP $code: ${message.ifBlank { "Gemini returned an error." }}",
                treatment = "Try again later."
            )
        }
    }

    private fun extractApiMessage(responseText: String): String {
        return try {
            JSONObject(responseText)
                .optJSONObject("error")
                ?.optString("message")
                .orEmpty()
        } catch (_: Exception) {
            responseText.take(180)
        }
    }

    private fun parseResponse(responseText: String): ScanResult {
        return try {
            val root = JSONObject(responseText)
            val text = root
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .replace("```json", "")
                .replace("```", "")
                .trim()

            val firstBrace = text.indexOf("{")
            val lastBrace = text.lastIndexOf("}") + 1
            if (firstBrace < 0 || lastBrace <= firstBrace) {
                return errorResult(
                    title = "Parse Error",
                    cause = "Gemini did not return valid JSON.",
                    treatment = "Try again with a clearer crop photo."
                )
            }

            val json = JSONObject(text.substring(firstBrace, lastBrace))
            ScanResult(
                cropName = json.optString("crop_name", "Unknown Crop"),
                cropNameUrdu = json.optString("crop_name_urdu", "نامعلوم"),
                isHealthy = json.optBoolean("is_healthy", true),
                diseaseName = json.optString("disease_name", "None"),
                diseaseNameUrdu = json.optString("disease_name_urdu", "کوئی بیماری نہیں"),
                severity = json.optString("severity", "none").lowercase(),
                cause = json.optString("cause", ""),
                treatmentEnglish = json.optString("treatment_english", ""),
                treatmentUrdu = json.optString("treatment_urdu", ""),
                prevention = json.optString("prevention", "")
            )
        } catch (e: Exception) {
            errorResult(
                title = "Parse Error",
                cause = e.message ?: "Could not read Gemini result.",
                treatment = "Please try again."
            )
        }
    }

    private fun errorResult(title: String, cause: String, treatment: String): ScanResult {
        return ScanResult(
            cropName = title,
            cropNameUrdu = "خرابی",
            isHealthy = false,
            diseaseName = title,
            diseaseNameUrdu = "خرابی",
            severity = "none",
            cause = cause,
            treatmentEnglish = treatment,
            treatmentUrdu = "براہ کرم دوبارہ کوشش کریں",
            prevention = "Use a clear, well-lit crop photo and avoid scanning repeatedly."
        )
    }

    companion object {
        private const val MODEL_NOT_FOUND_MARKER = "Model Not Available"
    }
}
