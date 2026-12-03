package com.example.bukuku.data.repository

import com.example.bukuku.data.local.BukuDao
import com.example.bukuku.data.local.BukuEntity
import com.example.bukuku.data.preferences.PreferencesManager
import com.example.bukuku.data.remote.ApiService
import com.example.bukuku.data.remote.RetrofitInstance
import com.example.bukuku.data.remote.dto.PostDto
import com.example.bukuku.data.remote.dto.UserDto
import kotlinx.coroutines.flow.Flow

/**
 * Repository yang bertindak sebagai single source of truth,
 * menghubungkan DAO (Room Database), PreferencesManager (DataStore),
 * dan ApiService (Retrofit Remote API).
 */
class BukuRepository(
    private val bukuDao: BukuDao,
    private val preferencesManager: PreferencesManager,
    private val apiService: ApiService = RetrofitInstance.apiService
) {

    // --- Bagian Remote REST API (User & Related Posts) ---

    /**
     * Mengambil daftar User / Penulis dari REST API.
     * @param useInvalidEndpoint jika true, akan memanggil endpoint salah untuk pengujian error.
     */
    suspend fun getUsers(useInvalidEndpoint: Boolean = false): Result<List<UserDto>> {
        return runCatching {
            if (useInvalidEndpoint) {
                apiService.getUsersInvalid()
            } else {
                apiService.getUsers()
            }
        }
    }

    /**
     * Mengambil daftar Post / Karya yang berelasi dengan userId tertentu dari REST API.
     * @param useInvalidEndpoint jika true, akan memanggil endpoint salah untuk pengujian error.
     */
    suspend fun getUserPosts(userId: Int, useInvalidEndpoint: Boolean = false): Result<List<PostDto>> {
        return runCatching {
            if (useInvalidEndpoint) {
                apiService.getPostsInvalidByUserId(userId)
            } else {
                apiService.getPostsByUserId(userId)
            }
        }
    }

    // --- Bagian Room Database (Buku) ---

    val allBuku: Flow<List<BukuEntity>> = bukuDao.getAllBuku()

    suspend fun getBukuById(id: Long): BukuEntity? {
        return bukuDao.getBukuById(id)
    }

    suspend fun insertBuku(buku: BukuEntity) {
        bukuDao.insertBuku(buku)
    }

    suspend fun updateBuku(buku: BukuEntity) {
        bukuDao.updateBuku(buku)
    }

    suspend fun deleteBuku(buku: BukuEntity) {
        bukuDao.deleteBuku(buku)
    }

    suspend fun updateStatusBaca(id: Long, sudahDibaca: Boolean) {
        bukuDao.updateStatusBaca(id, sudahDibaca)
    }

    // --- Bagian Preferences DataStore (Pengaturan) ---

    val isCompactView: Flow<Boolean> = preferencesManager.isCompactViewFlow

    suspend fun setCompactView(isCompact: Boolean) {
        preferencesManager.setCompactView(isCompact)
    }
}
