package com.vertex.terminal.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.vertex.terminal.platform.services.api.startTerminalService
import com.vertex.terminal.ui.appshell.AppShell
import com.vertex.terminal.ui.theme.VertexTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
public class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startTerminalService(this)
        enableEdgeToEdge()
        setContent {
            VertexTheme {
                AppShell()
            }
        }
    }
}
