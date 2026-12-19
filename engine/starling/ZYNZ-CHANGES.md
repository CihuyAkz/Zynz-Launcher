# Perubahan Zynz pada Starling

Dasar: Starling v0.9.3, repo https://github.com/starling-client/starling, commit
`e8f7d1528fd3384287110e52b62f770e0bae0df6`. Pohon ini TIDAK tersambung ke repo upstream: ia diedit langsung di
sini. Berkas ini mencatat apa yang berbeda dari upstream, sebagai pemberitahuan perubahan yang diminta lisensi
(`ZYNZ-LICENSES/`).

## Perubahan isi (dulu patch `third_party/horizon-patches/zynz1`, kini sudah tertanam di sumber)

| # | Perubahan |
|---|---|
| 0001 | folder data game ada di folder data Zynz |
| 0002 | pemeriksaan pembaruan Starling dimatikan di build Zynz (`ZYNZ_EMBEDDED`) |
| 0003 | build mod native lewat layanan Starling dimatikan di build Zynz |
| 0004 | client ID Azure bukan milik Starling lagi: dibaca dari `ZYNZ_MSA_CLIENT_ID` saat build |
| 0005 | launcher Starling dilewati: `ha_launcher::start` selalu memilih Game, `back_to_launcher` tidak berbuat apa-apa, pertanyaan "Game atau Launcher" dilewati |

## Pemasang untuk Zynz

- Ditambah `crates/sunrise-client/src/zynz_install.rs` (terdaftar di `client_lib.rs`) dan `packaging/android/java/io/github/juanluci/starling/ZynzInstallActivity.java`.
- `android.rs` (`main`): bila `ZYNZ_INSTALL` diset, memanggil `zynz_install::run` (unduh file resmi, siapkan resource, hapus unduhan) lalu mengakhiri proses, tanpa membuka jendela game.
  Pemasangan memakai fungsi yang sama dengan penyiapan pertama di dalam game (`accounts::download_files`, `preparer::start`) dan melaporkan kemajuannya ke `install-status.json`.

## Perubahan struktur

- Dibuang: `crates/sunrise-client/src/ha_launcher/{launcher.rs, launcher_pages.rs, launcher_gesture.rs, chooser.rs}`,
  yaitu jendela launcher Starling (halaman Play, katalog, pengaturan, lemari kulit). `ha_launcher/mod.rs`: baris
  `pub mod launcher;` dihapus dan `run()` diganti stub. Sisa `ha_launcher` (folder, akun, pengaturan, skin, kode
  katalog, `start`) dipertahankan karena dipakai sisi game.
- Dipertahankan walau namanya "launcher": folder `launcher/src` (pelayar mod bersama; dipakai crate
  `starling-catalog` lewat `#[path]`) dan kelas Java `LauncherActivity`, `DiagnosticsActivity`, `WorkService`
  (jalur mulai-ulang dan pemulihan game).
- Tidak disalin (tidak dipakai build Android): `.git`, `.github`, `.claude`, `.githooks`, `CLAUDE.md` (symlink ke AGENTS.md), `nix/`, `flake.*`,
  `benchmarks/`, `roadmap/`, `packaging/{windows,macos,server}`.
- Ditambah: `ZYNZ-LICENSES/` (semua lisensi di satu tempat) dan berkas ini.

## Belum diverifikasi

Pembuangan UI launcher dan seluruh pohon ini belum dikompilasi (tidak ada Rust/NDK di tempat pembuatan). Build
pertama lewat workflow "Bangun mesin Rust (Horizon)" yang akan membuktikannya.
