package com.vinodsakala.firebaseagent.di

import com.vinodsakala.firebaseagent.data.repository.FirebaseAIRepository
import com.vinodsakala.firebaseagent.data.repository.FirebaseAIRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindFirebaseAIRepository(
        impl: FirebaseAIRepositoryImpl
    ): FirebaseAIRepository
}