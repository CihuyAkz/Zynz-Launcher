Zynz delta: navigasi/kontrol Rust Edition memakai cara Cubiq (keyboard + mouse asli), Game Menu tetap Java/Kotlin

Berkas (salin ke root repo Zynz-Launcher, menimpa yang sama):
  engine/starling/packaging/android/java/io/github/juanluci/starling/ZynzInputInjector.java   (BARU)
  engine/starling/packaging/android/java/io/github/juanluci/starling/StarlingActivity.java    (onInputQueueCreated/Destroyed)
  ZalithLauncher/src/main/java/com/movtery/zalithlauncher/game/horizon/RustControlHost.kt

Perubahan:
1. ZynzInputInjector: membuat KeyEvent dan MotionEvent mouse (SOURCE_MOUSE_RELATIVE) lalu memasukkannya ke
   antrean input NDK NativeActivity (InputQueue.sendInputEvent -> nativeSend*), seperti HorizonActivity Cubiq.
   Mesin Rust sudah membaca keyboard/mouse Android asli (android.rs key_input/motion_input): TIDAK ada perubahan Rust.
2. RustControlHost: bila antrean tersedia, tombol layout kontrol dikirim sebagai key GLFW->Android dan klik mouse
   (W/A/S/D, spasi, shift, 1-9 langsung, Esc, dll), geser area lihat jadi gerak mouse, scroll hotbar jadi roda mouse.
   Pemetaan hotbar lewat pulse LB/RB tidak dipakai lagi. Bila antrean tidak ada, jalur gamepad ZynzPad lama jadi cadangan.
3. Overlay Compose (bola menu, Game Menu, kontrol, editor) dipasang sebagai jendela TYPE_APPLICATION_PANEL
   (FLAG_NOT_FOCUSABLE) milik window activity, seperti attachOverlayIfNeeded Cubiq; addContentView jadi cadangan.

Batas yang diketahui:
- Memakai API tersembunyi Android lewat refleksi (InputQueue.sendInputEvent / mPtr). Cubiq memanggil unsealHiddenApis()
  lebih dulu; bila Android memblokirnya, available() false dan jalur gamepad dipakai. Kalau perlu, tambahkan unseal.
- Kursor bebas (menu inventaris Rust yang butuh kursor absolut) belum ada: hanya gerak relatif. Area lihat menutup layar,
  jadi sentuhan langsung ke menu mesin tidak lewat saat tidak ada tombol di titik itu.
- BELUM DIKOMPILASI dan BELUM DIUJI di perangkat (tidak ada Gradle/Android SDK di sini).

Perbaikan "navigasi tidak muncul sama sekali":
- Penyebab kemungkinan besar: ComposeView dipasang lewat addContentView pada NativeActivity, yang view-nya dikuasai native
  (Cubiq juga menghindarinya), sehingga overlay tidak tergambar. Sekarang dipasang lewat jendela panel (WindowManager).
- Panel tidak menangkap sentuhan dan disembunyikan saat mesin tidak memegang pointer (menu utama/Options Rust), supaya
  tombol menu mesin (seperti di layar utama Sunrise) tetap bisa ditekan; aktif lagi di dalam dunia atau saat Game Menu terbuka.
  StarlingActivity.isPointerWanted() dibaca lewat refleksi tiap 200 ms.

Perbaikan "muncul sebentar lalu hilang":
- Penyebab: panel disembunyikan bila mesin tidak memegang pointer, padahal di layar sentuh mesin tidak pernah menangkap pointer
  (hanya mode keyboard+mouse yang menangkapnya). Sekarang sinyalnya "sedang di dalam dunia" dari mesin:
  android.rs set_in_world/in_world, diisi tiap frame di mobile_controls/mod.rs (!pad_in_menu), dibaca lewat JNI
  ZynzPad.onInWorld -> ZynzPad.inWorld() -> RustControlHost. PERLU build ulang mesin Rust (libnya berubah).

Navigasi selalu tampil (seperti Cubiq):
- Panel overlay selalu tampil dan bisa disentuh. Bola Game Menu dan menu selalu ada, juga di menu mesin.
- Tombol kontrol + area lihat hanya dirender di dalam dunia (atau saat Game Menu terbuka).
- Sentuhan yang tidak mengenai navigasi/kontrol diteruskan ke antrean input mesin sebagai sentuhan layar
  (ZynzInputInjector.touch), mirip PassthroughOverlayLayout Cubiq, jadi tombol menu mesin tetap bisa ditekan.

Perbaikan tombol hanya muncul saat Game Menu ditekan + tombol tidak berfungsi:
- Sinyal "di dalam dunia" sebelumnya diisi di mobile_controls (frame sentuh) yang di build Zynz keluar lebih awal, jadi
  selalu false dan kontrol hanya terlihat saat Game Menu terbuka. Sekarang diisi di awal pad_frame (tiap iterasi loop),
  nilai awal true. PERLU build ulang mesin Rust.
- Tombol tidak berfungsi: refleksi InputQueue (API tersembunyi) diblokir Android. Ditambah dependensi
  org.lsposed.hiddenapibypass:hiddenapibypass:4.3 di ZalithLauncher/build.gradle.kts dan unseal di init RustControlHost,
  seperti Cubiq. Log tag "ZynzInput" mencatat bila jalur input gagal.
