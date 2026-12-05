# Klaro v0.5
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

## Perubahan v0.5
- Logo baru (ikon launcher adaptive + splash).
- Bug "1x terlihat seperti zoom 2x": sensor 4:3 dipaksa mengisi layar tinggi (dipotong tengah). Sekarang rasio sensor dicocokkan dengan kotak preview, default 3:4, video 9:16.
- Tombol zoom 0.6x/2x/3x/5x sekarang muncul tepat setelah kamera siap.
- HORIZON: horizon diluruskan otomatis di preview + foto (video belum).
- LOCK: kunci AE/AF/AWB, tap layar memindah titik fokus yang terkunci.
- CINE: mode sendiri di pill; 24 fps + stabilisasi + color grade ditanam ke file video (Media3 Transformer).
- Garis Level dibalik arahnya (sebelumnya miring ke arah yang salah).

## Perubahan v0.6
- Mode baru di pill (bisa digeser): LAPSE (time-lapse), NIGHT (stacking 3-5 frame), PRO (ISO/SS/WB/MF).
- HISTOGRAM dan PEAKING (focus peaking) di menu, dianalisis dari frame preview kecil 4x/detik.
- Pinch-to-zoom dan zoom chip dengan animasi halus (kurva Bezier).
- Video: filter yang dipilih (LUT) dan tombol LOG ditanam ke file lewat Media3.
- Aksen warna jadi ungu-perak (dari logo), tata letak tidak diubah.
- Belum ada: gyro EIS OpenGL, slow-mo (HAL HP tidak mendukung), blur bokeh video, zoom dial putar.
