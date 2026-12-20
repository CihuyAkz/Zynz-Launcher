# Zynz Launcher: audit konversi UI ke Zalith Launcher 2

Dokumen serah-terima. Dibuat 13 Des 2026. Basis: ZalithLauncher2 `main` (commit 12 Des 2026).
Sumber desain: `Zynz-Launcher-Animated-UI-Complete.html` (4351 baris, 2 MB, sebagian besar base64).

## 1. Status jujur
- BELUM pernah di-compile atau dites di perangkat (tidak ada Android SDK/Gradle di lingkungan kerja). Build dulu, perbaiki error kecil bila ada.
- Konversi 1:1 baru selesai untuk: tema (warna, font, bentuk), layar Home, top-nav, Installations (header, kartu, state kosong), Account, Katalog (sidebar, toolbar, grid kartu), Settings (sidebar, judul kategori, kartu grup), ikon app, nama app.
- Layar lain masih layout Zalith asli, hanya ikut warna/font/bentuk Zynz lewat tema.

## 2. Sudah dikerjakan
| Item | File |
|---|---|
| Palet Zynz, font, bentuk, ColorScheme dark/light | `ui/theme/ZynzTheme.kt` |
| Tipe tema baru `ZYNZ` (default instalasi baru) | `ColorTheme.kt`, `Theme.kt`, `NativeThemeUtils.kt`, `setting/LauncherSettings.kt`, `LauncherSettingsScreen.kt` |
| Home Zynz (logo, sambutan, akun, panel server, versi, PLAY) | `ui/screens/content/zynz/ZynzHomeScreen.kt`, hook di `LauncherScreen.kt` |
| Aset: font Monocraft + Minecraft Fifty, logo, gear, ikon versi, wallpaper (webp + mp4 loop dari GIF) | `res/font`, `res/drawable-nodpi`, `res/raw` |
| String EN + ID | `res/values/strings.xml`, `res/values-in/strings.xml` |
| Top-nav gaya Zynz (label huruf besar, pil lime) + judul TopBar memakai nama app, bukan ID internal | `ui/screens/main/MainScreen.kt` (`TopBarRailItem`) |
| Header Installations (GAME LIBRARY, NEW INSTALLATION) di atas daftar versi | `ui/screens/content/zynz/ZynzInstallHeader.kt`, hook di `VersionsManageScreen.kt` |
| Kartu instalasi Zynz (`ZynzVersionCard`: latar gelap, garis lime + badge ACTIVE untuk yang terpilih, chip versi/loader, pin, pengaturan, menu rename/copy/export/kartu home/hapus), state kosong, dan catatan kaki. Header + state kosong kini tetap tampil saat belum ada instance | `ui/screens/content/zynz/ZynzVersionCard.kt`, hook di `VersionsManageScreen.kt` |
| Menu BARU: Folder game instance custom (`VersionConfig.customPath` sudah dipakai `Version.getGameDir()` tapi sebelumnya tanpa UI). Tampil hanya saat isolasi versi mati, validasi path absolut + bukan root penyimpanan | `StatefulVersionConfig.kt` (`isValidCustomGameDir`), `VersionConfigScreen.kt` |
| Layar Account Zynz (ACTIVE ACCOUNT dengan pratinjau model 3D, ADD ACCOUNT: Microsoft / server autentikasi seperti Ely.by / Offline, MY ACCOUNTS dengan refresh, wardrobe, salin UUID, hapus, SKIN). Memakai `AccountManageViewModel` dan semua dialog asli; hanya layout yang diganti saat tema ZYNZ | `ui/screens/content/zynz/ZynzAccountScreen.kt`, hook di `AccountManageScreen.kt` |
| Skins & Capes Studio bergaya Minecraft Ore UI (dialog layar penuh: tab Skins/Capes, pratinjau 3D dengan tombol putar < >, ganti model lengan, impor PNG, grid jubah Microsoft, Reset/Undo, Cancel/Apply). Pengganti `ChangeSkinDialog` saat tema ZYNZ; alur dan callback sama persis. Komponen Ore UI reusable (`OrePanel`, `OreButton`, `OreTabs`) | `ui/screens/content/zynz/ZynzSkinStudio.kt`, `ZynzOreUi.kt`, hook di `elements/AccountElements.kt` |
| Katalog Zynz (layar `content` HTML): sidebar BROWSE CATALOG (Game, Mods, Modpacks, Resource Packs, Shaders, Worlds, Favorites, Search by ID, dengan penghitung favorit), header (eyebrow, judul, chip sumber Modrinth/CurseForge yang bisa diganti), toolbar (pencarian + SEARCH, versi dengan daftar saran, sort, loader, kategori), kepala hasil (jumlah, RESET FILTERS), grid kartu adaptif (ikon, judul, deskripsi 2 baris, unduhan/bintang/penulis, chip loader/kategori, badge INSTALLED, QUICK INSTALL, hati favorit, animasi masuk 230 ms), state memuat/kosong/gagal (RETRY), paginasi, catatan kaki. Dipasang saat tema ZYNZ; semua state, pencarian, halaman, favorit, dan unduhan tetap milik Zalith | `ui/screens/content/zynz/ZynzCatalog.kt`, hook di `DownloadScreen.kt` (`TabMenu`) dan `download/addon/search/SearchAddonScreen.kt` |
| Settings Zynz: sidebar kategori (Renderer, Game, Control, Gamepad, Launcher, Java Manager, Control Manager, About) dengan tab aktif bergaris lime, judul kategori (eyebrow, nama, deskripsi, kode /RENDERER dst.), dan semua baris pengaturan (switch, slider, list, input teks, enum) digayakan sekaligus lewat satu titik: `SettingsCardColumn` jadi kartu grup bersudut 5dp dengan garis pemisah 1dp, `rememberSettingsCardShape` memberi sudut dalam 0dp. Logika dan registry pengaturan tidak disentuh | `zynz/ZynzSettings.kt`, hook di `SettingsScreen.kt`, `settings/layouts/_SettingsCard.kt` |
| Nama app "Zynz Launcher" (short: Zynz) | `ZalithLauncher/gradle.properties` |
| Ikon app dari bintang piksel (adaptive + legacy + monochrome) | `res/mipmap-*`, `res/drawable-nodpi/ic_launcher_*.png`, `res/values/ic_launcher_background.xml` |

