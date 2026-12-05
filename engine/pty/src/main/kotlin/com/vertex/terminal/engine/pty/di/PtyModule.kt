package com.vertex.terminal.engine.pty.di

import com.vertex.terminal.engine.pty.api.ProcessLifecycle
import com.vertex.terminal.engine.pty.api.PtySpawner
import com.vertex.terminal.engine.pty.internal.ProcessReaper
import com.vertex.terminal.engine.pty.internal.PtySpawnerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class PtyModule {

    @Binds
    @Singleton
    internal abstract fun bindPtySpawner(impl: PtySpawnerImpl): PtySpawner

    @Binds
    @Singleton
    internal abstract fun bindProcessLifecycle(impl: ProcessReaper): ProcessLifecycle
}
