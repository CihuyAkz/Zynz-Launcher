# Lisensi di folder mesin Zynz (`engine/starling`)

Folder ini mengumpulkan SEMUA lisensi yang berlaku untuk isi `engine/starling` dan aplikasi Zynz yang membungkusnya, di satu tempat.

**Berkas asli tetap ada di tempatnya** (`LICENSE`, `LICENSES/`, `licenses/`, `THIRD_PARTY_NOTICES.md`, dan lisensi di dalam `third_party/`, `crates/`, `extras/`, `tools/`), karena dokumen dan kode upstream menautnya. Isi folder ini adalah salinan; bila ada selisih, berkas asli yang menentukan. Jangan hapus pernyataan hak cipta di berkas mana pun.

## Lisensi utama

| Berkas | Keterangan |
|---|---|
| `01-Starling-Sunrise-PolyForm-Shield-1.0.0-and-Sunrise-Additional-Terms-1.0.txt` | Lisensi kode Starling/Sunrise (setelah commit de8b4e2526): PolyForm Shield 1.0.0 + Sunrise Additional Terms 1.0. Ini yang berlaku untuk mesin. |
| `02-Horizon-MIT.txt` | MIT milik Horizon / fork ari: kode yang sudah ada sebelum commit de8b4e2526. |
| `03-Zynz-Launcher-MIT.txt` | MIT untuk kode asli Zynz (perubahan Zynz di folder ini, mis. 0005 dan pembuangan UI launcher, bila bukan turunan kode lisensi lain). |
| `04-ZalithLauncher2-GPL-3.0.txt` | GPL-3.0 milik Zalith Launcher 2 (dasar aplikasi Zynz, bukan bagian mesin; disertakan agar semua lisensi proyek ada di satu tempat). |
| `05-create-MIT.txt` | MIT: kode yang diadaptasi dari Create. |
| `06-iris-features-MIT.txt` | MIT: kode yang diadaptasi dari Iris features. |
| `07-IMPORTS.txt` | Daftar kode yang diimpor dari proyek lain beserta sumber dan lisensinya (salinan LICENSES/IMPORTS). |
| `08-THIRD_PARTY_NOTICES.md` | Pemberitahuan pustaka dan aset pihak ketiga (salinan THIRD_PARTY_NOTICES.md). |
| `09-LICENSING-FAQ.md` | FAQ lisensi Starling/Sunrise (penjelasan, bukan lisensi; bila berbeda, berkas lisensi yang menentukan). |

## Lisensi pihak ketiga (salinan; nama berkas = jalur asli, `/` diganti `__`)

