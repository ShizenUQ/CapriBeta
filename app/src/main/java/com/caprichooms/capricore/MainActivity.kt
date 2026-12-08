package com.caprichooms.capricore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.caprichooms.capricore.ui.assets.CapriSpriteLoader
import com.caprichooms.capricore.ui.navigation.CapriRoute
import com.caprichooms.capricore.ui.screens.ApiVoiceSettingsScreen
import com.caprichooms.capricore.ui.screens.CharacterDebugScreen
import com.caprichooms.capricore.ui.screens.MainCompanionScreen
import com.caprichooms.capricore.ui.screens.PersonaSettingsScreen
import com.caprichooms.capricore.ui.state.ReplyPager
import com.caprichooms.capricore.ui.theme.CapriCoreTheme
import com.caprichooms.capricore.ui.theme.CapriThemePreset

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            CapriApp()
        }
    }
}

@Composable
fun CapriApp() {
    val context = LocalContext.current
    val sprite = remember(context) { CapriSpriteLoader.loadNeutralSprite(context) }
    val pager = remember { ReplyPager().apply { setInitialGreeting() } }
    var replyView by remember { mutableStateOf(pager.view()) }
    var themePreset by remember { mutableStateOf(CapriThemePreset.CAPRI) }
    val navController = rememberNavController()

    CapriCoreTheme(preset = themePreset) {
        NavHost(
            navController = navController,
            startDestination = CapriRoute.MAIN,
        ) {
            composable(CapriRoute.MAIN) {
                MainCompanionScreen(
                    sprite = sprite,
                    replyView = replyView,
                    onStepReplyPage = { direction ->
                        replyView = pager.step(direction)
                    },
                    onSendPreviewMessage = { message ->
                        pager.appendLocalPreviewTurn(message)
                        replyView = pager.view()
                    },
                    onOpenApiVoiceSettings = {
                        navController.navigate(CapriRoute.API_VOICE_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenPersonaSettings = {
                        navController.navigate(CapriRoute.PERSONA_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenCharacterDebug = {
                        navController.navigate(CapriRoute.CHARACTER_DEBUG) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(CapriRoute.API_VOICE_SETTINGS) {
                ApiVoiceSettingsScreen(onBack = { navController.popBackStack() })
            }

            composable(CapriRoute.PERSONA_SETTINGS) {
                PersonaSettingsScreen(onBack = { navController.popBackStack() })
            }

            composable(CapriRoute.CHARACTER_DEBUG) {
                CharacterDebugScreen(
                    sprite = sprite,
                    activePreset = themePreset,
                    onSelectPreset = { themePreset = it },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
