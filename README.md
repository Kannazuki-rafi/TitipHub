# TitipHub

**TitipHub** adalah sistem manajemen penitipan barang (*luggage storage*) berbasis loker yang dirancang untuk operasional internal pegawai tanpa sistem tiket terpisah (*non-self-service*). Proyek ini dikembangkan sebagai tugas akhir mata kuliah **Pemrograman Berorientasi Objek (PBO)** pada Program Studi Informatika, Fakultas Teknologi Informasi dan Sains Data, Universitas Sebelas Maret.

Repositori ini memuat dua artifak pengembangan proyek, yaitu paket aplikasi seluler **Android (APK)** berbasis *WebView* untuk operasional lapangan pegawai dan kode sumber versi **Desktop (Java/JavaFX)** sebagai implementasi model berorientasi objek murni.

---

## Anggota Tim (Kelompok 3)

| Nama | NIM | Program Studi |
| :--- | :--- | :--- |
| Ramzy Nabhan N F D | L0125136 | Informatika — Universitas Sebelas Maret |
| Rafi Akmal | L0125124 | Informatika — Universitas Sebelas Maret |
| Achmad Syabil | L0125140 | Informatika — Universitas Sebelas Maret |

**Dosen Pengampu:** Arif Rohmadi, S.Kom., M.Cs.

---

## Unduhan & Tautan Proyek

* **Repositori Kode Sumber:** [github.com/Kannazuki-rafi/TitipHub](https://github.com/Kannazuki-rafi/TitipHub)
* **Paket Instalasi Android (APK):** [Unduh app-debug.apk (MediaFire)](https://www.mediafire.com/file/6853vhjhqtxpzn7/app-debug.apk/file)

---

## Fitur Utama Aplikasi

1. **Identitas Pegawai Bertugas (*Staff-Exclusive Access*):** Pegawai memilih atau mengisi nama petugas aktif sebelum memulai transaksi. Identitas disimpan secara persisten di perangkat sehingga setiap proses penerimaan (*check-in*) dan penyerahan barang (*check-out*) mencatat nama petugas yang bertanggung jawab.
2. **Alokasi 12 Kompartemen dalam 5 Kategori:**
   * **Kecil (`S-01` – `S-04`):** 4 unit kompartemen standar.
   * **Sedang (`M-01` – `M-04`):** 4 unit kompartemen menengah.
   * **Besar (`L-01` – `L-02`):** 2 unit kompartemen berkapasitas besar.
   * **Pendingin (`C-01`):** 1 unit kompartemen penyimpanan khusus.
   * **Brankas (`V-01`):** 1 unit kompartemen keamanan tinggi.
3. **Pemantauan Peta Loker Waktu Nyata:** Menampilkan status ketersediaan setiap kompartemen secara visual (*Kosong* atau *Terisi*) beserta ringkasan kapasitas total yang otomatis diperbarui melalui peristiwa `visibilitychange` dan setiap perubahan transaksi.
4. **Perlindungan Keamanan PIN PBKDF2-SHA256:** PIN 6 digit pelanggan divalidasi dua kali saat *check-in*, diproses menggunakan fungsi derivasi kunci **PBKDF2-SHA256** (210.000 iterasi dengan *salt* acak 16-byte), dan dihapus otomatis dari catatan transaksi setelah barang dikonfirmasi diambil.
5. **Persistensi Luring (*Offline-First*) & Riwayat Transaksi:** Seluruh catatan transaksi aktif maupun riwayat selesai tersimpan secara lokal menggunakan **IndexedDB**, sedangkan sesi petugas aktif tersimpan pada **Local Storage** sehingga tetap berfungsi penuh tanpa koneksi internet.

---

## Struktur Direktori Repositori

```text
TitipHub/
├── assets/                   # Aset antarmuka dan logika utama aplikasi Android (WebView)
│   ├── index.html            # Struktur halaman utama, peta loker, riwayat, dan dialog formulir
│   ├── app.js                # Logika transaksi, state loker, kriptografi PIN, dan IndexedDB
│   └── style.css             # Tata letak responsif, tema visual, dan pengaturan aksesibilitas
├── META-INF/                 # Metadata dan sertifikat penandatanganan paket APK
├── TitipHub (java)/          # Kode sumber proyek versi Desktop (Java/JavaFX) berbasis OOP murni
├── AndroidManifest.xml       # Konfigurasi paket com.titip.pegawai dan deklarasi MainActivity
├── classes.dex               # Bytecode Dalvik komponen native Android (MainActivity & WebViewClient)
├── classes2.dex              # Bytecode Dalvik pustaka pendukung runtime Android
├── resources.arsc            # Tabel sumber daya terkompilasi paket Android
└── README.md                 # Dokumentasi utama repositori
```

---

## Arsitektur Teknis

* **Versi Android (APK):** Menggunakan arsitektur *hybrid* pada paket `com.titip.pegawai`. Kelas *native* `MainActivity` memuat aset lokal melalui alamat internal terisolasi (`https://titip.invalid/index.html`) menggunakan `WebViewClient`, sementara pengelolaan status loker (*State Machine*), antarmuka reaktif, derivasi kunci PBKDF2-SHA256, dan penyimpanan `IndexedDB` dijalankan secara luring oleh `assets/app.js`.
* **Versi Desktop (`TitipHub (java)`):** Berisi implementasi struktur kelas domain, pewarisan (*inheritance*), dan polimorfisme menggunakan bahasa pemrograman Java dan JavaFX sebagai bagian dari perancangan awal mata kuliah PBO.

---

## Panduan Instalasi (Android)

1. Unduh berkas `app-debug.apk` melalui tautan MediaFire di atas atau bangun ulang dari proyek Android Studio.
2. Buka berkas APK pada perangkat Android dan izinkan opsi **Instal dari sumber tidak dikenal** (*Install unknown apps*) apabila diminta oleh sistem.
3. Jalankan aplikasi **TitipHub**, pilih atau masukkan nama pegawai pada menu **Pilih pegawai**, lalu aplikasi siap digunakan secara luring (*offline*).