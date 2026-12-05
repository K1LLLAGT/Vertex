package com.vertex.terminal.engine.shell.di

import com.vertex.terminal.engine.shell.api.ShellLauncher
import com.vertex.terminal.engine.shell.internal.ShellLauncherImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ShellModule {

    @Binds
    @Singleton
    internal abstract fun bindShellLauncher(impl: ShellLauncherImpl): ShellLauncher
}
