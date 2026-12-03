package com.example.bukuku.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bukuku.data.local.BukuEntity
import com.example.bukuku.data.remote.dto.PostDto
import com.example.bukuku.data.remote.dto.UserDto
import com.example.bukuku.data.repository.BukuRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.UnknownHostException

/**
 * ViewModel untuk mengelola Remote REST API (Users & Related Posts), state UI, validasi input,
 * dan logika bisnis aplikasi BukuKu.
 */
class BukuViewModel(
    private val repository: BukuRepository
) : ViewModel() {

    // Remote REST API StateFlows
    private val _userListState = MutableStateFlow<RemoteUiState<List<UserDto>>>(RemoteUiState.Loading)
    private val _selectedUserPostsState = MutableStateFlow<RemoteUiState<List<PostDto>>>(RemoteUiState.Loading)
    private val _isInvalidEndpointMode = MutableStateFlow(false)
    private val _selectedUser = MutableStateFlow<UserDto?>(null)

    // State lokal untuk Room & Preferences compatibility
    private val _judulInput = MutableStateFlow("")
    private val _penulisInput = MutableStateFlow("")
    private val _kategoriInput = MutableStateFlow("")
    private val _bukuYangDiedit = MutableStateFlow<BukuEntity?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _isSaveSuccess = MutableStateFlow(false)

    init {
        // Otomatis mengambil data user saat ViewModel diinisialisasi
        fetchUsers()
    }

    private val _formState = combine(
        combine(_judulInput, _penulisInput, _kategoriInput) { j, p, k -> Triple(j, p, k) },
        combine(_bukuYangDiedit, _errorMessage, _isSaveSuccess) { edit, err, save -> Triple(edit, err, save) }
    ) { (j, p, k), (edit, err, save) ->
        FormFields(j, p, k, edit, err, save)
    }

    /**
     * StateFlow utama yang menggabungkan seluruh state aplikasi (Remote API + Local Room & DataStore).
     */
    val uiState: StateFlow<BukuUiState> = combine(
        combine(_userListState, _selectedUserPostsState) { users, posts -> Pair(users, posts) },
        combine(_isInvalidEndpointMode, _selectedUser) { invalid, user -> Pair(invalid, user) },
        combine(repository.allBuku, repository.isCompactView) { buku, compact -> Pair(buku, compact) },
        _formState
    ) { (users, posts), (invalid, user), (buku, compact), form ->
        BukuUiState(
            userListState = users,
            selectedUserPostsState = posts,
            isInvalidEndpointMode = invalid,
            selectedUser = user,
            daftarBuku = buku,
            isCompactView = compact,
            judulInput = form.judul,
            penulisInput = form.penulis,
            kategoriInput = form.kategori,
            bukuYangDiedit = form.bukuEdit,
            errorMessage = form.error,
            isSaveSuccess = form.saveSuccess
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BukuUiState()
    )

    /**
     * Fungsi tunggal pemroses Event dari UI.
     */
    fun onEvent(event: BukuUiEvent) {
        when (event) {
            // Event Remote REST API
            is BukuUiEvent.OnFetchUsers, is BukuUiEvent.OnRetryFetchUsers -> fetchUsers()
            is BukuUiEvent.OnSelectUser -> {
                _selectedUser.value = event.user
                fetchUserPosts(event.user.id)
            }
            is BukuUiEvent.OnFetchUserPosts -> fetchUserPosts(event.userId)
            is BukuUiEvent.OnRetryFetchUserPosts -> fetchUserPosts(event.userId)
            is BukuUiEvent.OnToggleInvalidEndpointMode -> {
                _isInvalidEndpointMode.value = event.isInvalid
                fetchUsers()
                _selectedUser.value?.let { fetchUserPosts(it.id) }
            }

            // Event Local Room & Form
            is BukuUiEvent.OnJudulChanged -> {
                _judulInput.value = event.judul
                if (_errorMessage.value != null) _errorMessage.value = null
            }
            is BukuUiEvent.OnPenulisChanged -> _penulisInput.value = event.penulis
            is BukuUiEvent.OnKategoriChanged -> _kategoriInput.value = event.kategori
            is BukuUiEvent.OnToggleCompactView -> setCompactView(event.isCompact)
            is BukuUiEvent.OnSelectBukuForEdit -> prepareEditBuku(event.buku)
            is BukuUiEvent.OnClearError -> _errorMessage.value = null
            is BukuUiEvent.OnResetForm -> resetForm()
            is BukuUiEvent.OnClearSaveSuccess -> _isSaveSuccess.value = false
            is BukuUiEvent.OnSaveBuku -> saveOrUpdateBuku(event.bukuId)
            is BukuUiEvent.OnDeleteBuku -> deleteBuku(event.buku)
            is BukuUiEvent.OnToggleStatusBaca -> toggleStatusBaca(event.buku)
        }
    }

    /**
     * Mengambil daftar User dari Repository.
     */
    private fun fetchUsers() {
        viewModelScope.launch {
            _userListState.value = RemoteUiState.Loading
            val result = repository.getUsers(useInvalidEndpoint = _isInvalidEndpointMode.value)
            result.onSuccess { users ->
                _userListState.value = if (users.isEmpty()) {
                    RemoteUiState.Empty
                } else {
                    RemoteUiState.Success(users)
                }
            }.onFailure { exception ->
                _userListState.value = RemoteUiState.Error(formatErrorMessage(exception))
            }
        }
    }

    /**
     * Mengambil daftar Post / Karya yang berelasi dengan userId dari Repository.
     */
    private fun fetchUserPosts(userId: Int) {
        viewModelScope.launch {
            _selectedUserPostsState.value = RemoteUiState.Loading
            val result = repository.getUserPosts(userId, useInvalidEndpoint = _isInvalidEndpointMode.value)
            result.onSuccess { posts ->
                _selectedUserPostsState.value = if (posts.isEmpty()) {
                    RemoteUiState.Empty
                } else {
                    RemoteUiState.Success(posts)
                }
            }.onFailure { exception ->
                _selectedUserPostsState.value = RemoteUiState.Error(formatErrorMessage(exception))
            }
        }
    }

    /**
     * Mengubah exception teknis menjadi pesan error yang informatif bagi pengguna.
     */
    private fun formatErrorMessage(throwable: Throwable): String {
        return when (throwable) {
            is UnknownHostException, is IOException -> {
                "🌐 Koneksi internet terputus (Offline). Silakan periksa koneksi internet Anda dan tekan tombol Coba Lagi."
            }
            is HttpException -> {
                val code = throwable.code()
                "⚠️ Gagal memuat data dari server (HTTP Error $code: Endpoint tidak ditemukan)."
            }
            else -> {
                "❌ Terjadi kesalahan: ${throwable.localizedMessage ?: "Tidak dapat terhubung ke server."}"
            }
        }
    }

    // --- Helper Logic Local Room ---
    private fun setCompactView(isCompact: Boolean) {
        viewModelScope.launch {
            repository.setCompactView(isCompact)
        }
    }

    private fun prepareEditBuku(buku: BukuEntity?) {
        _bukuYangDiedit.value = buku
        if (buku != null) {
            _judulInput.value = buku.judul
            _penulisInput.value = buku.penulis
            _kategoriInput.value = buku.kategori
        } else {
            resetForm()
        }
    }

    private fun resetForm() {
        _judulInput.value = ""
        _penulisInput.value = ""
        _kategoriInput.value = ""
        _bukuYangDiedit.value = null
        _errorMessage.value = null
        _isSaveSuccess.value = false
    }

    private fun saveOrUpdateBuku(bukuId: Long?) {
        val judul = _judulInput.value.trim()
        val penulis = _penulisInput.value.trim()
        val kategori = _kategoriInput.value.trim()

        if (judul.isBlank()) {
            _errorMessage.value = "⚠️ Judul tidak boleh kosong."
            return
        }

        viewModelScope.launch {
            if (bukuId == null || bukuId == 0L) {
                val bukuBaru = BukuEntity(
                    judul = judul,
                    penulis = if (penulis.isBlank()) "Tanpa Penulis" else penulis,
                    kategori = if (kategori.isBlank()) "Umum" else kategori,
                    sudahDibaca = false
                )
                repository.insertBuku(bukuBaru)
            } else {
                val bukuUpdate = BukuEntity(
                    id = bukuId,
                    judul = judul,
                    penulis = if (penulis.isBlank()) "Tanpa Penulis" else penulis,
                    kategori = if (kategori.isBlank()) "Umum" else kategori,
                    sudahDibaca = _bukuYangDiedit.value?.sudahDibaca ?: false
                )
                repository.updateBuku(bukuUpdate)
            }
            _isSaveSuccess.value = true
        }
    }

    private fun deleteBuku(buku: BukuEntity) {
        viewModelScope.launch {
            repository.deleteBuku(buku)
        }
    }

    private fun toggleStatusBaca(buku: BukuEntity) {
        viewModelScope.launch {
            repository.updateStatusBaca(buku.id, !buku.sudahDibaca)
        }
    }

    private data class FormFields(
        val judul: String,
        val penulis: String,
        val kategori: String,
        val bukuEdit: BukuEntity?,
        val error: String?,
        val saveSuccess: Boolean
    )

    companion object {
        fun provideFactory(repository: BukuRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(BukuViewModel::class.java)) {
                        return BukuViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class")
                }
            }
    }
}
