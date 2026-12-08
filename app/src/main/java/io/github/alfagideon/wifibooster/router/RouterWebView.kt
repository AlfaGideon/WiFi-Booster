package io.github.alfagideon.wifibooster.router

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.util.Base64
import android.view.ViewGroup
import android.webkit.HttpAuthHandler
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Админ-панель роутера ВНУТРИ приложения.
 *
 * Почему WebView, а не парсинг API: у каждого роутера свой веб-интерфейс, и
 * единственный универсальный и безопасный способ — открыть его так же, как браузер,
 * но в приложении (со сохранением cookies/сессии, авторизацией и историей).
 */
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterWebScreen(
    gateway: String?,
    customGateway: String? = null,
    onBack: () -> Unit
) {
    val hosts = remember(gateway, customGateway) {
        AdminPanelDirectory.hosts(gateway, customGateway)
    }

    // Какой адрес реально отвечает — определяем перебором, чтобы не гадать 0.1 или 1.1.
    var activeHost by remember { mutableStateOf<String?>(null) }
    var probing by remember { mutableStateOf(true) }
    // Пробовали ли уже «зеркальную» схему http <-> https (один раз на адрес).
    var triedSchemeSwap by remember { mutableStateOf(false) }
    var probeNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(hosts) {
        probing = true
        triedSchemeSwap = false
        val found = withContext(Dispatchers.IO) { probeHosts(hosts) }
        activeHost = found
        probing = false
        if (found == null) {
            probeNote = "Ни один адрес не ответил. Проверьте, что телефон подключён к Wi-Fi этого роутера, " +
                "или введите адрес вручную в настройках."
        }
    }

    var manualHost by remember { mutableStateOf("") }
    var pageUrl by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf(0) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var authRequest by remember { mutableStateOf<HttpAuthHandler?>(null) }
    var authLogin by remember { mutableStateOf("") }
    var authPassword by remember { mutableStateOf("") }

    val currentHost = activeHost

    // Системная «назад» — это «назад» в истории WebView, а не выход из приложения.
    BackHandler(enabled = true) {
        val wv = webView
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.apply {
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
            webView = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Админ-панель", fontWeight = FontWeight.SemiBold)
                        Text(
                            currentHost ?: "поиск адреса роутера…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        val wv = webView
                        if (wv != null && wv.canGoBack()) wv.goBack() else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { webView?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Обновить")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                probing -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Text("Ищем адрес роутера…", Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.bodySmall)
                }

                currentHost == null -> Column(
                    Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Роутер не найден", style = MaterialTheme.typography.titleMedium)
                    Text(
                        probeNote ?: "Введите адрес админ-панели вручную.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = manualHost,
                        onValueChange = { manualHost = it },
                        label = { Text("Адрес роутера, например 192.168.0.1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = {
                        val h = manualHost.trim()
                        if (h.isNotEmpty()) {
                            activeHost = h.removePrefix("http://").removePrefix("https://").trimEnd('/')
                            loadError = null
                        }
                    }) { Text("Открыть") }

                    Text(
                        "Обычно это 192.168.0.1 или 192.168.1.1 — посмотрите наклейку на роутере.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                else -> Column(Modifier.fillMaxSize()) {
                    if (progress in 1..99) {
                        LinearProgressIndicator(
                            progress = progress / 100f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(
                        pageUrl.ifEmpty { AdminPanelDirectory.urlFor(currentHost) },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )

                    loadError?.let { err ->
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(err, Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = { webView?.reload() }) { Text("Повторить") }
                        }
                    }

                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )

                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true          // многие админки на JS
                                    databaseEnabled = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    javaScriptCanOpenWindowsAutomatically = true
                                    setSupportMultipleWindows(false)
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    // Обычный десктопный UA: некоторые старые админки
                                    // отдают мобильную «заглушку» вместо полного интерфейса.
                                    userAgentString =
                                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                                            "AppleWebKit/537.36 (KHTML, like Gecko) " +
                                            "Chrome/120.0.0.0 Safari/537.36 WiFiBooster/1.0"
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        progress = newProgress
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(
                                        view: WebView?,
                                        url: String?,
                                        favicon: Bitmap?
                                    ) {
                                        pageUrl = url.orEmpty()
                                        loadError = null
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        pageUrl = url.orEmpty()
                                        triedSchemeSwap = false
                                        loadError = null
                                    }

                                    // Старые админки часто просят HTTP Basic Auth — показываем диалог.
                                    override fun onReceivedHttpAuthRequest(
                                        view: WebView?,
                                        handler: HttpAuthHandler?,
                                        host: String?,
                                        realm: String?
                                    ) {
                                        authRequest = handler
                                    }

                                    // Роутеры отдают самоподписанные сертификаты по HTTPS:
                                    // доверяем ТОЛЬКО локальным адресам, внешние не трогаем.
                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: android.net.http.SslError?
                                    ) {
                                        val host = error?.url?.let { java.net.URI(it).host } ?: ""
                                        if (isLocalAddress(host)) handler?.proceed() else handler?.cancel()
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame != true) return

                                        val failedUrl = request.url.toString()
                                        // Один раз пробуем «зеркальную» схему: http <-> https.
                                        val alternative = when {
                                            failedUrl.startsWith("http://") ->
                                                failedUrl.replaceFirst("http://", "https://")
                                            failedUrl.startsWith("https://") ->
                                                failedUrl.replaceFirst("https://", "http://")
                                            else -> null
                                        }

                                        if (alternative != null && !triedSchemeSwap) {
                                            triedSchemeSwap = true
                                            view?.loadUrl(alternative)
                                            return
                                        }

                                        loadError = "Не удалось открыть: " +
                                            (error?.description?.toString() ?: "страница недоступна") +
                                            ". Проверьте, что вы в Wi-Fi этого роутера, " +
                                            "и попробуйте другой адрес."
                                    }
                                }

                                loadUrl(AdminPanelDirectory.urlFor(currentHost))
                                webView = this
                            }
                        }
                    )
                }
            }

            authRequest?.let { handler ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { handler.cancel(); authRequest = null },
                    title = { Text("Вход в админ-панель") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Роутер запрашивает логин и пароль",
                                style = MaterialTheme.typography.bodySmall)
                            OutlinedTextField(
                                value = authLogin,
                                onValueChange = { authLogin = it },
                                label = { Text("Логин") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = authPassword,
                                onValueChange = { authPassword = it },
                                label = { Text("Пароль") },
                                singleLine = true
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            handler.proceed(authLogin.trim(), authPassword)
                            authRequest = null
                        }) { Text("Войти") }
                    },
                    dismissButton = {
                        TextButton(onClick = { handler.cancel(); authRequest = null }) { Text("Отмена") }
                    }
                )
            }
        }
    }
}

