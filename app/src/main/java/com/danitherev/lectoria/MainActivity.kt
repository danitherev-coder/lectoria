package com.danitherev.lectoria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.danitherev.lectoria.navigation.LectoriaNavHost
import com.danitherev.lectoria.ui.theme.LectoriaTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single Activity of the app: entry point injected by Hilt, hosting the
 * Navigation Compose graph inside the Material 3 theme.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LectoriaTheme {
                LectoriaNavHost()
            }
        }
    }
}
