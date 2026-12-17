# Venice — Aplikasi Android (Kotlin)

Aplikasi Android pribadi untuk generate & edit gambar pakai Venice API,
dengan UI mengikuti BananaGen. Langsung nyambung ke server Venice.

- Bahasa: Kotlin + Jetpack Compose (Material 3)
- Tema: dark, emas BananaGen (`#FFD54F`)
- Min. Android: 8.0 (API 26) • Target: Android 14 (API 34)
- Versi 2.0: rombak UI total gaya BananaGen

## Fitur

1. **Lingkaran V (pojok kanan atas)** — membuka bottom sheet API key
   (meniru sheet akun BananaGen): kotak API key beravatar V dengan
   tombol mata, tombol **Simpan** dan **Hapus Key** berjejer.
   Titik hijau = key tersimpan, titik merah = belum diisi.
   Key disimpan lokal di HP pakai DataStore, tidak di-hardcode.
2. **Beranda** — satu kotak prompt terpadu, tanpa tab Text2Image/Img2Img:
   - Tombol **+ (0/2)** di dalam kotak prompt untuk gambar referensi,
     **maksimal 2 gambar** (thumbnail bernomor 1–2, bisa dihapus satu-satu).
     Ada referensi = mode edit; tanpa referensi = generate dari teks.
   - **Aspek Rasio** berupa chip (1:1, 9:16, 16:9, Auto, Lainnya).
     Lainnya membuka bottom sheet grid berisi semua rasio yang didukung
     model aktif. Auto saat edit = mengikuti gambar referensi pertama.
   - **Model** di bawah aspek rasio: `seedream-v5-5` atau `krea-2-turbo`
     untuk teks; begitu ada referensi, model terkunci ke
     `seedream-v5-5-edit`.
   - **Resolusi dikunci mati ke 1K** biar irit credits — tidak ada
     elemen pilihan resolusi.
   - Tombol **Generate / Edit Gambar** menempel di bawah. Tekan lalu
     lupakan: prompt & referensi langsung bersih, aplikasi pindah ke
     Galeri, proses jalan di latar, hasil/gagal muncul sebagai kartu
     di Galeri. Bisa generate lagi tanpa menunggu yang sebelumnya.
3. **Galeri** (header "Gambar") — masonry mengikuti rasio asli hasil,
   badge rasio asli di kartu, menu titik tiga untuk hapus, viewer
   fullscreen (pinch-to-zoom) dengan Download / Edit / Remix / Hapus.
   Galeri kosong hanya menampilkan logo V besar.
   Edit dari galeri memasukkan gambar itu sebagai referensi di Beranda.

Download menyimpan gambar ke folder `Download/Venice` di HP.

## Cara kerja ke Venice

Semua jalur mengirim `resolution: "1K"` dan `safe_mode: false`.
`aspect_ratio` hanya dikirim kalau pilihan bukan Auto.

**Generate dari teks** — `POST https://api.venice.ai/api/v1/image/generate`

```json
{
  "model": "seedream-v5-5",
  "prompt": "...",
  "resolution": "1K",
  "aspect_ratio": "9:16",
  "format": "png",
  "safe_mode": false
}
```

Model teks bisa diganti `krea-2-turbo` (11 rasio; seedream 8 rasio —
chip rasio menyesuaikan model aktif supaya tidak menawarkan rasio
yang ditolak modelnya). Response JSON: ambil `images[0]`,
fallback `data[0].b64_json`, decode base64 jadi PNG.

**Edit 1 gambar** — `POST /image/edit`, model `seedream-v5-5-edit`,
field `image` berisi base64 gambar referensi (dikompresi maks 1024px,
JPEG 85). Response berupa gambar mentah (binary).

**Edit 2 gambar** — `POST /image/multi-edit`, model yang sama tapi
field-nya `modelId` (kekhasan endpoint ini), field `images` berisi
array 2 base64; gambar pertama adalah gambar dasar, gambar kedua
referensi tambahan. Response juga gambar mentah.

Error 402 = saldo credits habis, 401/403 = API key ditolak,
422 = Venice menolak gambar/prompt.

## Build pakai GitHub Actions

Push ke branch `main` menjalankan workflow `.github/workflows/build-apk.yml`
(Gradle 8.7, Java 17, `gradle assembleDebug`). Artifact **`app-debug`**
di halaman run berisi `app-debug.apk` untuk di-install di HP.
API key tidak ada di kode; key diisi sendiri di aplikasi lewat
lingkaran V setelah APK ter-install.

## Struktur proyek (singkat)

```
app/src/main/java/com/golda/veniceseedream/
├── MainActivity.kt          # Header "Venice" + lingkaran V, navbar bawah
├── data/
│   ├── VeniceApi.kt         # generate / edit / multi-edit, resolusi 1K terkunci
│   ├── ImageCompressor.kt   # Kompresi referensi maks 1024px + base64
│   ├── SettingsStore.kt     # Simpan API key (DataStore Preferences)
│   ├── GalleryStore.kt      # Galeri lokal: PNG + index.json, pending/done/failed
│   └── Downloader.kt        # Simpan ke Download/Venice (MediaStore)
└── ui/
    ├── MainViewModel.kt     # State, referensi maks 2, generate-lalu-lupakan
    ├── HomeScreen.kt        # Kotak prompt terpadu, chip rasio, model, Generate
    ├── GalleryScreen.kt     # Masonry, badge rasio, viewer fullscreen
    ├── ApiKeySheet.kt       # Bottom sheet API key gaya sheet akun BananaGen
    ├── Options.kt           # Model & daftar rasio per model
    ├── Components.kt        # Logo V + penampil gambar lokal (zoom)
    └── theme/Theme.kt       # Tema dark emas BananaGen
```
