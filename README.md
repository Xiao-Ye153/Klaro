# Klaro v0.2
Kamera Android liquid glass. Kotlin + Jetpack Compose + CameraX.

## Build tanpa PC
1. Upload semua isi folder ini ke repo GitHub (struktur harus sama).
2. Tab Actions -> "Build Klaro APK" (jalan otomatis tiap push).
3. Download artifact `Klaro-debug-apk`, install.

## Fitur
- Layar cek perangkat (SoC, RAM, grafis, stabilisasi, encoder, adaptasi fitur)
- Foto / Video / Portrait, Live Photo (MVIMG), Cinematic (bar 2.39:1, 24fps jika didukung)
- Zoom 0.6x-5x (jika didukung), tap-to-focus, flip, flash/torch, timer, grid, level
- EV, TOOLS manual (ISO, shutter, fokus, white balance) via Camera2 interop
- HDR / Night / Bokeh bawaan vendor via CameraX Extensions (jika HP mendukung)
- Filter (live preview + hasil foto), aspect ratio, quality, EIS, mode GLASS
- Watermark: Glass / Frame / Polaroid (Auto nama HP atau Custom, height/width/roundness)
