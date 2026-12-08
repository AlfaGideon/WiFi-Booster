package io.github.alfagideon.wifibooster

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.alfagideon.wifibooster.data.SettingsStore
import io.github.alfagideon.wifibooster.ota.OtaState
import io.github.alfagideon.wifibooster.ota.OtaViewModel
import io.github.alfagideon.wifibooster.router.RouterWebScreen
import io.github.alfagideon.wifibooster.ota.UpdateManifest
import io.github.alfagideon.wifibooster.ui.BoosterViewModel
import io.github.alfagideon.wifibooster.ui.screens.*
import io.github.alfagideon.wifibooster.ui.theme.WifiBoosterTheme

class MainActivity : ComponentActivity() {

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* не критично */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        setContent {
            WifiBoosterTheme {
                AppRoot()
            }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private const val UPDATE_ROUTE = "update"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot() {
    val nav = rememberNavController()
    val ctx = LocalContext.current
    val store = remember { SettingsStore(ctx) }
    var customGateway by remember { mutableStateOf("") }

    val boosterVm: BoosterViewModel = viewModel()
    val otaVm: OtaViewModel = viewModel()

    LaunchedEffect(Unit) {
        // Пользовательский адрес шлюза (если задан) имеет приоритет над автоопределением.
        store.settings.collect {
            customGateway = it.customGateway.trim()
            boosterVm.refreshConnection(customGateway)
        }
    }

    val otaState = otaVm.state.collectAsStateWithLifecycleCompat().value

    // Какое обновление показывать в диалоге (после успешной проверки подписи).
    var pendingInstall by remember { mutableStateOf<Pair<UpdateManifest, String>?>(null) }
    var needInstallPermission by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        boosterVm.refreshConnection()
        boosterVm.scanAir()
    }

    // Автоматически скачиваем найденное обновление (без установки).
    LaunchedEffect(otaState) {
        when (val s = otaState) {
            is OtaState.Available -> otaVm.fetch(s.manifest)
            is OtaState.ReadyToInstall -> pendingInstall = s.manifest to s.apkPath
            else -> Unit
        }
    }

    pendingInstall?.let { (manifest, apkPath) ->
        AlertDialog(
            onDismissRequest = { pendingInstall = null },
            title = { Text("Доступно обновление ${manifest.versionName}") },
            text = {
                Column {
                    Text(
                        "Подпись и контрольная сумма проверены. Установить сейчас?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (manifest.changelog.isNotEmpty()) {
                        Text(
                            "\n" + manifest.changelog.joinToString("\n") { "• $it" },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val canInstall = otaVm.canInstallPackages()
                    pendingInstall = null
                    if (canInstall) {
                        otaVm.installNow(apkPath)
                    } else {
                        needInstallPermission = true
                    }
                }) { Text("Обновить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingInstall = null }) { Text("Позже") }
            }
        )
    }

    if (needInstallPermission) {
        AlertDialog(
            onDismissRequest = { needInstallPermission = false },
            title = { Text("Разрешите установку") },
            text = {
                Text(
                    "Android требует однократно разрешить установку обновлений для WiFi Booster. " +
                        "После обновления приложение снова откроется автоматически."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    needInstallPermission = false
                    val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                        data = Uri.parse("package:${ctx.packageName}")
                    }
                    runCatching { ctx.startActivity(intent) }
                }) { Text("Открыть настройки") }
            },
            dismissButton = {
                TextButton(onClick = { needInstallPermission = false }) { Text("Отмена") }
            }
        )
    }

    val tabs = listOf(
        Tab("home", "Обзор", Icons.Default.Home),
        Tab("router", "Роутер", Icons.Default.Router),
        Tab("vpn", "VPN", Icons.Default.Security),
        Tab("speed", "Скорость", Icons.Default.Speed)
    )

    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    vm = boosterVm,
                    onOpenRouter = { nav.navigate("router") },
                    onOpenSpeed = { nav.navigate("speed") },
                    onOpenVpn = { nav.navigate("vpn") },
                    onOpenSettings = { nav.navigate("settings") }
                )
            }
            composable("router") {
                RouterScreen(
                    vm = boosterVm,
                    store = store,
                    onOpenAdminPanel = { nav.navigate("admin") }
                )
            }
            composable("admin") {
                RouterWebScreen(
                    gateway = boosterVm.connection.collectAsStateWithLifecycleCompat().value.gateway,
                    customGateway = customGateway,
                    onBack = { nav.popBackStack() }
                )
            }
            composable("vpn") { VpnScreen() }
            composable("speed") { SpeedScreen(boosterVm) }
            composable("settings") { SettingsScreen(store, onOpenUpdates = { nav.navigate(UPDATE_ROUTE) }) }
            composable(UPDATE_ROUTE) { UpdateScreen(otaVm) }
        }
    }
}
