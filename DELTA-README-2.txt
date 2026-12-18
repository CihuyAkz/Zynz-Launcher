Zynz Launcher - delta 2: engine Starling dipindah ke repo (engine/starling)

URUTAN: (1) ekstrak zynz-engine-starling.zip di akar repo, (2) ekstrak zip ini (zynz-delta-2.zip) di akar repo, (3) commit dan push.
Berkas di sini berisi ISI LENGKAP, bukan diff; tidak ada patch yang perlu dijalankan.

Isi delta ini:
- horizon-engine.properties : source_dir=engine/starling, revision=2 (kosongkan source_dir untuk mode lama)
- scripts/build-horizon-engine.sh : mode sumber lokal (tag rust-engine-<commit>-l<hash isi>-<profil>-r<rev>)
- .github/workflows/rust.yml : versi Rust dibaca dari engine/starling/tools/ci/rust-version
- .gitignore : engine/starling/target/
- docs/rust-engine.md, licenses/README.md : dokumentasi dan tautan ke engine/starling/ZYNZ-LICENSES/

Setelah push: jalankan workflow "Bangun mesin Rust (Horizon)" (tag Release baru), lalu build APK.
BELUM dikompilasi (Rust/NDK tidak ada di tempat pembuatan). Pembuangan UI launcher Starling baru terbukti oleh build pertama.
