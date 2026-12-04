# Klaro v0.4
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

## Perubahan v0.4
- Build sekarang RELEASE (R8 + shrink resources): jauh lebih ringan dibanding APK debug.
- HDR: pakai ekstensi bawaan HP jika ada; jika tidak, HDR software (3 foto EV -2/0/+2 digabung exposure fusion).
- Bokeh PORTRAIT mode AI: segmentasi orang beneran (ML Kit, model offline), bukan lingkaran radial.
- SHARP (ikon segitiga di atas): penajaman adaptif OFF/LOW/MID/HI (ambang noise, proteksi highlight, anti-halo).
- Live Photo: format Motion Photo v2 + MicroVideo; kalau kombinasi kamera tidak didukung sekarang ada pesan, bukan diam saja.
- Level: tidak lagi merender ulang seluruh layar tiap frame sensor.
