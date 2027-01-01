package com.example.androidmodernlab.case05

import com.google.gson.annotations.SerializedName

data class Post(
    val id: Int,
    val title: String,
    val body: String
)

data class PostDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("body") val body: String
) {
    fun toDomain() = Post(id = id, title = title, body = body)
}
