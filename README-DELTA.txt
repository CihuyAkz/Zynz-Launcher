ZYNZ LAUNCHER - PAKET DELTA (pemasangan Rust Edition oleh Zynz)
===============================================================
Dasar : repo CihuyAkz/Zynz-Launcher, branch main (di-clone 2026-12-19, shallow).
Isi   : 13 berkas baru atau berubah (isi LENGKAP, bukan diff). Tidak ada berkas yang dihapus.

Cara memakai (di akar repo, mulai dari kondisi bersih: `git checkout . && git clean -fd`):
  1. unzip -o zynz-delta-rust-install.zip
  2. bash APPLY.sh        (menghapus APPLY.sh dan README-DELTA.txt sendiri)
  3. commit dan push.
  4. Jalankan workflow "Bangun mesin Rust (Horizon)" LEBIH DULU (engine/starling berubah, jadi tanda Release baru), tunggu Release-nya muncul,
     baru bangun APK.

Yang berubah: membuat instance Rust Edition kini memasang file game lewat dialog Zynz (unduh, runtime Java, ekstrak, siapkan), tanpa layar penyiapan
Starling di dalam game. Rinciannya di docs/rust-engine.md, bagian "Pemasangan file game oleh Zynz".
Belum dikompilasi/diuji: Rust (zynz_install.rs), Java (ZynzInstallActivity), Kotlin (RustInstaller, RustInstallDialog).
