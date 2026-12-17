package com.golda.veniceseedream.data

import android.content.Context
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class GalleryItem(
    val id: String,
    val prompt: String,
    /** Label rasio pilihan pengguna, mis. "9:16" atau "Auto". */
    val aspectRatio: String,
    val fileName: String,
    val createdAt: Long,
    /** "text2image" atau "img2img" — item lama dianggap text2image. */
    val mode: String = MODE_TEXT2IMAGE,
    /** Model yang dipakai; item lama (sebelum ada field ini) kosong. */
    val model: String = "",
    /** Ukuran piksel asli hasil, mis. "1024×1792" (diisi saat selesai). */
    val actualSize: String = "",
    /** "pending" (lagi dibuat), "done", atau "failed" (lihat [error]). */
    val status: String = STATUS_DONE,
    val error: String = ""
) {
    fun file(dir: File): File = File(dir, fileName)

    val isImg2Img: Boolean get() = mode == MODE_IMG2IMG
    val isPending: Boolean get() = status == STATUS_PENDING
    val isFailed: Boolean get() = status == STATUS_FAILED
    val isDone: Boolean get() = status == STATUS_DONE

    /**
     * Rasio yang ditampilkan di kartu: untuk gambar selesai, rasio asli
     * dari piksel hasil (di-snap ke rasio dikenal terdekat), supaya kartu
     * tidak menampilkan "Auto" di samping "9:16" untuk hasil yang sama.
     * Kartu pending/gagal menampilkan pilihan pengguna.
     */
    val displayRatio: String
        get() {
            if (!isDone) return aspectRatio
            val parts = actualSize.split("×", "x", "X")
            val w = parts.getOrNull(0)?.trim()?.toDoubleOrNull() ?: return aspectRatio
            val h = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return aspectRatio
            if (w <= 0 || h <= 0) return aspectRatio
            val actual = w / h
            val known = listOf(
                "1:1" to 1.0, "9:16" to 9.0 / 16, "16:9" to 16.0 / 9,
                "3:4" to 3.0 / 4, "4:3" to 4.0 / 3, "2:3" to 2.0 / 3,
                "3:2" to 3.0 / 2, "4:5" to 4.0 / 5, "5:4" to 5.0 / 4,
                "21:9" to 21.0 / 9, "9:21" to 9.0 / 21
            )
            val nearest = known.minByOrNull { kotlin.math.abs(it.second - actual) }
            return if (nearest != null &&
                kotlin.math.abs(nearest.second - actual) / actual < 0.03
            ) nearest.first else aspectRatio
        }

    /** Label info: "seedream-v5-5 • 9:16 • 1024×1792". */
    val infoText: String
        get() = when {
            isPending -> "Sedang dibuat…"
            isFailed -> "Gagal dibuat"
            else -> listOf(model, displayRatio, actualSize)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
        }

    companion object {
        const val MODE_TEXT2IMAGE = "text2image"
        const val MODE_IMG2IMG = "img2img"
        const val STATUS_PENDING = "pending"
        const val STATUS_DONE = "done"
        const val STATUS_FAILED = "failed"
    }
}

/**
 * Galeri lokal: file PNG di filesDir/gallery/, metadata di index.json.
 * Filosofi "tekan Generate, lalu lupakan": item pending dibuat begitu
 * tombol ditekan, lalu berubah jadi done/failed di Galeri. Beberapa
 * generate boleh jalan barengan, jadi tulis-index dikunci [mutex].
 */
class GalleryStore(context: Context) {

    val galleryDir: File = File(context.filesDir, "gallery").apply { mkdirs() }
    private val indexFile: File = File(galleryDir, "index.json")
    private val mutex = Mutex()

    suspend fun load(): List<GalleryItem> = withContext(Dispatchers.IO) {
        mutex.withLock { readIndex() }
    }

    /** Buat item pending di galeri — dipanggil begitu tombol Generate ditekan. */
    suspend fun addPending(
        prompt: String,
        aspectRatio: String,
        mode: String,
        model: String
    ): GalleryItem = withContext(Dispatchers.IO) {
        mutex.withLock {
            val item = GalleryItem(
                id = UUID.randomUUID().toString(),
                prompt = prompt,
                aspectRatio = aspectRatio,
                fileName = "",
                createdAt = System.currentTimeMillis(),
                mode = mode,
                model = model,
                status = GalleryItem.STATUS_PENDING
            )
            writeIndex(listOf(item) + readIndex())
            item
        }
    }

    /**
     * Ubah item pending jadi done dan simpan gambarnya, sekalian mencatat
     * ukuran piksel aslinya. Mengembalikan null kalau itemnya sudah
     * dihapus pengguna selagi proses jalan.
     */
    suspend fun completePending(item: GalleryItem, pngBytes: ByteArray): GalleryItem? =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val items = readIndex()
                if (items.none { it.id == item.id }) return@withLock null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size, bounds)
                val actualSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    "${bounds.outWidth}×${bounds.outHeight}"
                } else {
                    ""
                }
                val prefix = if (item.isImg2Img) "edit" else "venice"
                val done = item.copy(
                    status = GalleryItem.STATUS_DONE,
                    fileName = "${prefix}_${System.currentTimeMillis()}.png",
                    actualSize = actualSize,
                    error = ""
                )
                File(galleryDir, done.fileName).writeBytes(pngBytes)
                writeIndex(items.map { if (it.id == item.id) done else it })
                done
            }
        }

    /** Ubah item pending jadi failed, lengkap dengan pesan errornya. */
    suspend fun failPending(item: GalleryItem, errorMessage: String): GalleryItem =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val failed = item.copy(
                    status = GalleryItem.STATUS_FAILED,
                    error = errorMessage
                )
                writeIndex(readIndex().map { if (it.id == item.id) failed else it })
                failed
            }
        }

    /**
     * Item pending peninggalan sesi sebelumnya tidak mungkin selesai —
     * ubah jadi failed. Hanya dipanggil sekali di init ViewModel.
     */
    suspend fun failStalePending() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val items = readIndex()
            if (items.any { it.isPending }) {
                writeIndex(items.map {
                    if (it.isPending) {
                        it.copy(
                            status = GalleryItem.STATUS_FAILED,
                            error = "Prosesnya terputus karena aplikasi ditutup sebelum selesai."
                        )
                    } else it
                })
            }
        }
    }

    suspend fun delete(item: GalleryItem) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (item.fileName.isNotBlank()) File(galleryDir, item.fileName).delete()
            writeIndex(readIndex().filter { it.id != item.id })
        }
    }

    private fun readIndex(): List<GalleryItem> {
        if (!indexFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(indexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    if (id.isBlank()) continue
                    add(
                        GalleryItem(
                            id = id,
                            prompt = o.optString("prompt"),
                            aspectRatio = o.optString("aspectRatio"),
                            fileName = o.optString("fileName"),
                            createdAt = o.optLong("createdAt"),
                            mode = o.optString("mode").ifBlank { GalleryItem.MODE_TEXT2IMAGE },
                            model = o.optString("model"),
                            actualSize = o.optString("actualSize"),
                            status = o.optString("status").ifBlank { GalleryItem.STATUS_DONE },
                            error = o.optString("error")
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeIndex(items: List<GalleryItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("prompt", item.prompt)
                    put("aspectRatio", item.aspectRatio)
                    put("fileName", item.fileName)
                    put("createdAt", item.createdAt)
                    put("mode", item.mode)
                    put("model", item.model)
                    put("actualSize", item.actualSize)
                    put("status", item.status)
                    put("error", item.error)
                }
            )
        }
        indexFile.writeText(arr.toString())
    }
}