Catatan: `launcher_name=ZalithLauncher` SENGAJA tidak diubah. Itu dipakai sebagai ID penyimpanan MMKV dan nama file output, mengubahnya mereset pengaturan pengguna.
`applicationId` juga tidak diubah (`com.movtery.zalithlauncher.v2`). Ubah hanya jika memang mau app terpisah.

## 3. Sisa pekerjaan 1:1 (urut prioritas)
| Layar HTML (`data-screen`) | Padanan Zalith 2 | Yang perlu dikerjakan |
|---|---|---|
| top-nav PLAY / CONTENT + tombol gear | `ui/screens/main/MainScreen.kt` | SELESAI (lihat bagian 2). Tinggal dites visual di perangkat. |
| installations (sisa) | `download/game/*` (`SelectGameVersionScreen.kt` dst.) | Header, kartu, state kosong, catatan kaki: SELESAI. Modal "CREATE NEW INSTALLATION" SELESAI (bagian 12, v10). Catatan lama: (nama, picker versi Releases/Snapshots, grid loader Vanilla/Fabric/Forge/NeoForge/Quilt/OptiFine). Di Zalith 2 alurnya layar bertahap (pilih versi lalu loader lalu nama), bukan satu modal. Konversi 1:1 berarti menggabungkannya jadi satu dialog yang memanggil ViewModel yang sama. Itu perubahan alur, bukan sekadar gaya, jadi putuskan dulu mau 1:1 atau cukup restyle layar yang ada. |
| content (katalog) | `ui/screens/content/download/*` | SELESAI untuk sidebar, toolbar, grid (lihat bagian 2 dan 9). Sisa: modal detail (sengaja tidak dikonversi), layar Favorites dan Search by ID masih layout Zalith bertema. |
| profiles (Account) | `ui/screens/content/AccountManageScreen.kt` | SELESAI (lihat bagian 2). Catatan: Ely.by di Zalith adalah server autentikasi yang ditambahkan pengguna, bukan tombol bawaan, jadi tampil sebagai kartu server (lengkap dengan hapus). Tombol SKIN di HTML berstatus PENDING; di app native sudah dihubungkan ke wardrobe asli. Tinggal dites visual di perangkat. |
| servers | `versions/ServerListScreen.kt` | SELESAI (bagian 12). HTML hanya placeholder; header + kartu server + state kosong bergaya Zynz. |
| settings | `ui/screens/content/settings/*` | SELESAI untuk sidebar, judul, dan gaya baris (lihat bagian 2 dan 10). Sisa: pencarian pengaturan, judul sub-grup, tombol RESET DEFAULTS. |
| bootstrap (setup komponen) | `ui/screens/splash/UnpackScreen.kt` | SELESAI (bagian 12). Belum dites di perangkat. |

