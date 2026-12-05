package com.vertex.terminal.platform.integration.internal.di

import com.vertex.terminal.platform.integration.api.TerminalSessionManager
import com.vertex.terminal.platform.integration.internal.TerminalSessionManagerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class IntegrationModule {

    @Binds
    @Singleton
    internal abstract fun bindTerminalSessionManager(
        impl: TerminalSessionManagerImpl,
    ): TerminalSessionManager
}
