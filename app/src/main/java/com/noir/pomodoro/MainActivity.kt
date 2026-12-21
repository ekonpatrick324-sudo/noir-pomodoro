package com.noir.pomodoro

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noir.pomodoro.ui.components.AmbientBackdrop
import com.noir.pomodoro.ui.components.AppTab
import com.noir.pomodoro.ui.components.FloatingGlassNavBar
import com.noir.pomodoro.ui.screens.DashboardScreen
import com.noir.pomodoro.ui.screens.TimerScreen
import com.noir.pomodoro.ui.theme.NoirPomodoroTheme
import com.noir.pomodoro.viewmodel.PomodoroViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PomodoroViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            NoirPomodoroTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                // Keep screen awake cleanly when enabled and timer is active
                LaunchedEffect(uiState.keepScreenOn, uiState.timer.isRunning) {
                    if (uiState.keepScreenOn && uiState.timer.isRunning) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                // Request notification permission politely on Android 13+ when starting timer
                val notificationLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { /* Optional enhancement; timer works regardless */ }

                NoirAppRoot(
                    uiState = uiState,
                    onToggleStartPause = {
                        if (!uiState.timer.isRunning && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                this,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasPermission) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        viewModel.toggleStartPause()
                    },
                    onReset = viewModel::resetTimer,
                    onSkipPhase = viewModel::skipPhase,
                    onToggleKeepScreenOn = viewModel::toggleKeepScreenOn,
                    onToggleSound = viewModel::toggleSound,
                    onSelectTab = viewModel::selectTab,
                    onSelectRange = viewModel::selectRange,
                    onClearHistory = viewModel::clearHistory
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.syncClock()
    }
}

@Composable
private fun NoirAppRoot(
    uiState: com.noir.pomodoro.viewmodel.MainUiState,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onSkipPhase: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onSelectRange: (com.noir.pomodoro.data.StatsRange) -> Unit,
    onClearHistory: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop(
            phase = uiState.timer.phase,
            isRunning = uiState.timer.isRunning
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            AnimatedContent(
                targetState = uiState.selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                },
                label = "tabTransition"
            ) { tab ->
                when (tab) {
                    AppTab.TIMER -> TimerScreen(
                        uiState = uiState,
                        onToggleStartPause = onToggleStartPause,
                        onReset = onReset,
                        onSkipPhase = onSkipPhase,
                        onToggleKeepScreenOn = onToggleKeepScreenOn,
                        onToggleSound = onToggleSound
                    )
                    AppTab.STATS -> DashboardScreen(
                        uiState = uiState,
                        onSelectRange = onSelectRange,
                        onClearHistory = onClearHistory
                    )
                }
            }

            FloatingGlassNavBar(
                selectedTab = uiState.selectedTab,
                onSelectTab = onSelectTab,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            )
        }
    }
}
