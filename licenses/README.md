# Lisensi

Zynz Launcher memakai beberapa lisensi, sesuai asal kodenya.

| Bagian | Lisensi | Berkas |
|---|---|---|
| Kode dan aset asli Zynz (di berkas tanpa header proyek lain) | MIT | `LICENSE` (root) |
| Zalith Launcher 2 (Zynz adalah versi modifikasinya) | GPL-3.0 + syarat tambahan GPLv3 pasal 7 | `licenses/ZalithLauncher2-GPL-3.0.txt`, syarat tambahan di `README.md` |
| Mesin Rust Starling / Sunrise | PolyForm Shield 1.0.0 + Sunrise Additional Terms | `engine/starling/LICENSE`, `engine/starling/LICENSING.md` |
| Semua lisensi mesin di satu tempat | (indeks) | `engine/starling/ZYNZ-LICENSES/README.md` |
| Pustaka pihak ketiga | Masing-masing | `README.md`, layar "open source" di aplikasi |

## Aplikasi hasil build

APK Zynz menggabungkan semua bagian di atas. Karena memuat Zalith Launcher 2, **aplikasi secara keseluruhan
didistribusikan di bawah GPL-3.0** (beserta syarat tambahan Zalith). MIT pada kode asli Zynz tetap sah dan
memungkinkan orang lain memakai kode itu secara terpisah, tetapi tidak mengubah lisensi bagian yang bukan milik Zynz.

Aturan yang tetap berlaku dari Zalith: nama aplikasi tidak memuat "Zalith" atau "ZL", ada label "versi tidak resmi"
yang terlihat, dan pernyataan hak cipta tidak dihapus.

Peringatan: lisensi Shield milik mesin punya larangan bersaing yang tidak ada di GPL. Baca `docs/rust-engine.md`
(bagian Lisensi) sebelum merilis APK yang menyertakan mesin.
