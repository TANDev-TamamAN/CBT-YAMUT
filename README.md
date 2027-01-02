# 📱 CBT YAMUT — Ruang Pengayaan Ujian Online

Aplikasi Android resmi untuk **Portal Pengayaan Ujian Online MDTU Madaarisul Ulum Tafsiriyyah (YAMUT)**, Kp. Karang Iyuh, Rajamandala, Rajapolah, Tasikmalaya.

Aplikasi ini membungkus portal ujian berbasis web ke dalam aplikasi Android mandiri (`CBT_YAMUT.apk`) yang dilengkapi sistem pengamanan ujian (*anti-curang*) dan dikompilasi secara otomatis menggunakan **GitHub Actions**.

---

## ✨ Fitur Keamanan & Ujian

* **Anti Layar Pisah & Jendela Mengambang:** Mengunci tampilan aplikasi agar tidak dapat dibuka dalam mode *Split Screen* maupun *Floating Window*.
* **Anti Screenshot & Rekam Layar:** Mencegah pengambilan tangkapan layar (*screenshot*), perekaman layar, serta menyembunyikan pratinjau soal pada menu *Recent Apps*.
* **Konfirmasi Tombol Kembali (*Back*):** Menampilkan dialog peringatan (*Ya / Tidak*) jika santri menekan tombol kembali saat ujian berlangsung. Jika memilih **Ya**, jawaban sementara akan dihapus dan ujian di-reset ke halaman login.
* **Reset Otomatis Saat Keluar Aplikasi:** Jika santri menekan tombol *Home*, membuka *Recent Apps*, atau beralih ke aplikasi lain saat ujian berlangsung, sesi ujian langsung di-reset secara otomatis ke halaman awal (namun tetap aman saat menarik bilah atas untuk mengatur WiFi/data seluler).
* **Terhubung Langsung ke Server Madrasah:** Mendukung mode jadwal mingguan, mode bebas, soal teks Arab (RTL), soal menjodohkan, dan rekap nilai otomatis.

---

## 📂 Struktur Proyek

```text
├── .github/
│   └── workflows/
│       └── build-apk.yml          # Skrip otomatisasi build APK di GitHub Actions
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── assets/            # Aset web ujian (index.html, tailwindcss.js, favicon.webp)
│   │       ├── java/com/yamut/cbt/
│   │       │   └── MainActivity.kt # Logika WebView & pengamanan tombol/layar
│   │       ├── res/drawable/
│   │       │   └── icon_yamut.png # Ikon aplikasi Android
│   │       └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/wrapper/
│   └── gradle-wrapper.properties
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
└── README.md