## 4. Fitur "audit" di HTML dan statusnya di Zalith 2
| Item audit HTML | Status |
|---|---|
| Skin preview / Change skin (PENDING di HTML) | Sudah asli di Zalith 2: `PlayerFace`, `ChangeSkinDialog`, `AccountSkinOperation` |
| Login Microsoft, Ely.by / auth server, Offline | Asli (`game/account/*`) |
| Install konten katalog ke instance yang dipilih user (dialog pilih instance, bisa banyak, file masuk ke folder instance itu) | Asli: `_Download.Quick.kt` (`QuickDownloadDialog`), `_Download.Single.kt` (`SelectVersion`). Tidak perlu ditambah. |
| Java manager, control manager, Terracotta multiplayer | Asli |
| Catatan "browser preview / native bridge belum tersambung" | DIHAPUS, tidak berlaku di app native |

## 5. Pemetaan desain ke Compose
- Warna: `--lime #77d34c`, `--lime2 #4b9d32`, `--ink #17171d`, `--panel rgba(28,27,37,.78)`, `--line rgba(255,255,255,.14)`, `--muted #c5c1ce`, emas audit `#e5cb92` -> `ZynzColors`.
- Font: `--font` Monocraft (isi), `--button-font` Minecraft Fifty (tombol, judul) -> `ZynzFont`, `ZynzButtonFont`.
- Radius 3px -> `ZynzShapes` (2 sampai 6 dp).
- Gerak (HTML): 150/210/280 ms, easing `cubic-bezier(.2,.8,.2,1)` -> `tween(..., easing = CubicBezierEasing(.2f,.8f,.2f,1f))`.
- Teks kecil di HTML memakai 7 sampai 11 px; di Compose pakai sp sedikit lebih besar agar terbaca di HP.

## 6. Cara kerja untuk AI/dev berikutnya
1. `git clone https://github.com/ZalithLauncher/ZalithLauncher2` lalu `git apply zynz-zalith2.patch`.
2. Build: `./gradlew :ZalithLauncher:assembleDebug` (butuh Android SDK + NDK, isi `local.properties`).
3. Aturan: jangan ubah logika game/akun/download, hanya lapisan UI. Pakai ViewModel dan state yang sudah ada (contoh wiring di `ZynzHomeScreen.kt`).
4. Strategi per layar: bungkus dengan `if (LauncherSettings.launcherColorTheme.state == ColorThemeType.ZYNZ)` seperti di `LauncherScreen.kt`, supaya tema lain tetap utuh.
5. Tambah string EN dan ID untuk setiap teks baru.
6. Untuk membaca HTML tanpa base64: hapus semua `data:...;base64,...` dulu (jadi sekitar 360 KB).

