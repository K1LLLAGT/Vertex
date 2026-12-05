package com.vertex.terminal.core.di

import com.vertex.terminal.core.api.dispatch.DefaultDispatcher
import com.vertex.terminal.core.api.dispatch.DispatcherProvider
import com.vertex.terminal.core.api.dispatch.EmulatorDispatcher
import com.vertex.terminal.core.api.dispatch.IoDispatcher
import com.vertex.terminal.core.api.dispatch.MainDispatcher
import com.vertex.terminal.core.api.time.Clock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

/**
 * Hilt module that provides core infrastructure singletons:
 * - [Clock] backed by [System.currentTimeMillis]
 * - [DispatcherProvider] backed by [kotlinx.coroutines.Dispatchers]
 * - Individual [CoroutineDispatcher] bindings for each qualifier
 */
@Module
@InstallIn(SingletonComponent::class)
public object CoreModule {

    @Provides
    @Singleton
    public fun provideClock(): Clock = Clock { System.currentTimeMillis() }

    @Provides
    @Singleton
    public fun provideDispatcherProvider(): DispatcherProvider = object : DispatcherProvider {
        override val io: CoroutineDispatcher = Dispatchers.IO
        override val default: CoroutineDispatcher = Dispatchers.Default
        override val main: CoroutineDispatcher = Dispatchers.Main
        // Emulator loops use a dedicated thread on IO to avoid starving other IO tasks
        override val emulator: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(4)
    }

    @Provides
    @IoDispatcher
    public fun provideIoDispatcher(provider: DispatcherProvider): CoroutineDispatcher = provider.io

    @Provides
    @DefaultDispatcher
    public fun provideDefaultDispatcher(provider: DispatcherProvider): CoroutineDispatcher =
        provider.default

    @Provides
    @MainDispatcher
    public fun provideMainDispatcher(provider: DispatcherProvider): CoroutineDispatcher = provider.main

    @Provides
    @EmulatorDispatcher
    public fun provideEmulatorDispatcher(provider: DispatcherProvider): CoroutineDispatcher =
        provider.emulator
}
