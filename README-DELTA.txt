ZYNZ LAUNCHER - PAKET DELTA PERUBAHAN
=====================================
Dasar : repo CihuyAkz/Zynz-Launcher, commit 4d4ab77 ("Add or update source from ZIP").
Isi   : 102 berkas baru atau berubah (isi LENGKAP, bukan diff) + daftar 2 berkas yang dihapus (DELETED.txt).
Mencakup semua pekerjaan dari patch pertama sampai sekarang.

Cara memakai (di akar repo, mulai dari kondisi bersih: `git checkout . && git clean -fd`):
  1. Ekstrak zip ini ke akar repo dan timpa berkas yang sama:   unzip -o zynz-delta.zip
  2. Jalankan:                                                   bash APPLY.sh
     (menghapus berkas yang tercantum di DELETED.txt dan memberi izin eksekusi pada scripts/*.sh dan scripts/*.py)
  3. Hapus berkas pembantu (APPLY.sh, DELETED.txt, README-DELTA.txt), lalu commit dan push.
Mesin Rust: BACA docs/rust-engine.md (bagian Lisensi) lebih dulu, lalu jalankan workflow "Bangun mesin Rust (Horizon)".