## 7. Hasil pencarian menu yang hilang (13 Des 2026)
- Semua ~120 pengaturan global di registry (`ControlSettings`, `GameSettings`, `GameUiSettings`, `LauncherSettings`, `MiscSettings`, `RendererSettings`) sudah punya menu di UI. Satu-satunya tanpa referensi UI: `currentGamePathId` (state internal, bukan menu).
- Per-instance: ikon custom, reset ikon, ringkasan versi, rename, export, log, hapus, dan pintasan folder (versi, saves, resource pack, shader, mod, screenshot, log, crash report) sudah ada di `VersionOverViewScreen.kt`.
- Satu-satunya field `VersionConfig` tanpa UI adalah `customPath`; sudah ditambahkan (lihat bagian 2). Folder dibuat otomatis (`mkdirs`) saat konfigurasi disimpan.
- Belum ada: tombol pilih folder untuk `customPath` (saat ini input teks). Bisa memakai `navigateToFileSelector` seperti di `VersionsManageScreen.kt`.

## 8. Skins & Capes Studio: perilaku jubah (v5)
- Jubah di Studio HANYA LOKAL. Tidak ada lagi pemanggilan ke Microsoft (`ApplyMicrosoftCape`/`FetchMicrosoftCapes` tidak dipakai di tampilan Zynz). Skin tetap memakai alur asli (ditahan lalu Apply).
- Galeri: PNG rasio 2:1 (64x32 atau kelipatan 64 lebar) diimpor ke `DIR_ACCOUNT_CAPE/local_gallery/`. Memilih jubah menyalinnya ke `Account.getLocalCapeFile()` (`<uuid>_local.png`), langsung tanpa Apply. "Clear Local Cape Override" menghapus file itu. Cache jubah asli akun (`getCapeFile()`) tidak disentuh.
- Efek di game: akun OFFLINE saja. `OfflineYggdrasilServer.addCharacter` kini ikut memuat jubah lokal, dan `LaunchArgs` menyalakan server itu juga bila akun hanya punya jubah lokal (tanpa skin lokal). Akun Microsoft/auth server: jubah lokal hanya tampil di pratinjau launcher (game memakai sesi asli, jadi tetap menampilkan jubah asli). Mengubahnya butuh mengganti sesi login, di luar lingkup UI.
- Pratinjau (Home, Account, Studio) memakai `Account.getEffectiveCapeFile()`: override lokal bila ada, jika tidak jubah akun.
- Menghapus akun ikut menghapus jubah lokalnya.
- Beda dari referensi: tidak ada zoom %, toggle visibilitas jubah, atau galeri skin lokal (skin tetap diunggah/disimpan lewat alur asli). Sidebar kiri screenshot diabaikan.
- Belum dites di perangkat: cek jubah offline benar-benar muncul di game (butuh authlib-injector berjalan).

## 9. Katalog Zynz (v6)
Keputusan:
- Berlaku untuk 5 layar pencarian (Mods, Modpacks, Resource Packs, Shaders, Saves) lewat satu titik: `SearchAddonScreen`. Saat tema ZYNZ, `Row { ResultListLayout + SearchFilter }` diganti `ZynzCatalogSearchLayout`. Tema lain tidak berubah. `SearchScreenViewModel` tidak diubah.
- Modal detail HTML TIDAK dibuat. Layar detail asli (`DownloadAddonScreen`) dipertahankan karena memuat daftar versi, dependensi, tandanya "sudah terpasang", dan pilihan instance tujuan (banyak instance). Menirunya sebagai modal berarti menulis ulang logika unduhan. Tampilannya sudah mengikuti warna/font/bentuk Zynz lewat tema.
- Tombol "Import modpack" (di `extraFilter` layar Modpack) tetap ada: dirender di header katalog, bukan hilang.
- Sidebar memuat item "Game" di atas (tujuan `downloadGameScreen`, tombol NEW INSTALLATION menuju ke sana). HTML tidak punya item ini, tapi tanpanya pengguna tidak bisa kembali ke layar versi dari dalam katalog.
- Favorit memakai `FavoriteProjectsRepository` asli (di Zalith tombolnya dinonaktifkan/di-comment di daftar hasil, tapi repositorinya dipakai layar Favorites). Hati di kartu mengikutinya langsung.
- Kategori: HTML satu pilihan; Zalith mendukung banyak. Dropdown Zynz memilih satu kategori (menggantikan pilihan sebelumnya) dan menampilkan "N categories" bila sebelumnya ada banyak.
- Paginasi: HTML memakai LOAD MORE; Zalith memakai halaman (PREV / NEXT). Jumlah proyek di kepala hasil = jumlah di halaman ini (API tidak memberi total yang dipakai UI).
- Sumber: HTML hanya Modrinth. Native punya Modrinth + CurseForge, jadi chip sumber bisa diganti (Saves hanya CurseForge, chip terkunci).
- Teks "Browser downloads / Android catalog bridge" di HTML diganti catatan yang benar untuk app native.

