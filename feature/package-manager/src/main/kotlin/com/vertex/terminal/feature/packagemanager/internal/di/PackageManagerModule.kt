package com.vertex.terminal.feature.packagemanager.internal.di

import com.vertex.terminal.feature.packagemanager.api.PackageIndex
import com.vertex.terminal.feature.packagemanager.api.PackageInstaller
import com.vertex.terminal.feature.packagemanager.api.RepositoryManager
import com.vertex.terminal.feature.packagemanager.internal.index.PackageIndexImpl
import com.vertex.terminal.feature.packagemanager.internal.install.PackageInstallerImpl
import com.vertex.terminal.feature.packagemanager.internal.repository.RepositoryManagerImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class PackageManagerModule {

    @Binds
    @Singleton
    internal abstract fun bindRepositoryManager(impl: RepositoryManagerImpl): RepositoryManager

    @Binds
    @Singleton
    internal abstract fun bindPackageIndex(impl: PackageIndexImpl): PackageIndex

    @Binds
    @Singleton
    internal abstract fun bindPackageInstaller(impl: PackageInstallerImpl): PackageInstaller

    internal companion object {

        @Provides
        @Singleton
        internal fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
