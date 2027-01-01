package com.example.androidmodernlab.case05

data class Post(
    val id: Int,
    val title: String,
    val body: String
)

data class PostDto(
    val id: Int,
    val title: String,
    val body: String
) {
    fun toDomain() = Post(id = id, title = title, body = body)
}
