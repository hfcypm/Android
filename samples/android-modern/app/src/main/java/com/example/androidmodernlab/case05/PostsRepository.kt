package com.example.androidmodernlab.case05

interface PostsRepository {
    suspend fun getPost(id: Int): Post
}

class RetrofitPostsRepository(
    private val api: PostsApi
) : PostsRepository {
    override suspend fun getPost(id: Int): Post = api.getPost(id).toDomain()
}
