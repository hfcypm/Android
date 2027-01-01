package com.example.androidmodernlab.case09

import com.example.androidmodernlab.case05.PostsApi
import com.example.androidmodernlab.case05.PostsRepository
import com.example.androidmodernlab.case05.PostsServiceFactory
import com.example.androidmodernlab.case05.RetrofitPostsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun providePostsApi(): PostsApi = PostsServiceFactory.create()

    @Provides
    @Singleton
    fun providePostsRepository(api: PostsApi): PostsRepository =
        RetrofitPostsRepository(api)
}
