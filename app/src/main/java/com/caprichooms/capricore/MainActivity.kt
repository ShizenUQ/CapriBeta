package com.caprichooms.capricore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.caprichooms.capricore.audio.LipSyncController
import com.caprichooms.capricore.ui.assets.CapriCharacterRepository
import com.caprichooms.capricore.ui.avatar.CapriRigController
import com.caprichooms.capricore.ui.navigation.CapriRoute
import com.caprichooms.capricore.ui.screens.ApiVoiceSettingsScreen
import com.caprichooms.capricore.ui.screens.AvatarGalleryScreen
import com.caprichooms.capricore.ui.screens.MainCompanionScreen
import com.caprichooms.capricore.ui.screens.PersonaSettingsScreen
import com.caprichooms.capricore.ui.state.ReplyPager
import com.caprichooms.capricore.ui.theme.CapriCoreTheme
import com.caprichooms.capricore.ui.theme.CapriThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val scope = rememberCoroutineScope()

    var inventory by remember(context) {
        mutableStateOf(CapriCharacterRepository.loadInventory(context))
    }
    var importStatusMessage by remember { mutableStateOf<String?>(null) }

    val rigController = remember { CapriRigController() }
    val lipSyncController = remember { LipSyncController() }
    val lipSyncState by lipSyncController.state.collectAsState()

    DisposableEffect(lipSyncController) {
        onDispose {
            lipSyncController.release()
        }
    }

    val pager = remember { ReplyPager().apply { setInitialGreeting() } }
    var replyView by remember { mutableStateOf(pager.view()) }
    var themePreset by remember { mutableStateOf(CapriThemePreset.CAPRI) }
    val navController = rememberNavController()

    val toggleTestLipSync = {
        if (lipSyncState.isPlaying) {
            lipSyncController.stop()
        } else {
            lipSyncController.playTestSpeechCadence()
        }
    }

    CapriCoreTheme(preset = themePreset) {
        NavHost(
            navController = navController,
            startDestination = CapriRoute.MAIN,
        ) {
            composable(CapriRoute.MAIN) {
                MainCompanionScreen(
                    rigController = rigController,
                    inventory = inventory,
                    lipSyncState = lipSyncState,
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
                    onOpenAvatarGallery = {
                        navController.navigate(CapriRoute.AVATAR_GALLERY) {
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

            composable(CapriRoute.AVATAR_GALLERY) {
                AvatarGalleryScreen(
                    rigController = rigController,
                    inventory = inventory,
                    lipSyncState = lipSyncState,
                    importStatusMessage = importStatusMessage,
                    activePreset = themePreset,
                    onSelectPreset = { themePreset = it },
                    onTestLipSyncToggle = toggleTestLipSync,
                    onImportZipUri = { uri ->
                        importStatusMessage = "Importing character pack..."
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                CapriCharacterRepository.importCharacterPackZip(context, uri)
                            }
                            if (result.success) {
                                inventory = withContext(Dispatchers.IO) {
                                    CapriCharacterRepository.loadInventory(context)
                                }
                            }
                            importStatusMessage = result.message
                        }
                    },
                    onClearImportedPack = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                CapriCharacterRepository.clearImportedPack(context)
                            }
                            inventory = withContext(Dispatchers.IO) {
                                CapriCharacterRepository.loadInventory(context)
                            }
                            importStatusMessage = "Cleared imported pack; using built-in rig/assets."
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
