Zynz delta: navigasi dalam game Rust Edition = komponen yang sama dengan game Java Zynz

Salin isi zip ini ke root repo Zynz-Launcher (menimpa file yang sama):
  ZalithLauncher/src/main/java/com/movtery/zalithlauncher/game/horizon/RustControlHost.kt
  engine/starling/packaging/android/java/io/github/juanluci/starling/ZynzGameOverlay.java

RustControlHost sekarang memasang lapisan Compose Zynz yang sama dengan GameScreen Java:
- DraggableGameBall (bola menu; posisi, opacity, tampil memori mengikuti pengaturan Zynz)
- GameMenuSubscreen asli (tab kontrol/gamepad/gestur/gyro di kiri, aksi game di kanan)
- Force Close (dialog asli; hanya proses game :rust dihentikan)
- Ganti layout kontrol (dialog asli) dan Edit tata letak (ControlEditor asli di dalam game)
- Tombol "log" membuka log proses game (logcat) lewat ZynzGameOverlay
- Tombol ZynzTify membuka launcher di layar ZynzTify
Navigasi launcher lama dan bola/menu buatan Java dihapus dari jalur utama; ZynzGameOverlay hanya
menggambar bola+menu sendiri bila lapisan Compose tidak bisa dipasang (cadangan).

Tidak berlaku di Rust Edition (menampilkan toast "Tidak tersedia di Rust Edition"): NoteWeaver,
refresh ukuran layar, input method, kirim keycode. Tombol Terracotta disembunyikan. FPS tidak
tampil (mesin tidak memberi tahu); memori tampil bila diaktifkan.
Pengaturan di panel kiri (mouse, gestur, resolusi, dll.) tampil sama tetapi hanya berpengaruh pada game Java.

BELUM DIKOMPILASI (tidak ada Gradle/Android SDK di sini) dan BELUM DIUJI di perangkat.
