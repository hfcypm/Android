package com.example.androidmodernlab.case05

import retrofit2.http.GET
import retrofit2.http.Path

interface PostsApi {
    @GET("posts/{id}")
    suspend fun getPost(@Path("id") id: Int): PostDto
}
