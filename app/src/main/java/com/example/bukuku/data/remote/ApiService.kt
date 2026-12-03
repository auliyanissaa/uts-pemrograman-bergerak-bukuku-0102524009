package com.example.bukuku.data.remote

import com.example.bukuku.data.remote.dto.PostDto
import com.example.bukuku.data.remote.dto.UserDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Interface Retrofit untuk komunikasi dengan REST API (JSONPlaceholder).
 */
interface ApiService {

    /**
     * Endpoint normal untuk mengambil daftar seluruh user (10 item).
     */
    @GET("users")
    suspend fun getUsers(): List<UserDto>

    /**
     * Endpoint salah (invalid) untuk pengujian skenario kegagalan HTTP 404.
     */
    @GET("users_invalid_endpoint_testing")
    suspend fun getUsersInvalid(): List<UserDto>

    /**
     * Endpoint untuk mengambil artikel / karya post yang berelasi dengan userId tertentu.
     */
    @GET("posts")
    suspend fun getPostsByUserId(@Query("userId") userId: Int): List<PostDto>

    /**
     * Endpoint salah (invalid) untuk artikel / post untuk pengujian kegagalan.
     */
    @GET("posts_invalid_endpoint_testing")
    suspend fun getPostsInvalidByUserId(@Query("userId") userId: Int): List<PostDto>
}
