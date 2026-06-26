package com.tecsup.autocareparking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import org.osmdroid.config.Configuration
import com.tecsup.autocareparking.ui.navigation.AutoCareNavHost
import com.tecsup.autocareparking.ui.theme.AutoCareTheme

class MainActivity : ComponentActivity() {
    private val appContainer by lazy { AutoCareAppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName
        setContent {
            AutoCareTheme {
                AutoCareNavHost(
                    repository = appContainer.autoRepository,
                    openAiAssistantService = appContainer.openAiAssistantService
                )
            }
        }
    }
}
