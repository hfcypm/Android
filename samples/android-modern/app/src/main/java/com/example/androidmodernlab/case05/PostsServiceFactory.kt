package com.example.androidmodernlab.case05

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object PostsServiceFactory {
    fun create(baseUrl: String = "https://jsonplaceholder.typicode.com/"): PostsApi {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PostsApi::class.java)
    }
}
