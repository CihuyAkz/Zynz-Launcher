# Mesin Rust di Zynz Launcher ("Try Rust Edition!")

Tombol **Try Rust Edition!** di Home membuka pilihan API mesin Rust:

| API | Status | Isi |
|---|---|---|
| **Horizon** | Coming Soon | Mesin Horizon asli. Belum tersedia, kartunya tidak bisa dipilih. |
| **Sunrise** | Tersedia | Game Minecraft: Java Edition 26.3 yang ditulis ulang dalam Rust ([sunrise-org/sunrise](https://github.com/sunrise-org/sunrise)). Dijalankan oleh port Android-nya, **Starling v0.9.3** ([starling-client/starling](https://github.com/starling-client/starling)), yang menyatu dengan Horizon Android. Tidak resmi dan tidak berafiliasi dengan Mojang, Microsoft, maupun proyek Sunrise. |

Status: **belum diuji di perangkat** (dibangun dan dipasang oleh CI; lihat bawah). Yang sudah diperiksa: ketiga patch bisa diterapkan ke
Starling v0.9.3, kelas Java mesin (dengan patch 0001 dan `R.java` pengarah) bisa dikompilasi dengan `javac` terhadap `android.jar`,
dan isolasi libc++ berjalan pada pustaka ELF arm64 asli. Yang belum: kompilasi Rust/APK mesin, kompilasi Kotlin Zynz, dan peluncuran di HP.

## Cara kerjanya

- Mesin dibangun dari sumber di GitHub Actions oleh `scripts/build-horizon-engine.sh`, memakai `packaging/android/build_apk.py`
  milik Starling (jalur yang sama dengan APK resminya), lalu `scripts/package-horizon-engine.py` mengemas pustaka `.so`, kelas Java,
  resource nilai, dan aset APK-nya menjadi `rust-engine-arm64-v8a.zip` yang diterbitkan sebagai Release (`rust-engine-<commit>-p<patch>-<profil>-r<revisi>`).
- Gradle (`fetchHorizonEngine`) menjalankan `scripts/fetch-horizon-engine.sh` sebelum build: mengunduh paket, mencocokkan SHA-256 dan commit,
  lalu memasang pustaka ke `ZalithLauncher/src/main/jniLibs/arm64-v8a` dan kelas Java/resource/aset ke `ZalithLauncher/src/starling`
  (semuanya di `.gitignore`). Tanpa Release-nya APK tetap dibangun, hanya tanpa mesin Rust (dialognya menjelaskan alasannya).
- Kelas Java Starling dikompilasi ulang di modul Zynz, karena resource id-nya harus cocok dengan `R` milik Zynz. `R.java` pengarah dibuat
  otomatis oleh pengemas. Nama paket kelas (`io.github.juanluci.starling`) tidak boleh diubah: fungsi JNI di pustaka terikat padanya.
- Zynz membangun pustaka native-nya dengan `APP_STL=c++_shared` dan APK-nya sudah membawa `libc++_shared.so` (NDK lama). Agar tidak ada dua
  berkas bernama sama (build gagal) dan pustaka mesin tidak memakai libc++ yang lebih tua dari NDK-nya, pengemas memberi mesin salinan libc++
  sendiri bernama `libzynz_cxx_shared.so` (SONAME dan NEEDED diubah dengan `patchelf`) dan membuang `libc++_shared.so` dari paket.
- Mesin berjalan di proses sendiri (`:rust`) lewat `io.github.juanluci.starling.GameActivity`, dibuka oleh `HorizonEngine.launch`.
- Akun offline yang dipilih di launcher ditulis ke `files/starling/accounts/accounts.json` milik mesin. Akun Microsoft masuk lewat layar mesin sendiri.
- Berkas resmi Minecraft (sekitar 500 MiB) diunduh dan disiapkan oleh layar mesin pada peluncuran pertama.
- Folder game (dunia, resource pack, berkas Minecraft): `/storage/emulated/0/.Zynz/horizon` bila izin "akses semua file" diberikan,
  selain itu folder privat aplikasi.

## Perubahan Zynz pada sumber (`third_party/horizon-patches/zynz1`)

| Patch | Isi |
|---|---|
| 0001 | `GameActivity` memakai subfolder `starling` untuk `getFilesDir()`/`getCacheDir()`; folder game bersama menjadi `.Zynz/horizon` |
| 0002 | pemberitahuan pembaruan Starling mati (mesin ikut pembaruan Zynz) |
| 0003 | layanan Compile mod native dari server pihak ketiga mati |
| 0004 | client ID aplikasi Azure bukan milik Starling lagi: dibaca dari `ZYNZ_MSA_CLIENT_ID` saat build; kosong = login Microsoft "belum dikonfigurasi", akun offline tetap jalan |

`ZYNZ_EMBEDDED=1` diset saat build mesin; patch 0002 dan 0003 membacanya lewat `option_env!`, dan patch 0004 membaca `ZYNZ_MSA_CLIENT_ID`.

## Membangun mesin

1. Tab **Actions** > **Bangun mesin Rust (Horizon)** > **Run workflow** (profil `fast`, sekitar 2-4 jam).
2. Setelah Release `rust-engine-...` muncul, bangun APK seperti biasa; Gradle memasangnya otomatis.

Konfigurasi ada di `horizon-engine.properties`. Mengganti `commit` atau isi patch berarti mesin harus dibangun ulang (tanda Release berubah).
Mengganti commit juga berarti membuat ulang patch yang tidak lagi cocok (`git apply --check` terhadap sumber baru).

```bash
scripts/build-horizon-engine.sh --print-tag      # tanda Release untuk konfigurasi sekarang
scripts/fetch-horizon-engine.sh                  # pasang mesin dari Release
scripts/fetch-horizon-engine.sh --bundle ZIP     # pasang dari paket di komputer
scripts/fetch-horizon-engine.sh --remove         # lepas lagi
```

## Cara kerja Sunrise (ringkas)

- **Bukan Minecraft Java yang dijalankan JVM.** Sunrise menulis ulang game-nya dalam Rust: aturan, dunia (format vanilla), mob, redstone, dan
  render (Vulkan/wgpu) semuanya kode Rust yang dikompilasi menjadi `libsunrise_android.so`. Tidak ada `client.jar` yang dijalankan saat bermain.
- **Tanpa kode atau aset Mojang di dalamnya.** Pada peluncuran pertama mesin mengunduh berkas resmi Minecraft 26.3 dari Mojang lalu
  "menyiapkannya" di HP (mengubah aset dan data ke bentuk yang dibaca Sunrise). Untuk langkah penyiapan itu mesin mengambil runtime Java
  sementara, yang dihapus setelahnya. Karena itu pemain tetap harus punya salinan Minecraft: Java Edition yang sah.
- **Mod dan konten:** mod dari registri Sunrise (mod konten, dan mod native dengan pustaka yang dibangun untuk build persis itu). Bukan Fabric atau Forge.
- **Aplikasi Android:** `GameActivity` (NativeActivity) memuat `libsunrise_android.so` dan memanggil `starling_on_create`; kelas Java di sekitarnya
  mengurus jendela, keyboard, folder game, dan diagnostik. Kontrol sentuh, katalog, profil, dan login Microsoft ada di dalam mesin.

## Lisensi dan syarat yang harus dipenuhi (BACA SEBELUM MERILIS)

Starling bukan MIT. Lisensinya **PolyForm Shield 1.0.0 + Sunrise Additional Terms 1.0** (`LICENSE` di sumbernya; ikut di APK).
Hanya kode yang sudah ada pada commit `de8b4e2` yang masih MIT (kode Horizon lama). Menyertakan mesin ini di Zynz adalah "free fork" menurut
bagian 3 Additional Terms, dengan syarat yang berlaku untuk seluruh produk yang menyertakannya, termasuk launcher Zynz:

1. **Terbuka:** seluruh sumber tiap build (perubahan Anda juga) tersedia gratis tanpa daftar, dengan lisensi yang sama. Repo ini publik; patch dan skrip build ada di sini.
2. **Gratis:** tidak ada iklan, sponsor, toko, kosmetik berbayar, tingkatan, atau akses awal di Zynz maupun halaman unduhnya. Donasi hanya boleh berupa tautan atau tombol biasa yang tidak pernah mengganggu.
3. **Identitas sendiri:** harus menyatakan "berbasis Sunrise" dengan tautan ke https://github.com/sunrise-org/sunrise; karena nama pilihan di aplikasi memuat "Sunrise", harus ada kata
   "unofficial" (atau terjemahannya) di sampingnya. Dialog Rust Edition sudah menampilkan keduanya. Jangan memakai logo Sunrise sebagai ikon aplikasi.
4. **Layanan milik proyek:** jangan memakai login, pembaruan, telemetri, atau layanan penandatanganan milik Sunrise/Starling. Patch 0002 mematikan pembaruan, dan
   patch 0004 mencabut client ID Microsoft milik Starling.
5. **Login Microsoft:** daftarkan aplikasi Azure milik Zynz sendiri dan ajukan persetujuan Mojang/Microsoft (App ID review), lalu isi variabel repo
   `ZYNZ_MSA_CLIENT_ID` dan bangun ulang mesin. Sampai itu selesai, hanya akun offline yang berjalan di mesin Rust.

**Peringatan:** Zynz sendiri GPL-3.0, sedangkan Shield memuat larangan bersaing (noncompete) yang tidak ada di GPL. Menggabungkan keduanya dalam satu APK (kelas Java mesin dikompilasi
ke dalam modul Zynz) bisa bertentangan dengan syarat GPL "tanpa pembatasan tambahan", dan bagian 4 Additional Terms melarang melepas mesinnya di bawah lisensi lain. Ini bukan saran
hukum: minta pendapat ahli, atau tanyakan langsung ke proyek Sunrise, sebelum merilis APK yang menyertakan mesin ini.

## Kredit

Sunrise ([sunrise-org](https://github.com/sunrise-org/sunrise)), Starling (JuanLuci dan Vasysik, [starling-client](https://github.com/starling-client/starling)),
Horizon (MIT; Ludovic Marie dan kontributor), dan AmberLauncher (ItsVynzzzz) sebagai referensi pola integrasi. Lisensi sumber ikut di APK
(`assets/licenses/rust-engine/`).
