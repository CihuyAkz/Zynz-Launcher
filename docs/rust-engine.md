# Rust Edition (mesin Rust) di Zynz Launcher

**Rust Edition** adalah Minecraft: Java Edition 26.3 yang ditulis ulang dalam Rust ([sunrise-org/sunrise](https://github.com/sunrise-org/sunrise)),
dijalankan lewat port Android-nya. Tidak resmi dan tidak berafiliasi dengan Mojang, Microsoft, maupun proyek Sunrise. Di launcher
ia dibuat dan dimainkan seperti instalasi Java biasa (lihat "Instance Rust Edition" di bawah); dialog pilihan API mesin yang lama sudah dihapus.

Status: **belum diuji di perangkat** (dibangun dan dipasang oleh CI; lihat bawah). Yang sudah diperiksa: ketiga patch bisa diterapkan ke
Starling v0.9.3, kelas Java mesin (dengan patch 0001 dan `R.java` pengarah) bisa dikompilasi dengan `javac` terhadap `android.jar`,
dan isolasi libc++ berjalan pada pustaka ELF arm64 asli. Yang belum: kompilasi Rust/APK mesin, kompilasi Kotlin Zynz, dan peluncuran di HP.

## Cara kerjanya

- Mesin dibangun dari sumber di GitHub Actions oleh `scripts/build-horizon-engine.sh`, memakai `packaging/android/build_apk.py`
  milik Starling (jalur yang sama dengan APK resminya), lalu `scripts/package-horizon-engine.py` mengemas pustaka `.so`, kelas Java,
  resource nilai, dan aset APK-nya menjadi `rust-engine-arm64-v8a.zip` yang diterbitkan sebagai Release (`rust-engine-<commit>-p<patch>-<profil>-r<revisi>`, atau `-l<hash>-` di mode sumber lokal).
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

## Instance Rust Edition (seperti instalasi Java biasa)

Dibuat dan dijalankan seperti instalasi Java: **Home > Rust Edition** (atau CREATE INSTALLATION), pilih **MESIN: Rust Edition**, beri nama,
lalu **CREATE**. Instance muncul di daftar versi (bisa dipilih, diganti nama, disalin, dihapus), dan tombol **PLAY** membuka mesin Rust
untuk instance yang dipilih (instance Java tetap dijalankan lewat JVM). Pola UI-nya mengikuti pemilih "Java | Edition" pada Cubiq Launcher.

- Kode: `game/horizon/RustEdition.kt` (membuat instance, penanda, folder game), `LauncherElements.kt` (PLAY memilih mesin).
- Di disk: `versions/<nama>/<nama>.json` (JSON minimal agar dianggap versi valid), `versions/<nama>/<ZL>/version.config`,
  `versions/<nama>/<ZL>/engine` (isi `rust-edition`), dan `versions/<nama>/edition-game/` (folder game instance).
- Folder game per instance: `HorizonEngine.launch` mengirim `zynz_game_dir` lewat Intent; `StarlingActivity.sharedFolder` (patch di
  `engine/starling`) memakainya. Dunia, resource pack, `options.txt`, dan screenshot terpisah per instance. Akun mesin tetap satu (di `files/starling`).
- Nama internal yang tidak tampil ke pemain tetap memakai nama asal mesin (paket `io.github.juanluci.starling`, folder `engine/starling`,
  `files/starling`): fungsi JNI di pustaka terikat pada nama paket dan kelasnya, jadi tidak boleh diubah.
- Layar buat instalasi menampilkan keterangan lisensi: berbasis Sunrise (tautan) dan tidak resmi (syarat tambahan Sunrise, butir 3e).
- Mesin hanya punya satu versi Minecraft (26.3), jadi tidak ada pilihan versi atau mod loader untuk instance Rust Edition.
- Mengubah `engine/starling` mengganti tanda Release: jalankan ulang workflow "Bangun mesin Rust (Horizon)", lalu bangun APK lagi.
- Bila mesin sedang berjalan di latar, PLAY pada instance lain hanya membawa mesin yang sama ke depan (tutup mesin dulu untuk berganti instance).

## Pemasangan file game oleh Zynz (bukan layar penyiapan Starling)

Membuat instance Rust Edition tidak lagi berhenti pada entri kosong. Seperti instalasi Java, Zynz menjalankan pemasangannya sendiri dengan
dialognya sendiri (**INSTALLING RUST EDITION**): unduh file resmi Minecraft 26.3 (server jar, library, aset; tiap berkas dicek hash-nya),
unduh runtime Java 25 sementara dan ekstrak, jalankan `sunrise-prepare`, salin suara dan tekstur kontrol, lalu hapus file unduhan dan runtime-nya.
Layar penyiapan di dalam game tidak dipakai lagi pada jalur normal.

- Kode Zynz: `game/horizon/RustInstaller.kt` (logika, membaca status), `ui/screens/content/zynz/RustInstallDialog.kt` (dialog),
  `DownloadGameScreen.kt` (dipanggil setelah CREATE), `LauncherElements.kt` (PLAY memasang dulu bila file game belum siap: `LaunchGameOperation.InstallRust`).
- Kode mesin: `engine/starling/crates/sunrise-client/src/zynz_install.rs` (langkah unduh dan siapkan, dipanggil dari `android::main` bila
  `ZYNZ_INSTALL` diset, sebelum jendela game dibuat) dan `ZynzInstallActivity.java` (activity transparan di proses `:rust`; mengisi `ZYNZ_INSTALL`).
  Manifest mendaftarkan activity itu; kelas Java-nya ikut terpasang lewat pengemas mesin seperti kelas Starling lainnya.
- Antarmuka: mesin menulis `files/starling/install-status.json` (`phase`: check, download, java, unpack, prepare, cleanup, done, failed, cancelled;
  `done`/`total` dalam bita; `message`; `updated` dalam ms) tiap 0,5 detik. Zynz membuat `files/starling/install-cancel` untuk meminta berhenti.
- Hasilnya (`files/starling/resources`) dipakai bersama semua instance Rust Edition, jadi hanya instance pertama yang menunggu. Dianggap siap bila
  `resources/sunrise-resources.json` dan `resources/assets/minecraft/sounds.json` ada (`RustInstaller.isPrepared` = `zynz_install::prepared`).
- Pemasang berjalan di proses `:rust`, sama dengan game, jadi tidak bisa jalan bersamaan dengan game; Zynz menolaknya lebih dulu. Setelah selesai Zynz
  menunggu proses itu berakhir (sampai 10 detik) sebelum membuka game, karena mesin menolak start kedua di proses yang sama.
- Build online (`STARLING_ONLINE=1`) menolak mengunduh tanpa akun Microsoft; build Zynz (offline) tidak.
- Mengubah `engine/starling` mengganti tanda Release: jalankan ulang workflow "Bangun mesin Rust (Horizon)" lebih dulu.
- Belum dikompilasi atau diuji di perangkat (tidak ada Rust/NDK/Android SDK di tempat pembuatan).

## Sumber lokal: `engine/starling`

Sumber mesin sekarang ada di repo ini, di `engine/starling`, supaya mudah diubah langsung (`source_dir=engine/starling` di
`horizon-engine.properties`). Build memakai folder itu apa adanya: tidak ada yang diambil dari GitHub dan tidak ada patch yang diterapkan lagi
(kelimanya sudah tertanam). Tanda Release menjadi `rust-engine-<commit dasar>-l<hash isi folder>-<profil>-r<revisi>`, jadi mengubah satu
berkas di `engine/starling` otomatis berarti mesin dibangun ulang (workflow "Bangun mesin Rust (Horizon)").

- Yang disalin hanya yang dibutuhkan build mesin Android. Tidak disalin: `.git`, `.github`, `nix/`, `benchmarks/`, `roadmap/`, paket Windows/macOS/server.
- Jendela launcher Starling (`launcher.rs`, `launcher_pages.rs`, `launcher_gesture.rs`, `chooser.rs` di `ha_launcher`) dibuang; yang tersisa adalah sisi
  game. Folder `launcher/src` di akar `engine/starling` TIDAK dibuang: itu pelayar mod bersama yang dipakai crate `starling-catalog`.
- `engine/starling/ZYNZ-CHANGES.md` mencatat semua beda dari upstream. `engine/starling/ZYNZ-LICENSES/` mengumpulkan semua lisensi (indeks di `README.md`-nya).
- Mengosongkan `source_dir` mengembalikan mode lama (ambil commit upstream + `third_party/horizon-patches/<patch_set>`). Folder patch dipertahankan
  untuk itu; mode lokal tidak membacanya, jadi mengubah patch di sana tidak berpengaruh pada mesin lokal.
- Berhati-hati saat memperbarui dari upstream: pohon ini sudah menyimpang. Ambil perubahannya dengan `git diff` per berkas, jangan menimpa folder.
- Belum dikompilasi: pembuangan UI launcher dan pohon ini baru terbukti oleh build pertama di Actions.

## Perubahan Zynz pada sumber (`third_party/horizon-patches/zynz1`, mode lama)

Bagian ini berlaku bila `source_dir` kosong. Di mode lokal isinya sudah tertanam di `engine/starling`.

| Patch | Isi |
|---|---|
| 0001 | `GameActivity` memakai subfolder `starling` untuk `getFilesDir()`/`getCacheDir()`; folder game bersama menjadi `.Zynz/horizon` |
| 0002 | pemberitahuan pembaruan Starling mati (mesin ikut pembaruan Zynz) |
| 0003 | layanan Compile mod native dari server pihak ketiga mati |
| 0004 | client ID aplikasi Azure bukan milik Starling lagi: dibaca dari `ZYNZ_MSA_CLIENT_ID` saat build; kosong = login Microsoft "belum dikonfigurasi", akun offline tetap jalan |
| 0005 | launcher bawaan Starling dilewati (lihat "Launcher Starling dilewati" di bawah) |

`ZYNZ_EMBEDDED=1` diset saat build mesin; patch 0002, 0003, dan 0005 membacanya lewat `option_env!`, dan patch 0004 membaca `ZYNZ_MSA_CLIENT_ID`.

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

## Launcher Starling dilewati

Di build Zynz (`ZYNZ_EMBEDDED=1`) launcher bawaan Starling (`ha_launcher`: Play, katalog, profil, dll.) tidak pernah dibuka; menu Zynz yang menggantikannya. Perubahannya ada di patch 0005.

- `ha_launcher::start` selalu memilih Game (bukan Launcher), pada instance yang disebut `android-launcher.json`.
- `ha_launcher::back_to_launcher` tidak melakukan apa-apa: tombol "Launcher" di layar judul dan menu jeda cukup mengakhiri game, lalu activity selesai dan kembali ke Zynz.
- Pertanyaan "Game atau Launcher" setelah penyiapan pertama (`setup/onboarding.rs`) dilewati.
- Penyiapan file game pertama (unduh ~500 MiB, `no_resources.rs` dan `preparer.rs`) tetap berjalan di dalam game: itu yang menyiapkan Minecraft, jadi tidak dibuang.
- Kelas Java `LauncherActivity`, `DiagnosticsActivity`, dan `WorkService` sengaja dibiarkan: bukan UI launcher, tetapi jalur mulai-ulang dan pemulihan game (`StarlingActivity.restart` memakainya).
- Kode `ha_launcher` yang tak terjangkau tidak dihapus: modul gameplay lain (skin, katalog, wardrobe) masih memakainya.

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

## Kontrol dan navigasi Zynz di dalam game Rust

Di build Zynz (`ZYNZ_EMBEDDED`) tombol kontrol sentuh Starling, Starling Control Hub, editor layout kontrol, dan tombol "Launcher" Starling tidak dipakai lagi.

- Kontrol: `game/horizon/RustControlHost.kt` memasang `ControlBoxLayout` Zynz (modul `LayerController`) dengan berkas layout kontrol yang dipilih pemain di Zynz, lengkap dengan gaya, joystick, lapisan, dan transparansi dari pengaturan Zynz. Event tombol GLFW diterjemahkan ke `ZynzPad` (WASD = stik kiri, Spasi = A, Shift = B, E = Y, Esc = Start, klik kiri/kanan = trigger, 1-9 = LB/RB sebanyak selisih slot). Geseran di luar tombol memutar kamera lewat stik kanan. Bila pemain belum punya layout kontrol yang valid, `ZynzGameOverlay.java` memakai kontrol gambar sendiri sebagai cadangan.
- Navigasi: tombol menu pada layout (event `launcher.event.switch_menu`) membuka daftar navigasi Zynz (Utama, Unduh, Pengaturan) yang membuka layar launcher lewat `EXTRA_OPEN_SCREEN` (`MainActivity.kt`). Layout tanpa tombol menu mendapat tombol hamburger kecil.
- Belum diuji di perangkat. Terjemahan ke controller adalah pendekatan: tombol keyboard yang tidak punya padanan di controller game (mis. F5, T) tidak berefek.
