package com.example.androidmodernlab.case05

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class PostsRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: PostsRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PostsApi::class.java)
        repository = RetrofitPostsRepository(api)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun getPostMapsTransportDtoToDomainModel() = runBlocking<Unit> {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"id":1,"title":"hello","body":"sample body"}""")
        )

        val post = repository.getPost(1)

        assertEquals(Post(1, "hello", "sample body"), post)
        assertEquals("/posts/1", server.takeRequest().path)
    }

    @Test(expected = retrofit2.HttpException::class)
    fun serverErrorIsNotSilentlyConvertedToEmptyData() = runBlocking<Unit> {
        server.enqueue(MockResponse().setResponseCode(500))
        repository.getPost(1)
    }
}
