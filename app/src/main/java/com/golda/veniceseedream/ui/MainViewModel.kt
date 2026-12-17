package com.golda.veniceseedream.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.golda.veniceseedream.data.GalleryItem
import com.golda.veniceseedream.data.GalleryStore
import com.golda.veniceseedream.data.ImageCompressor
import com.golda.veniceseedream.data.SettingsStore
import com.golda.veniceseedream.data.VeniceApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        /** Referensi edit dikunci maks 2 gambar. */
        const val MAX_REFERENCES = 2
    }

    private val app = application
    private val settingsStore = SettingsStore(application)
    private val galleryStore = GalleryStore(application)

    val galleryDir: File get() = galleryStore.galleryDir

    val apiKey: StateFlow<String> = settingsStore.apiKeyFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    /** 0 = Beranda, 1 = Galeri */
    var selectedTab by mutableIntStateOf(0)
        private set

    var prompt by mutableStateOf("")
    var aspectLabel by mutableStateOf("1:1")

    /** Model teks terpilih; saat ada referensi, model edit yang dipakai. */
    var textModel by mutableStateOf(Options.MODEL_SEEDREAM)
        private set

    /** Gambar referensi edit, maks 2; kosong = generate dari teks. */
    val references = mutableStateListOf<ImageCompressor.CompressedImage>()
    var isCompressing by mutableStateOf(false)
        private set
    var referenceMessage by mutableStateOf<String?>(null)
        private set

    var galleryItems by mutableStateOf<List<GalleryItem>>(emptyList())
        private set

    val hasApiKey: Boolean get() = apiKey.value.isNotBlank()
    val isEditing: Boolean get() = references.isNotEmpty()

    /** Model yang benar-benar akan dipakai generate berikutnya. */
    val activeModel: String get() = if (isEditing) Options.MODEL_EDIT else textModel

    init {
        viewModelScope.launch {
            galleryStore.failStalePending()
            galleryItems = galleryStore.load()
        }
    }

    fun selectTab(index: Int) {
        selectedTab = index
        if (index == 1) refreshGallery()
    }

    fun saveApiKey(key: String) {
        viewModelScope.launch { settingsStore.saveApiKey(key) }
    }

    fun clearApiKey() {
        viewModelScope.launch { settingsStore.clearApiKey() }
    }

    /** Ganti model teks; rasio yang tidak didukung model baru direset ke Auto. */
    fun selectTextModel(model: String) {
        textModel = model
        if (aspectLabel !in Options.aspectsFor(model, isEditing)) {
            aspectLabel = Options.AUTO
        }
    }

    /**
     * Tambah gambar referensi dari galeri HP (maks total 2), dikompresi
     * maks 1024px. Referensi pertama membuat rasio jadi Auto, mengikuti
     * gambar dasar seperti BananaGen.
     */
    fun addReferencesFromUris(uris: List<Uri>) {
        if (uris.isEmpty() || isCompressing) return
        val slots = MAX_REFERENCES - references.size
        if (slots <= 0) {
            referenceMessage = "Maksimal $MAX_REFERENCES gambar referensi."
            return
        }
        referenceMessage = if (uris.size > slots) {
            "Hanya $slots gambar yang ditambahkan (maksimal $MAX_REFERENCES referensi)."
        } else {
            null
        }
        isCompressing = true
        viewModelScope.launch {
            try {
                for (uri in uris.take(slots)) {
                    try {
                        val compressed = ImageCompressor.compress(app, uri)
                        if (references.isEmpty()) aspectLabel = Options.AUTO
                        references.add(compressed)
                    } catch (e: Exception) {
                        referenceMessage = "Gagal memuat gambar referensi: ${e.message}"
                    }
                }
            } finally {
                isCompressing = false
            }
        }
    }

    fun removeReference(index: Int) {
        if (index in references.indices) references.removeAt(index)
        referenceMessage = null
    }

    /** Edit gambar yang sudah ada di Galeri: daftar referensi diganti 1 gambar itu. */
    fun editGalleryItem(item: GalleryItem) {
        if (isCompressing) return
        isCompressing = true
        viewModelScope.launch {
            try {
                val file = File(galleryDir, item.fileName)
                val compressed = ImageCompressor.compressBytes(file.readBytes())
                references.clear()
                references.add(compressed)
                aspectLabel = Options.AUTO
                referenceMessage = null
                selectedTab = 0
            } catch (e: Exception) {
                referenceMessage = "Gagal memuat gambar galeri: ${e.message}"
            } finally {
                isCompressing = false
            }
        }
    }

    /** Pakai lagi prompt dari item galeri (mis. yang gagal) di Beranda. */
    fun reusePrompt(item: GalleryItem) {
        prompt = item.prompt
        if (item.model in Options.TEXT_MODELS) textModel = item.model
        if (item.aspectRatio in Options.aspectsFor(textModel, isEditing)) {
            aspectLabel = item.aspectRatio
        }
        selectedTab = 0
    }

    fun refreshGallery() {
        viewModelScope.launch {
            val loaded = galleryStore.load()
            // Item pending yang lagi jalan jangan tertimpa hasil load lama.
            val inMemory = galleryItems.associateBy { it.id }
            galleryItems = loaded.map { inMemory[it.id] ?: it }
                .sortedByDescending { it.createdAt }
        }
    }

    /**
     * Filosofi generate-lalu-lupakan: snapshot prompt/rasio/model/referensi,
     * kosongkan kotak prompt dan referensi, buat kartu pending di Galeri,
     * pindah ke Galeri, proses jalan sendiri di latar. Generate berikutnya
     * bisa langsung dimulai tanpa menunggu.
     */
    fun generate() {
        val promptSnapshot = prompt.trim()
        if (promptSnapshot.isBlank() || !hasApiKey) return

        val keySnapshot = apiKey.value
        val modelSnapshot = activeModel
        val aspectSnapshot = aspectLabel
        val aspectToSend = if (aspectSnapshot == Options.AUTO) null else aspectSnapshot
        val referenceSnapshot = references.map { it.base64 }
        val mode = if (referenceSnapshot.isEmpty()) {
            GalleryItem.MODE_TEXT2IMAGE
        } else {
            GalleryItem.MODE_IMG2IMG
        }

        prompt = ""
        references.clear()
        referenceMessage = null
        selectedTab = 1

        viewModelScope.launch {
            val pending = galleryStore.addPending(
                prompt = promptSnapshot,
                aspectRatio = aspectSnapshot,
                mode = mode,
                model = modelSnapshot
            )
            galleryItems = listOf(pending) + galleryItems
            try {
                val bytes = if (referenceSnapshot.isEmpty()) {
                    VeniceApi.generate(
                        apiKey = keySnapshot,
                        model = modelSnapshot,
                        prompt = promptSnapshot,
                        aspectRatio = aspectToSend
                    )
                } else {
                    VeniceApi.editImage(
                        apiKey = keySnapshot,
                        prompt = promptSnapshot,
                        imagesBase64 = referenceSnapshot,
                        aspectRatio = aspectToSend
                    )
                }
                galleryStore.completePending(pending, bytes)
                    ?.let { replaceGalleryItem(it) }
            } catch (e: VeniceApi.VeniceException) {
                replaceGalleryItem(
                    galleryStore.failPending(pending, e.message ?: "Generate gagal.")
                )
            } catch (e: Exception) {
                replaceGalleryItem(
                    galleryStore.failPending(pending, "Ada yang gagal: ${e.message}")
                )
            }
        }
    }

    private fun replaceGalleryItem(updated: GalleryItem) {
        galleryItems = galleryItems.map { if (it.id == updated.id) updated else it }
    }

    fun deleteGalleryItem(item: GalleryItem) {
        viewModelScope.launch {
            galleryStore.delete(item)
            galleryItems = galleryItems.filter { it.id != item.id }
        }
    }
}
