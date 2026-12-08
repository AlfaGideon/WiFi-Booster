package io.github.alfagideon.wifibooster.router

/**
 * Адреса админ-панели роутера.
 *
 * Главное правило: админка открывается по РЕАЛЬНОМУ шлюзу текущего Wi-Fi-подключения
 * (то, что печатает `ip route` — обычно 192.168.0.1 или 192.168.1.1).
 * Брендовые имена (tplinkwifi.net, router.asus.com) намеренно не используются —
 * они часто не резолвятся и уводят не туда.
 */
object AdminPanelDirectory {

    /** Стандартные адреса, которые просто перебираем, если шлюз определить не удалось. */
    val FALLBACK_HOSTS = listOf(
        "192.168.0.1",
        "192.168.1.1",
        "192.168.1.254",
        "192.168.0.254",
        "192.168.8.1",
        "192.168.31.1",
        "192.168.10.1",
        "192.168.2.1",
        "10.0.0.1",
        "10.0.0.138"
    )

    /** Какие адреса предлагать пользователю: сначала шлюз, затем типовые. */
    fun hosts(gateway: String?, customGateway: String? = null): List<String> = buildList {
        listOfNotNull(customGateway, gateway)
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "0.0.0.0" }
            .forEach { if (!contains(it)) add(it) }

        FALLBACK_HOSTS.forEach { if (!contains(it)) add(it) }
    }

    fun urlFor(host: String): String {
        val normalised = host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .trimEnd('/')
        return "http://$normalised/"
    }
}
