package com.golda.veniceseedream.ui

/**
 * Model & aspek rasio Venice.
 *
 * Resolusi sengaja tidak ada di sini: dikunci mati ke 1K di VeniceApi
 * biar irit credits, jadi tidak ada elemen pilihan resolusi di UI.
 */
object Options {
    /** Auto = aspect_ratio tidak dikirim; txt2img ikut default model,
     *  edit gambar mengikuti rasio gambar referensi pertama. */
    const val AUTO = "Auto"

    const val MODEL_SEEDREAM = "seedream-v5-5"
    const val MODEL_KREA = "krea-2-turbo"
    const val MODEL_EDIT = "seedream-v5-5-edit"

    /** Model untuk generate dari teks (tanpa gambar referensi). */
    val TEXT_MODELS = listOf(MODEL_SEEDREAM, MODEL_KREA)

    // Rasio yang didukung seedream-v5-5 / seedream-v5-5-edit (8 rasio).
    private val SEEDREAM_RATIOS = listOf(
        "1:1", "9:16", "16:9", "3:4", "4:3", "2:3", "3:2", "21:9"
    )

    // krea-2-turbo mendukung 11 rasio (seedream + 4:5, 5:4, 9:21).
    private val KREA_RATIOS = listOf(
        "1:1", "9:16", "16:9", "3:4", "4:3", "2:3", "3:2",
        "4:5", "5:4", "21:9", "9:21"
    )

    /**
     * Daftar rasio (termasuk Auto) yang valid untuk keadaan sekarang:
     * ada referensi = model edit seedream; tanpa referensi = model teks terpilih.
     * Jadi chip tidak pernah menawarkan rasio yang ditolak modelnya.
     */
    fun aspectsFor(textModel: String, hasReferences: Boolean): List<String> {
        val ratios = when {
            hasReferences -> SEEDREAM_RATIOS
            textModel == MODEL_KREA -> KREA_RATIOS
            else -> SEEDREAM_RATIOS
        }
        return listOf(AUTO) + ratios
    }

    /** Semua rasio yang dikenal, buat men-snap ukuran piksel hasil ke label. */
    val KNOWN_RATIOS: List<Pair<String, Double>> = listOf(
        "1:1" to 1.0, "9:16" to 9.0 / 16, "16:9" to 16.0 / 9,
        "3:4" to 3.0 / 4, "4:3" to 4.0 / 3, "2:3" to 2.0 / 3,
        "3:2" to 3.0 / 2, "4:5" to 4.0 / 5, "5:4" to 5.0 / 4,
        "21:9" to 21.0 / 9, "9:21" to 9.0 / 21
    )
}
