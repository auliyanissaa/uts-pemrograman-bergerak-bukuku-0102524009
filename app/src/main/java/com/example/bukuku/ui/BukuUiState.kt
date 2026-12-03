package com.example.bukuku.ui

import com.example.bukuku.data.local.BukuEntity
import com.example.bukuku.data.remote.dto.PostDto
import com.example.bukuku.data.remote.dto.UserDto

/**
 * State umum untuk pemanggilan REST API yang menangani Loading, Success, Empty, dan Error.
 */
sealed interface RemoteUiState<out T> {
    object Loading : RemoteUiState<Nothing>
    data class Success<T>(val data: T) : RemoteUiState<T>
    object Empty : RemoteUiState<Nothing>
    data class Error(val message: String) : RemoteUiState<Nothing>
}

/**
 * Representasi State UI utama untuk aplikasi BukuKu.
 * Mengintegrasikan Remote API (Users & Related Posts) serta Room Database & DataStore.
 */
data class BukuUiState(
    // Remote API State (JSONPlaceholder - Users & Related Posts)
    val userListState: RemoteUiState<List<UserDto>> = RemoteUiState.Loading,
    val selectedUserPostsState: RemoteUiState<List<PostDto>> = RemoteUiState.Loading,
    val isInvalidEndpointMode: Boolean = false,
    val selectedUser: UserDto? = null,

    // Local Data Room & Preferences (Compatibility)
    val daftarBuku: List<BukuEntity> = emptyList(),
    val isCompactView: Boolean = false,
    val judulInput: String = "",
    val penulisInput: String = "",
    val kategoriInput: String = "",
    val bukuYangDiedit: BukuEntity? = null,
    val errorMessage: String? = null,
    val isSaveSuccess: Boolean = false
)

/**
 * Representasi Event atau Aksi dari UI ke ViewModel.
 */
sealed interface BukuUiEvent {
    // Event Remote REST API
    data object OnFetchUsers : BukuUiEvent
    data object OnRetryFetchUsers : BukuUiEvent
    data class OnSelectUser(val user: UserDto) : BukuUiEvent
    data class OnFetchUserPosts(val userId: Int) : BukuUiEvent
    data class OnRetryFetchUserPosts(val userId: Int) : BukuUiEvent
    data class OnToggleInvalidEndpointMode(val isInvalid: Boolean) : BukuUiEvent

    // Event Local Room & Preferences
    data class OnJudulChanged(val judul: String) : BukuUiEvent
    data class OnPenulisChanged(val penulis: String) : BukuUiEvent
    data class OnKategoriChanged(val kategori: String) : BukuUiEvent
    data class OnSaveBuku(val bukuId: Long?) : BukuUiEvent
    data class OnDeleteBuku(val buku: BukuEntity) : BukuUiEvent
    data class OnToggleStatusBaca(val buku: BukuEntity) : BukuUiEvent
    data class OnToggleCompactView(val isCompact: Boolean) : BukuUiEvent
    data class OnSelectBukuForEdit(val buku: BukuEntity?) : BukuUiEvent
    data object OnClearError : BukuUiEvent
    data object OnResetForm : BukuUiEvent
    data object OnClearSaveSuccess : BukuUiEvent
}