Belum dites di perangkat (tidak ada Android SDK / akses Maven di lingkungan kerja; hanya dicek statis: kurung seimbang, semua `R.string` ada di EN dan ID, semua import resolve). Yang perlu dilihat saat build:
- Kompilasi `ZynzCatalog.kt` (API Compose Material3 sesuai versi proyek: `DropdownMenu`, `LazyVerticalGrid`, `CircularProgressIndicator(trackColor=...)`).
- Glyph sidebar (⌂ ⌘ ▦ ▧ ✧ ◉ ♡ #) dan ▾ ♥ ★ ⬇ jatuh ke font sistem bila Monocraft tidak punya glyph-nya.
- Tata letak toolbar di layar sempit/portrait (dirancang untuk landscape; baris filter memakai bobot, belum ada mode vertikal seperti breakpoint 700 px di HTML).
- `DropdownMenu` versi mengambil fokus dari kolom teks saat dibuka (hanya lewat tombol ▾).

## 10. Settings Zynz (v7)
Keputusan:
- Kategori mengikuti 8 layar Zalith asli, bukan 10 di HTML. Pengaturan "In-game UI" dan "Misc" milik HTML sudah tersebar di layar Zalith yang ada (Game, Control, Launcher), jadi tidak dibuatkan layar baru.
- Gaya baris dipasang di titik terpusat (`SettingsCard` / `SettingsCardColumn` / `rememberSettingsCardShape`), jadi ~138 pemakaian kartu ikut berubah tanpa mengedit tiap layar. Efek samping yang disengaja: layar lain yang memakai komponen ini (mis. dialog renderer, panduan awal) juga bersudut kecil saat tema ZYNZ.
- Belum ada: kolom SEARCH SETTINGS (butuh indeks teks dari semua layar), judul sub-grup per kartu (h3 + deskripsi grup; Zalith tidak punya konsep judul grup), kode kunci kecil di tiap baris, banner catatan, dan RESET DEFAULTS (reset global berisiko, perlu desain konfirmasi).
- Kontrol (switch, slider, dropdown) memakai komponen Material yang sudah mengikuti warna dan bentuk tema ZYNZ, bukan gambar ulang piksel-persis seperti slider/switch kotak di HTML.

Belum dites di perangkat. Yang perlu dilihat: tinggi kartu dengan `backgroundGlass` bila latar kustom aktif (garis 1dp antar baris bisa kurang terlihat), `return@BaseScreen` di `SettingsScreen`, dan lebar sidebar 190dp di layar sempit.

## 11. Pemilihan renderer sebagai dropdown (v8)
- Di Zalith, renderer (global, per versi) dan semua kartu pilihan tunggal (driver Vulkan, Graphics API, resolution rule, dll.) memakai `ListSettingsCard` berbentuk accordion. Saat tema ZYNZ, kartu ini kini tampil seperti `<select>` HTML: judul/ringkasan di kiri, kolom nilai bergaris dengan ▾ di kanan, dan daftar pilihan muncul sebagai menu (`DropdownMenu`). Ringkasan detail renderer tetap tampil di tiap item menu, tombol konfigurasi renderer tetap di sebelah kolom.
- Perubahan di `settings/layouts/List.kt` (`BaseListSettingsCard` + parameter `selectedText`). Daftar multi-pilih (`StringListSettingsCard`, mis. plugin native) tetap accordion karena memang bukan satu nilai. Tema lain tidak berubah.
- Belum dites di perangkat. Perlu dilihat: lebar menu untuk item dengan ringkasan panjang, dan menu tidak menutup bila item yang sama diketuk (ketuk di luar menu untuk menutup).



## 12. Bootstrap, Servers, dan modal installation (v9/v10)
**Bootstrap** (`zynz/ZynzBootstrap.kt`, hook di `splash/UnpackScreen.kt`): header + chip status, panel tugas (progress bar, baris tugas dengan status RUNNING/FINISHED/FAILED/queued), panel samping dengan ringkasan log dan tombol install/retry yang memanggil `onAgreeClick` yang sama. Catatan jujur: log hanya merangkum `taskMessage` tugas yang sedang jalan atau gagal, bukan log lengkap seperti di HTML; catatan "native core" di HTML diganti chip status.

**Servers** (`zynz/ZynzServers.kt`, hook di `versions/ServerListScreen.kt`): layar servers di HTML hanya placeholder (SAVED SERVERS, "No server selected", chip EMPTY). Dikonversi: judul + jumlah, kartu server bergaya Zynz (sudut 5dp, border tipis), dan state kosong. Logika ping/tambah/hapus tidak diubah.

**Modal CREATE NEW INSTALLATION (1:1, v10)**: `zynz/ZynzCreateInstallation.kt`, di-hook pada entry `SelectGameVersion` di `download/DownloadGameScreen.kt` (hanya tema ZYNZ; tema lain tetap alur bertahap). Satu dialog: nama, picker versi (cari, tab Releases / All (Snapshots), state kosong), grid loader (Vanilla, Fabric, Forge, NeoForge, Quilt, OptiFine), baris feedback, CANCEL / CREATE. Instalasi memakai lambda `startInstall` yang sama dengan layar Addons (cek notifikasi, data seluler, `viewModel.install`). Catatan jujur:
- Loader memakai build TERBARU = item pertama dari daftar fetch yang sama dengan layar bertahap (asumsi: daftar terurut terbaru dulu, seperti pada auto-pilih Fabric API bawaan). Fabric/Quilt juga mengambil API terbaru; di versi lama tombol Fabric memakai Legacy Fabric. NeoForge/Quilt dinonaktifkan jika versi tidak didukung.
- Tidak ada pemilihan versi loader manual maupun kombinasi OptiFine+Forge di mode ini (di HTML juga tidak ada). Itu masih bisa lewat tema lain.
- CANCEL mereset form (halaman ini berada di dalam tab Download, tidak ada layar sebelumnya untuk kembali).
- Nama otomatis mengikuti aturan bawaan ("1.21.4 Fabric 0.16.x"); jika diedit pengguna, tidak ditimpa lagi.
- `ModifyVersionScreen` (ganti versi game) tetap memakai `SelectGameVersionScreen` asli.

Verifikasi: statis saja (kurung seimbang, R.string EN+ID ada, XML valid). Belum pernah dikompilasi atau dites di perangkat.

## 13. Interaksi pratinjau pemain di Home (v11)
Native Zalith 2.8+ menampilkan model pemain permanen di layar utama (`PetModelContent` di `LauncherScreen.kt`, komponen `PetModelView`/PetLib). Layar Home Zynz sebelumnya menggantikan seluruh layar itu sehingga model hilang. Ditambahkan `zynz/ZynzHomePlayer.kt` (dipasang di kiri bawah `ZynzHomeScreen`) dengan interaksi bawaan: animasi Idle, mata mengikuti sentuhan (gaze global), ketuk model memicu animasi Interact, geser horizontal memutar model. Skin/jubah/arm diambil dari akun terpilih seperti di native. Perbedaan dari native: geser-putar AKTIF (di native dimatikan karena bentrok dengan geser kartu menu aksi, yang tidak ada di Zynz). Posisi/ukuran (190dp lebar, 68% tinggi, kiri bawah) adalah perkiraan, perlu dicek visual di perangkat. Layar Akun Zynz dan Skin Studio sudah memakai `PetModelView` yang sama sejak sebelumnya (Skin Studio sengaja `gazeEnabled=false` seperti native untuk dialog).

---

## v12 (tambahan setelah v11)

Baru:
- Settings: RESET DEFAULTS per kategori (konfirmasi dialog; akun, folder game, controlLayout tidak direset).
- Settings: SEARCH SETTINGS (75 entri indeks dari layar asli; ketuk hasil -> buka kategori, tidak scroll ke baris).
- Folder game instance custom: tombol "Choose folder..." (file selector bawaan + cek izin penyimpanan). Pilihan langsung disimpan ke config.
- Katalog: toolbar responsif (>= 700dp satu baris; lebih sempit ditumpuk, filter dua per baris).
- Favorites dan Search by ID: header Zynz (isi tetap layout Zalith).

File baru di daftar changed: VersionSettingsScreen.kt, FavoritesScreen.kt, SearchIdScreen.kt.
Diubah: ZynzSettings.kt, ZynzCatalog.kt, VersionConfigScreen.kt, strings.xml (EN, ID).

Belum:
- Kode kunci kecil per baris dan judul sub-grup (Zalith tidak punya konsep grup).
- Modal detail katalog (sengaja dipertahankan layar detail asli).
- Restyle penuh isi Favorites / Search by ID.
- Belum dikompilasi/dites di perangkat. Basis: Zalith2 main a82ffd6 (12 Des 2026).

---

## v13: JRE dipisah dari source (diunduh saat dibutuhkan)

Perubahan:
- `assets/runtimes/jre-8|17|21|25` dihapus dari source lewat `scripts/remove-bundled-jre.sh`
  (`runtimes/jna` tetap). Build script aman: cleanup JRE-nya null-safe.
- Baru `game/multirt/JreDownloadManager.kt`: unduh `jre{8,17,21,25}-pojav.zip` dari rilis `rolling`
  MojoLauncher/android-openjdk-build-multiarch (HTTPS saja, cek ukuran/panjang, validasi versi mayor
  setelah pasang), pasang lewat `RuntimesManager.installRuntimeBinPack`. Satu unduhan per JRE.
- Baru `game/multirt/LaunchRuntime.kt`: meniru logika `GameLauncher.getRuntime()` untuk memutuskan
  JRE yang perlu diunduh (auto-pick, Babric = 17, runtime kustom pengguna dihormati).
- `GameLaunchFlow.kt`: task "Preparing Java runtime" sebelum task launch (progres tampil di UI launch).
- `GameJVMRunner.kt`: `runJvmRetryRuntimes` memastikan JRE ada (Forge/OptiFine installer, retry 8->17->21).
- `JavaManageScreen.kt`: tombol "Download Java" (dialog 4 versi) lewat TaskSystem.
- String EN/ID; `multirt_no_java_8` kini mengarahkan ke Java Manager.

Beda dari Cubiq-Launcher (sengaja):
- Nama arsip Java 17 di Cubiq (`jre-new-pojav.zip`) 404; yang benar `jre17-pojav.zip`.
- Tanpa mirror proxy pihak ketiga (ghproxy): biner yang dieksekusi tidak boleh lewat proxy tak tepercaya.
- Tidak ada fallback ke backup offline / aset.

Terverifikasi di sandbox: keempat URL jre{8,17,21,25}-pojav.zip ada; isi zip (universal.tar.xz,
bin-{arm,arm64,x86,x86_64}.tar.xz, version) dan `release` (JAVA_VERSION, OS_ARCH) terbaca sesuai
parser Zalith (8 -> "1.8.0_512" ditangani).
Belum: kompilasi/tes perangkat; tidak ada hash pin (rilis `rolling` berubah-ubah); instalasi pertama
butuh internet (~30-45 MB per JRE).

## v14
- Modal CREATE NEW INSTALLATION: kartu nonaktif "Horizon (Minecraft Rust) - COMING SOON!" + catatan
  di bawah grid loader. Tidak masuk enum ZLoader, tidak bisa dipilih, tidak memengaruhi pembuatan instalasi.

---

## v15: Sidebar bergaya Cubiq Launcher (identitas Zynz tetap)
Rujukan: `VivxKumar07/Cubiq-Launcher` (`CubiqLandscapeLayout.kt`). Yang ditiru adalah STRUKTUR: sidebar kiri yang bisa diciutkan
(profil di atas, 7 menu selalu muat tanpa scroll, tombol ciut di bawah), logo di tengah atas, pemain di tengah sebagai stage.
Yang TIDAK ditiru: kode, aset, nama, warna, atau font Cubiq. Semuanya ditulis ulang dengan gaya Zynz.

Ciri Zynz yang dipertahankan: aksen lime `#77D34C`, Monocraft + Minecraft Fifty, sudut 3 sampai 8dp, label HURUF BESAR,
garis lime 3dp di tepi kiri menu aktif, wallpaper video, `ZynzHomePlayer`, panel peluncuran + server cepat (kanan bawah), ZynzTify, Terracotta.

File:
- BARU `ui/screens/content/zynz/ZynzSidebar.kt`: `ZynzNav` (PLAY, INSTALLATIONS, SKINS, CONTENT, TERRACOTTA, ZYNZTIFY, SETTINGS),
  `ZynzSidebar`, `ZynzSidebarState` (ciut/lebar disimpan di MMKV `zynzSidebarCollapsed`), `zynzSidebarVisible()` (lebar layar >= 560dp).
- `ui/screens/main/MainScreen.kt`: saat tema ZYNZ dan layar lebar, sidebar dipasang di SEMUA layar utama (bukan hanya Home);
  menu aktif ditentukan dari `mainScreenKey`. `ZynzBackBar` tetap ada di layar non-Home.
- `ui/screens/content/zynz/ZynzHomeScreen.kt`: dengan sidebar, hanya pil nav atas yang disembunyikan. Logo, judul, versi, sambutan, gear,
  akun, pemain, dan panel peluncuran tetap di tempat aslinya, logo/sambutan/pemain digeser sedikit ke kanan agar tidak menempel sidebar.
  Layar sempit (< 560dp) memakai layout lama.
- `res/values/strings.xml`, `res/values-in/strings.xml`: 5 string baru.

Catatan jujur:
- BELUM dikompilasi atau dites di perangkat (tidak ada Android SDK di lingkungan kerja). Hanya dicek statis: kurung seimbang,
  ikon dan string ada, XML valid. Kemungkinan perlu penyesuaian kecil saat build.
- Menu SKINS membuka layar Account (tempat Skins & Capes Studio), karena Zynz tidak punya layar skin terpisah seperti Cubiq.
- Tinggi panel peluncuran dan posisi stage pemain perkiraan; cek visual di perangkat landscape sempit.
- Tidak ada suara klik (Cubiq punya `MinecraftSoundHelper`, Zynz tidak).

## v16: Font judul/tombol diganti
`minecraft_fifty.otf` diganti `minecraft_ten.ttf` (Minecraft Ten, NubeFonts). `ZynzButtonFont` memakai `R.font.minecraft_ten`.
Catatan lisensi: info.txt bawaan font menyebut font ini berlisensi berbayar (payhip.com/b/uyJRa). Pastikan lisensinya dimiliki sebelum APK dibagikan.
