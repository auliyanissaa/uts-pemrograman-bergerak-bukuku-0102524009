# BukuKu — REST API & Remote Data Integration (Pertemuan 8)

| Atribut | Keterangan |
| :--- | :--- |
| **Nama** | Auliya Nissa Amanda Putri |
| **NIM** | 0102524009 |
| **Digit Terakhir NIM** | **9** |
| **Tema Assignment** | **Kombinasi Dua Resource yang Berelasi** (`User Directory` & `User Posts` / `Karya`) |
| **Sumber Data Remote** | [JSONPlaceholder REST API](https://jsonplaceholder.typicode.com/) |

---

## 📱 Deskripsi Aplikasi & Arsitektur Remote Data
**BukuKu** adalah aplikasi Android berbasis **Jetpack Compose** dan **Material 3** yang di-refactor pada Pertemuan 8 untuk mengambil dan menampilkan data dari **REST API** (JSONPlaceholder) menggunakan arsitektur **Data Layer** yang bersih (Clean Architecture / Single Source of Truth).

Pada assignment ini (Digit Terakhir NIM = **9**), aplikasi mengimplementasikan **kombinasi dua resource yang berelasi**:
1. **Resource 1 — User Directory (Penulis)**: Mengambil 10 data pengguna dari `https://jsonplaceholder.typicode.com/users`.
2. **Resource 2 — Posts / Karya Berelasi**: Mengambil seluruh postingan/karya yang ditulis oleh user terpilih berdasarkan `userId` dari `https://jsonplaceholder.typicode.com/posts?userId={id}`.

Aplikasi menangani kondisi **Loading**, **Success**, **Empty**, **Error**, dan **Retry** secara reaktif dan aman tanpa mengalami *crash* saat terjadi kegagalan jaringan atau endpoint salah.

---

## 🛠️ REST API Endpoints yang Digunakan
| Endpoint | Method | Deskripsi |
| :--- | :--- | :--- |
| `/users` | `GET` | Mengambil daftar 10 user/penulis remote. |
| `/posts?userId={id}` | `GET` | Mengambil daftar karya/artikel yang berelasi dengan `userId`. |
| `/users_invalid_endpoint_testing` | `GET` | Endpoint khusus untuk simulasi pengujian kegagalan HTTP 404. |

---

## ✨ Fitur & Spesifikasi Wajib
1. **Retrofit & DTO Mapping**:
   - `UserDto.kt`, `AddressDto.kt`, `CompanyDto.kt`, dan `PostDto.kt` menggunakan `@SerializedName` Gson parsing.
   - Client OkHttp dilengkapi dengan `HttpLoggingInterceptor` serta *timeout* 15 detik.
2. **Arsitektur Data Layer & Repository**:
   - Komunikasi jaringan diisolasi di lapisan data (`ApiService` -> `BukuRepository`).
   - Composable dan ViewModel tidak memanggil API Retrofit secara langsung.
3. **Manajemen UI State (ViewModel & StateFlow)**:
   - ViewModel mengekspos `StateFlow<BukuUiState>` yang mengelola state `RemoteUiState` (`Loading`, `Success`, `Empty`, `Error`).
4. **Layar Utama (Daftar User / Penulis Remote)**:
   - Menampilkan minimal 10 item user menggunakan `LazyColumn`.
   - Dilengkapi *TopAppBar* dengan toggle **Mode Ringkas** dan toggle **Endpoint Salah** untuk pengujian error.
5. **Layar Detail (User Profile & Related Posts)**:
   - Menampilkan profil lengkap user (Nama, Username, Email, Telepon, Perusahaan, Alamat).
   - Menampilkan daftar karya/artikel yang berelasi yang dimuat secara asinkron.
6. **Error Handling & Retry**:
   - Penanganan error untuk skenario offline (koneksi terputus) dan HTTP 404 (endpoint salah).
   - Menyediakan tombol **Coba Lagi (Retry)** pada layar utama maupun layar detail.
7. **Ketahanan Sistem (No Crash)**:
   - Menggunakan `runCatching` di Repository sehingga aplikasi tidak crash pada situasi error apapun.

---

## 📁 Struktur Package Project
```text
com.example.bukuku/
├── data/
│   ├── local/                    # Room Database (BukuEntity, BukuDao, BukuDatabase)
│   ├── preferences/              # Preferences DataStore (PreferencesManager)
│   ├── remote/                   # Retrofit REST API Integration
│   │   ├── dto/                  # Data Transfer Objects (UserDto, PostDto)
│   │   ├── ApiService.kt         # Retrofit Interface
│   │   └── RetrofitInstance.kt   # Singleton Retrofit & OkHttp Client
│   └── repository/
│       └── BukuRepository.kt     # Single Source of Truth Repository
├── ui/
│   ├── navigation/
│   │   └── Screen.kt             # Navigation Routes
│   ├── screens/
│   │   ├── DaftarBukuScreen.kt   # Remote User Directory List Screen (Loading, Error, Success, Retry)
│   │   ├── DetailBukuScreen.kt   # Detail User Profile & Related Posts Screen
│   │   └── FormBukuScreen.kt     # Form Screen (Local compatibility)
│   ├── BukuUiState.kt            # RemoteUiState & BukuUiState definitions
│   └── BukuViewModel.kt          # ViewModel managing StateFlows & Network events
└── MainActivity.kt               # Entry point & NavHost Navigation
```

---

## 🧪 Bukti Pengujian Skenario Kegagalan (Testing Guide)

| Skenario Pengujian | Langkah Pengujian | Hasil / Respon Aplikasi |
| :--- | :--- | :--- |
| **1. Normal** | Buka aplikasi dengan koneksi internet aktif. | Data remote 10 item user berhasil dimuat dan ditampilkan pada `LazyColumn`. Klik user untuk melihat artikel berelasi. |
| **2. Offline (Tanpa Internet)** | Matikan WiFi / Mobile Data atau aktifkan Airplane Mode pada emulator, lalu tekan tombol **Retry / Coba Lagi**. | Aplikasi menampilkan **Error State**: *"🌐 Koneksi internet terputus (Offline)..."* dan tombol **Retry** tanpa mengalami crash. |
| **3. Endpoint Salah** | Aktifkan switch **Endpoint Salah** di TopAppBar. | Aplikasi memanggil endpoint invalid `users_invalid_endpoint_testing` dan menampilkan **Error State**: *"⚠️ Gagal memuat data dari server (HTTP Error 404)..."* tanpa crash. |
| **4. Retry** | Nyalakan kembali internet atau matikan switch Endpoint Salah, lalu tekan **Coba Lagi (Retry)**. | Tombol Retry memuat ulang data dari server dan data 10 user remote berhasil ditampilkan kembali (*Success State*). |

---

## 🚀 Cara Menjalankan Aplikasi
1. Buka proyek **BukuKu** di **Android Studio**.
2. Pastikan perangkat Android (Fisik / Emulator) terhubung ke internet.
3. Jalankan **Gradle Sync** jika diperlukan.
4. Klik **Run (`app`)** ▶️ untuk menjalankan aplikasi.

---

## 🤖 Deklarasi Penggunaan AI
- **Tool AI yang Digunakan**: Gemini / Assistant AI.
- **Bagian yang Dibantu AI**: Membantu perancangan DTO Retrofit, penyusunan kelas `RemoteUiState`, serta pembuatan panduan pengujian dan dokumentasi `README.md`.
- **Integritas & Verifikasi**: Seluruh kode Kotlin, DTO, Repository, ViewModel `StateFlow`, UI Jetpack Compose, serta skenario pengujian offline & endpoint error telah diperiksa, diuji, dan diverifikasi secara mandiri.
