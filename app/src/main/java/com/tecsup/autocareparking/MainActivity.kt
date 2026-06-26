package com.tecsup.autocareparking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import org.osmdroid.config.Configuration
import com.tecsup.autocareparking.ui.navigation.CarlthNavHost
import com.tecsup.autocareparking.ui.theme.CarlthTheme

class MainActivity : ComponentActivity() {
    private val appContainer by lazy { CarlthAppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName
        setContent {
            CarlthTheme {
                CarlthNavHost(
                    repository = appContainer.autoRepository,
                    openAiAssistantService = appContainer.openAiAssistantService,
                    assistantReplyNotifier = appContainer.assistantReplyNotifier
                )
            }
        }
    }
}
