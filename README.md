# TitipHub Pegawai (Android APK)

**TitipHub Pegawai** adalah aplikasi mobile berbasis Android (`.apk`) dengan arsitektur *hybrid* (`MainActivity` + `WebView`) yang dirancang khusus sebagai sistem operasional internal petugas layanan penitipan barang (*staff-exclusive* / *non-self-service*) tanpa penerbitan tiket fisik maupun kode tiket terpisah.

Aplikasi ini dikembangkan untuk memenuhi Tugas Akhir Mata Kuliah **Pemrograman Berorientasi Objek (PBO)**, Program Studi Informatika, Fakultas Teknologi Informasi dan Sains Data, Universitas Sebelas Maret (UNS).

---

## Anggota Kelompok 3

| No. | Nama Lengkap | NIM |
| :--- | :--- | :--- |
| 1. | Ramzy Nabhan N F D | L0125136 |
| 2. | Rafi Akmal | L0125124 |
| 3. | Achmad Syabil | L0125140 |

**Dosen Pengampu:** Arif Rohmadi, S.Kom., M.Cs.

---

## Ringkasan Program

TitipHub Pegawai menggantikan pencatatan buku log manual pada layanan penitipan barang dengan memusatkan seluruh kendali operasional—mulai dari pendataan barang masuk (*check-in*), pemantauan okupansi kompartemen, hingga verifikasi pengambilan barang (*check-out*)—secara langsung pada pegawai yang bertugas.

### Fitur Utama (v1.1)
* **Operasional Eksklusif Pegawai (*Staff-Only*):** Pengaturan dan pergantian nama petugas aktif menggunakan `localStorage` (`titip-staff`) yang otomatis tercatat sebagai penerima saat barang masuk dan penyerah saat barang keluar.
* **Manajemen 12 Kompartemen dalam 5 Kategori:**
  * **Kecil:** `S-01` s.d. `S-04` (4 unit)
  * **Sedang:** `M-01` s.d. `M-04` (4 unit)
  * **Besar:** `L-01` s.d. `L-02` (2 unit)
  * **Pendingin:** `C-01` (1 unit)
  * **Brankas:** `V-01` (1 unit)
* **Alur Penitipan (*Check-In*) & Pencegah Alokasi Ganda:** Validasi kecocokan PIN 6 digit sebanyak dua kali dan transaksi atomik `IndexedDB` (`readwrite`) untuk mencegah satu loker terisi dua titipan aktif secara bersamaan.
* **Verifikasi Pengambilan (*Check-Out*) & Keamanan PIN PBKDF2-SHA256:** PIN pelanggan diturunkan menjadi kunci kriptografis menggunakan algoritma **PBKDF2-SHA256** (210.000 iterasi dengan *salt* acak 16 *byte*). Setelah barang dikonfirmasi diambil, kredensial PIN otomatis dihapus dari entitas transaksi.
* **Persistensi Luring (*Offline-First*) & Sinkronisasi Reaktif:** Seluruh status loker dan riwayat transaksi tersimpan secara lokal di perangkat melalui `IndexedDB` dan otomatis disinkronkan ulang saat aplikasi kembali aktif (`visibilitychange`).

---

## Struktur Proyek

```text
TitipHub/
├── app/
│   └── src/
│       └── main/
│           ├── AndroidManifest.xml       # Konfigurasi paket & aktivitas utama Android
│           ├── java/com/titip/pegawai/
│           │   └── MainActivity.kt       # Kontainer native WebView & pengendali aset internal
│           └── assets/
│               ├── index.html            # Kerangka antarmuka & dialog modal transaksi
│               ├── style.css             # Tata letak responsif & tema visual kartu loker
│               └── app.js                # Logika transaksi, state loker, IndexedDB & PBKDF2
└── README.md
```

---

## Cara Menjalankan Secara Lokal (Pratinjau Web)

Untuk menguji antarmuka web secara lokal di peramban sebelum dikompilasi menjadi `.apk`:

1. Buka terminal di dalam direktori yang memuat berkas `index.html`, `style.css`, dan `app.js` (misalnya `app/src/main/assets/`).
2. Jalankan server HTTP lokal menggunakan Python:
   ```bash
   python -m http.server 8000
   ```
3. Buka `http://localhost:8000` pada peramban (*browser*).