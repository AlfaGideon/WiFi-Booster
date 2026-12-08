package io.github.alfagideon.wifibooster.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.State
import kotlinx.coroutines.flow.StateFlow

/**
 * Небольшой хелпер, чтобы не тянуть дополнительную зависимость lifecycle-runtime-compose
 * на каждый экран: подписка на StateFlow из Compose.
 */
@Composable
fun <T> StateFlow<T>.collectAsStateWithLifecycleCompat(): State<T> = this.collectAsState()