/** Проверяет, что адрес локальный (частные диапазоны и .local). */
private fun isLocalAddress(host: String?): Boolean {
    if (host.isNullOrBlank()) return false
    if (host.endsWith(".local") || host == "localhost") return true
    if (!host.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$"))) return false
    val parts = host.split(".").mapNotNull { it.toIntOrNull() }
    if (parts.size != 4) return false
    return when {
        parts[0] == 10 -> true
        parts[0] == 192 && parts[1] == 168 -> true
        parts[0] == 172 && parts[1] in 16..31 -> true
        parts[0] == 127 -> true
        parts[0] == 169 && parts[1] == 254 -> true
        else -> false
    }
}

/**
 * Пробует по очереди адреса и возвращает первый, который реально отдал ответ.
 * Шлюз проверяется первым, поэтому обычно ответ приходит с первой попытки.
 */
private fun probeHosts(hosts: List<String>): String? {
    val client = OkHttpClient.Builder()
        .connectTimeout(1500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .build()

    for (host in hosts) {
        try {
            val req = Request.Builder().url(AdminPanelDirectory.urlFor(host)).get().build()
            client.newCall(req).execute().use { resp ->
                // Любой HTTP-ответ (даже 401/403) значит, что там живёт веб-интерфейс.
                if (resp.code > 0) return host
            }
        } catch (_: ConnectException) {
            continue
        } catch (_: SocketTimeoutException) {
            continue
        } catch (_: UnknownHostException) {
            continue
        } catch (_: Exception) {
            continue
        }
    }
    return null
}