| Salinan | Jalur asli |
|---|---|
| `third-party/crates__sunrise-attestation__LICENSE-APACHE-SIGSTORE` | `crates/sunrise-attestation/LICENSE-APACHE-SIGSTORE` |
| `third-party/crates__sunrise-attestation__tests__fixtures__LICENSE-MIT` | `crates/sunrise-attestation/tests/fixtures/LICENSE-MIT` |
| `third-party/crates__sunrise-client-render__src__jei_recipes__LICENSE.txt` | `crates/sunrise-client-render/src/jei_recipes/LICENSE.txt` |
| `third-party/crates__sunrise-deflate__LICENSE` | `crates/sunrise-deflate/LICENSE` |
| `third-party/crates__sunrise-mod-package__tests__fixtures__registry-manifests__LICENSE` | `crates/sunrise-mod-package/tests/fixtures/registry-manifests/LICENSE` |
| `third-party/crates__sunrise-mod-surface__tests__fixtures__ironfurnaces-4.4.7__LICENSE` | `crates/sunrise-mod-surface/tests/fixtures/ironfurnaces-4.4.7/LICENSE` |
| `third-party/crates__sunrise-mod-surface__tests__fixtures__jei-0.5.0__LICENSE` | `crates/sunrise-mod-surface/tests/fixtures/jei-0.5.0/LICENSE` |
| `third-party/crates__sunrise-mod-surface__tests__fixtures__occultism-0.9.0-alpha.1__LICENSE-occultism.txt` | `crates/sunrise-mod-surface/tests/fixtures/occultism-0.9.0-alpha.1/LICENSE-occultism.txt` |
| `third-party/crates__sunrise-mod-surface__tests__fixtures__occultism-0.9.0-alpha.1__NOTICE.txt` | `crates/sunrise-mod-surface/tests/fixtures/occultism-0.9.0-alpha.1/NOTICE.txt` |
| `third-party/crates__sunrise-theme__icons__glass__LICENSE-hugeicons.txt` | `crates/sunrise-theme/icons/glass/LICENSE-hugeicons.txt` |
| `third-party/crates__sunrise-theme__icons__pixel__LICENSE-pixelarticons.txt` | `crates/sunrise-theme/icons/pixel/LICENSE-pixelarticons.txt` |
| `third-party/extras__libraries__geckolib__LICENSE` | `extras/libraries/geckolib/LICENSE` |
| `third-party/extras__mods__jei__LICENSE` | `extras/mods/jei/LICENSE` |
| `third-party/third_party__android-activity__LICENSE` | `third_party/android-activity/LICENSE` |
| `third-party/third_party__android-activity__LICENSE-APACHE` | `third_party/android-activity/LICENSE-APACHE` |
| `third-party/third_party__android-activity__LICENSE-MIT` | `third_party/android-activity/LICENSE-MIT` |
| `third-party/third_party__libadrenotools__LICENSE.adrenotools` | `third_party/libadrenotools/LICENSE.adrenotools` |
| `third-party/third_party__libadrenotools__lib__linkernsbypass__LICENSE` | `third_party/libadrenotools/lib/linkernsbypass/LICENSE` |
| `third-party/third_party__libmimalloc-sys__LICENSE.txt` | `third_party/libmimalloc-sys/LICENSE.txt` |
| `third-party/third_party__libmimalloc-sys__c_src__mimalloc__v3__LICENSE` | `third_party/libmimalloc-sys/c_src/mimalloc/v3/LICENSE` |
| `third-party/third_party__naga__LICENSE.APACHE` | `third_party/naga/LICENSE.APACHE` |
| `third-party/third_party__naga__LICENSE.MIT` | `third_party/naga/LICENSE.MIT` |
| `third-party/third_party__wgpu-hal__LICENSE.APACHE` | `third_party/wgpu-hal/LICENSE.APACHE` |
| `third-party/third_party__wgpu-hal__LICENSE.MIT` | `third_party/wgpu-hal/LICENSE.MIT` |
| `third-party/third_party__winit__LICENSE` | `third_party/winit/LICENSE` |
| `third-party/tools__lra-catalog__LICENSE` | `tools/lra-catalog/LICENSE` |

## Ringkasan siapa memegang apa

| Bagian | Lisensi |
|---|---|
| Mesin Starling/Sunrise (kode sesudah commit de8b4e2526) | PolyForm Shield 1.0.0 + Sunrise Additional Terms 1.0 |
| Kode Horizon/ari sebelum commit de8b4e2526 | MIT (`02-Horizon-MIT.txt`) |
| Kode impor dari proyek lain | Lisensinya masing-masing (`07-IMPORTS.txt`) |
| Pustaka dan aset pihak ketiga | `08-THIRD_PARTY_NOTICES.md` dan folder `third-party/` |
| Perubahan asli Zynz pada mesin (ZYNZ-CHANGES.md) | MIT (`03-Zynz-Launcher-MIT.txt`), sejauh bukan turunan kode berlisensi lain |
| Aplikasi Zynz secara keseluruhan (memuat Zalith Launcher 2) | GPL-3.0 + syarat tambahan Zalith (`04-ZalithLauncher2-GPL-3.0.txt`) |

## Kewajiban yang paling mudah terlewat (mesin)

Baca `01-...txt` dan `09-LICENSING-FAQ.md` sebelum merilis. Intinya, fork atau port diperbolehkan bila:

- sumbernya publik, gratis, dan tanpa daftar akun, sejak hari rilis, dengan syarat yang sama;
- gratis: tanpa iklan, toko, kosmetik berbayar, tingkatan, atau akses dini di fork, launcher, atau halaman unduhnya (donasi lewat tautan biasa boleh);
- ditandai tidak resmi, menyebut berbasis Sunrise, dan menautkannya;
- tidak memakai logo Sunrise, serta layanan masuk, pembaruan, telemetri, atau penandatanganannya (patch 0002 dan 0004 di Zynz mematikan/menggantinya).

Ini ringkasan, bukan nasihat hukum; yang berlaku adalah teks lisensinya.

