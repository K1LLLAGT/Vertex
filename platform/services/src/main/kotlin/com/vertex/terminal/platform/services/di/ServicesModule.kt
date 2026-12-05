package com.vertex.terminal.platform.services.di

import com.vertex.terminal.engine.pty.api.ProcessLifecycle
import com.vertex.terminal.platform.services.api.SessionManager
import com.vertex.terminal.platform.services.internal.SessionManagerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ServicesModule {

    @Binds
    @Singleton
    internal abstract fun bindSessionManager(impl: SessionManagerImpl): SessionManager
}
