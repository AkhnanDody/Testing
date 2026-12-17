package com.golda.veniceseedream.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Panggilan langsung ke Venice API.
 *
 * Resolusi dikunci mati ke 1K di semua jalur biar irit credits —
 * tidak ada pilihan resolusi di UI dan tidak ada parameter resolusi
 * yang bisa diubah dari luar file ini.
 *
 * - Teks saja  : POST /image/generate  (seedream-v5-5 / krea-2-turbo)
 * - 1 referensi: POST /image/edit      (seedream-v5-5-edit)
 * - 2 referensi: POST /image/multi-edit (seedream-v5-5-edit, field modelId)
 */
object VeniceApi {

    private const val BASE_URL = "https://api.venice.ai/api/v1"
    private const val RESOLUTION = "1K"
    const val EDIT_MODEL = "seedream-v5-5-edit"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .callTimeout(210, TimeUnit.SECONDS)
        .build()

    class VeniceException(message: String) : Exception(message)

    /**
     * Generate dari teks. [aspectRatio] null = Auto (tidak dikirim,
     * model memakai rasio default-nya).
     */
    suspend fun generate(
        apiKey: String,
        model: String,
        prompt: String,
        aspectRatio: String?
    ): ByteArray = withContext(Dispatchers.IO) {
        requireKeyAndPrompt(apiKey, prompt)

        val payload = JSONObject().apply {
            put("model", model)
            put("prompt", prompt)
            put("resolution", RESOLUTION)
            if (aspectRatio != null) put("aspect_ratio", aspectRatio)
            put("format", "png")
            put("safe_mode", false)
        }

        val text = executeJson(apiKey, "$BASE_URL/image/generate", payload)
        val data = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw VeniceException("Response Venice nggak bisa dibaca: ${e.message}")
        }
        val b64 = extractBase64(data)
            ?: throw VeniceException("Gambar nggak ketemu di response Venice")
        try {
            Base64.decode(b64, Base64.DEFAULT)
        } catch (e: Exception) {
            throw VeniceException("Data gambar dari Venice rusak: ${e.message}")
        }
    }

    /**
     * Edit gambar dengan 1–2 referensi (sudah dikompresi maks 1024px).
     * Gambar pertama adalah gambar dasar, gambar kedua referensi tambahan.
     * Respons kedua endpoint edit adalah gambar mentah (binary), bukan JSON.
     * [aspectRatio] null = Auto (mengikuti gambar referensi pertama).
     */
    suspend fun editImage(
        apiKey: String,
        prompt: String,
        imagesBase64: List<String>,
        aspectRatio: String?
    ): ByteArray = withContext(Dispatchers.IO) {
        requireKeyAndPrompt(apiKey, prompt)
        val images = imagesBase64.filter { it.isNotBlank() }
        if (images.isEmpty()) {
            throw VeniceException("Gambar referensi belum dipilih.")
        }

        val payload: JSONObject
        val url: String
        if (images.size == 1) {
            url = "$BASE_URL/image/edit"
            payload = JSONObject().apply {
                put("model", EDIT_MODEL)
                put("image", images[0])
                put("prompt", prompt)
                if (aspectRatio != null) put("aspect_ratio", aspectRatio)
                put("resolution", RESOLUTION)
                put("output_format", "png")
                put("safe_mode", false)
            }
        } else {
            // multi-edit memakai field modelId (bukan model) — kekhasan
            // endpoint ini menurut dokumentasi Venice.
            url = "$BASE_URL/image/multi-edit"
            payload = JSONObject().apply {
                put("modelId", EDIT_MODEL)
                put("images", JSONArray(images))
                put("prompt", prompt)
                if (aspectRatio != null) put("aspect_ratio", aspectRatio)
                put("resolution", RESOLUTION)
                put("output_format", "png")
                put("safe_mode", false)
            }
        }

        executeBytes(apiKey, url, payload)
    }

    private fun requireKeyAndPrompt(apiKey: String, prompt: String) {
        if (apiKey.isBlank()) {
            throw VeniceException(
                "API key belum diisi. Ketuk lingkaran V di pojok kanan atas, lalu isi API key Venice kamu."
            )
        }
        if (prompt.isBlank()) {
            throw VeniceException("Prompt-nya kosong, isi dulu!")
        }
    }

    private fun buildRequest(apiKey: String, url: String, payload: JSONObject): Request =
        Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

    private fun executeJson(apiKey: String, url: String, payload: JSONObject): String {
        val response = try {
            client.newCall(buildRequest(apiKey, url, payload)).execute()
        } catch (e: IOException) {
            throw VeniceException("Gagal nyambung ke Venice: ${e.message}")
        }
        response.use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw VeniceException(parseErrorBody(resp.code, text))
            return text
        }
    }

    private fun executeBytes(apiKey: String, url: String, payload: JSONObject): ByteArray {
        val response = try {
            client.newCall(buildRequest(apiKey, url, payload)).execute()
        } catch (e: IOException) {
            throw VeniceException("Gagal nyambung ke Venice: ${e.message}")
        }
        response.use { resp ->
            if (!resp.isSuccessful) {
                throw VeniceException(parseErrorBody(resp.code, resp.body?.string().orEmpty()))
            }
            return resp.body?.bytes()?.takeIf { it.isNotEmpty() }
                ?: throw VeniceException("Venice nggak ngembaliin gambar")
        }
    }

    /** Baca pesan error dari body JSON; kalau bukan JSON, pakai teks mentah. */
    private fun parseErrorBody(code: Int, text: String): String {
        var err = text
        try {
            val json = JSONObject(text)
            err = json.optString("error", text)
            if (err.isBlank() || err == text) {
                val errObj = json.optJSONObject("error")
                if (errObj != null) err = errObj.optString("message", text)
            }
        } catch (_: Exception) { /* pakai teks mentah */ }
        when (code) {
            402 -> err = "Saldo credits abis! Top up dulu di venice.ai/settings/api"
            401, 403 -> err = "API key ditolak Venice ($err). Cek lagi key-nya lewat lingkaran V di kanan atas."
            422 -> err = "Venice nolak gambar/prompt ini ($err). Coba ubah prompt atau gambarnya."
        }
        return err.ifBlank { "Venice balas error $code" }
    }

    /** Utamakan "images"[0], fallback "data"[0].b64_json. */
    private fun extractBase64(data: JSONObject): String? {
        val images: JSONArray? = data.optJSONArray("images")
        if (images != null && images.length() > 0) {
            var b64 = images.optString(0)
            if (b64.contains(",")) b64 = b64.substringAfter(",", b64)
            if (b64.isNotBlank()) return b64.trim()
        }
        val arr: JSONArray? = data.optJSONArray("data")
        if (arr != null && arr.length() > 0) {
            val b64 = arr.optJSONObject(0)?.optString("b64_json").orEmpty()
            if (b64.isNotBlank()) return b64.trim()
        }
        return null
    }
}
