package com.tecsup.autocareparking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.tecsup.autocareparking.ui.navigation.AutoCareNavHost
import com.tecsup.autocareparking.ui.theme.AutoCareTheme

class MainActivity : ComponentActivity() {
    private val appContainer by lazy { AutoCareAppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AutoCareTheme {
                AutoCareNavHost(repository = appContainer.autoRepository)
            }
        }
    }
}
