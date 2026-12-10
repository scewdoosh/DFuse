package com.dfuse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dfuse.app.presentation.navigation.DFuseNavHost
import com.dfuse.app.presentation.theme.DFuseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DFuseTheme {
                DFuseNavHost()
            }
        }
    }
}
