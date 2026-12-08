package io.github.alfagideon.wifibooster.router

/**
 * Известные админ-панели и их «безопасные» точки входа.
 *
 * ВАЖНО (принцип «не сломать роутер»):
 *  - приложение НЕ прошивает и НЕ патчит прошивку;
 *  - не отправляет запросы на перезагрузку/сброс;
 *  - работает только с теми ручками, что официально отдаёт Web-интерфейс
 *    (или которые пользователь включил сам), и всегда через обычный HTTP(S)
 *    к локальному шлюзу — то есть ровно то, что сделал бы браузер.
 */
enum class RouterKind(val title: String, val hint: String) {
    UNKNOWN("Другой роутер", "Откроем админ-панель по текущему шлюзу"),
    TP_LINK("TP-Link", "tplinkwifi.net"),
    ASUS("ASUS", "router.asus.com"),
    MIKROTIK("MikroTik", "RouterOS WebFig"),
    KEENETIC("Keenetic", "my.keenetic.net"),
    XIAOMI("Xiaomi / MiWiFi", "miwifi.com"),
    OPENWRT("OpenWrt / ImmortalWrt", "LuCI"),
    HUAWEI("Huawei", "192.168.8.1"),
    ZYXEL("Zyxel Keenetic", "192.168.1.1")
}

data class AdminEndpoint(
    val kind: RouterKind,
    val url: String,
    val canSpeedUpViaApi: Boolean,
    val notes: String
)

object AdminPanelDirectory {

    /** Кандидаты для открытия веб-админки: сначала шлюз, затем известные брендовые имена. */
    fun candidates(gateway: String?): List<AdminEndpoint> = buildList {
        if (gateway != null && gateway != "0.0.0.0") {
            add(AdminEndpoint(RouterKind.UNKNOWN, "http://$gateway/", false,
                "Стандартная админ-панель по адресу шлюза"))
        }
        add(AdminEndpoint(RouterKind.ASUS, "http://router.asus.com/", false, "ASUSWRT"))
        add(AdminEndpoint(RouterKind.TP_LINK, "http://tplinkwifi.net/", false, "TP-Link"))
        add(AdminEndpoint(RouterKind.XIAOMI, "http://miwifi.com/", false, "MiWiFi"))
        add(AdminEndpoint(RouterKind.OPENWRT, "http://192.168.1.1/cgi-bin/luci/", true,
            "LuCI: полный API (ubus/rpc) — позволяет управлять радио и VPN честно"))
        add(AdminEndpoint(RouterKind.HUAWEI, "http://192.168.8.1/", false, "Huawei HiLink"))
        add(AdminEndpoint(RouterKind.MIKROTIK, "http://192.168.88.1/webfig/", true,
            "RouterOS WebFig: есть REST API, аккуратно, без изменения firewall по умолчанию"))
    }
}
