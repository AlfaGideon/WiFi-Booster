package io.github.alfagideon.wifibooster.router

/**
 * Каталог роутеров: заводские (базовые) логины/пароли и «отпечатки» для определения модели.
 *
 * ВАЖНО: пароли — только ЗАВОДСКИЕ, те, что напечатаны на наклейке устройства или
 * описаны в инструкции производителя. Это не «взлом»: приложение просто показывает
 * справку и подставляет значения в форму входа в вашу же админку.
 * Если пароль когда-либо меняли — действует ваш новый пароль.
 *
 * Detection работает без root и без обращения к внешним сервисам:
 *  1. HTTP-ответ админки (Server, realm) + HTML (title, meta, пути ассетов).
 *  2. MAC-адрес шлюза из ARP-таблицы -> производитель по OUI.
 */
data class RouterModel(
    val id: String,
    val vendor: String,
    val model: String,
    val defaultLogin: String,
    val defaultPassword: String,
    val note: String = "",
    /** Маркеры в нижнем регистре: ищем в title/server/realm/html. */
    val markers: List<String> = emptyList()
)

object RouterCatalog {

    val models: List<RouterModel> = listOf(
        // --- TP-Link -------------------------------------------------------
        RouterModel("tplink-archer", "TP-Link", "Archer C50/C60/C6/C7, AX-серия",
            "admin", "admin", "На новых прошивках пароль задаётся при первом запуске",
            listOf("tp-link", "archer", "tplinkwifi", "tl-wr")),
        RouterModel("tplink-tlwr", "TP-Link", "TL-WR740N/840N/941ND/1043ND",
            "admin", "admin", "", listOf("tl-wr", "tp-link", "tl-wa")),
        RouterModel("tplink-td", "TP-Link", "TD-W8960N/8961N/8968 (ADSL)",
            "admin", "admin", "", listOf("td-w89", "tp-link")),
        RouterModel("tplink-re", "TP-Link", "RE200/RE305/RE450 (повторители)",
            "admin", "admin", "", listOf("tp-link", "range extender", "re200", "re305")),

        // --- ASUS ----------------------------------------------------------
        RouterModel("asus-rt", "ASUS", "RT-N10/N12/N56U/AC51U/AC66U/AC86U",
            "admin", "admin", "На прошивках ASUSWRT с 2018 г. пароль задаётся при настройке",
            listOf("asus", "asuswrt", "rt-n", "rt-ac", "dsl-ac", "rt-ax", "wireless router")),

        // --- Keenetic / Zyxel ----------------------------------------------
        RouterModel("keenetic", "Keenetic", "Giga (KN-1011), Air, Extra, Start, Lite",
            "admin", "1234", "Пароль по умолчанию указан на наклейке; часто admin/1234 или admin/admin",
            listOf("keenetic", "kn-10", "ndms", "my.keenetic")),
        RouterModel("zyxel", "Zyxel", "Keenetic II/III/4G, NBG-серия",
            "admin", "1234", "", listOf("zyxel", "keenetic", "nbg")),
        RouterModel("zyxel-nbg", "Zyxel", "NBG-418N/460N/6505",
            "admin", "1234", "", listOf("zyxel", "nbg-4", "nbg-6")),

        // --- MikroTik ------------------------------------------------------
        RouterModel("mikrotik", "MikroTik", "hAP/hAP ac/Groove/RB (RouterOS)",
            "admin", "(пусто)", "Логин admin, пароль пустой. WebFig: / webfig",
            listOf("mikrotik", "routeros", "webfig", "hapac", "rb-")),

        // --- OpenWrt -------------------------------------------------------
        RouterModel("openwrt", "OpenWrt / ImmortalWrt", "LuCI на любом устройстве",
            "root", "(пусто или задан при прошивке)", "Пароль пустой только сразу после установки",
            listOf("luci", "openwrt", "immortalwrt", "cgi-bin/luci")),

        // --- Xiaomi --------------------------------------------------------
        RouterModel("xiaomi", "Xiaomi / Redmi", "Mi Router 3/4/4A/AX1800/AX3000",
            "(не задан)", "Задаётся при первой настройке", "MiWiFi: miwifi.com, у 4A часто нет пароля",
            listOf("miwifi", "xiaomi", "redmi", "mi router")),

        // --- Huawei --------------------------------------------------------
        RouterModel("huawei", "Huawei", "HG8245H/HG8045, WS5200, AR-серия",
            "root", "admin", "Для ONT терминалов часто telecomadmin/admintelecom",
            listOf("huawei", "hilink", "hg8245", "ws5200", "echo life")),
        RouterModel("huawei-ont", "Huawei", "ONT HG8245H (терминалы операторов)",
            "telecomadmin", "admintelecom", "Учётка с полными правами на ONT",
            listOf("huawei", "ont", "hg8245")),

        // --- D-Link --------------------------------------------------------
        RouterModel("dlink", "D-Link", "DIR-300/615/620/825, DIR-8xx",
            "admin", "admin", "У старых DIR-300 бывает admin/(пусто)",
            listOf("d-link", "dlink", "dir-3", "dir-6", "dir-8", "dsl-2")),

        // --- Netgear -------------------------------------------------------
        RouterModel("netgear", "Netgear", "WNR/DGN/R-серия, Nighthawk",
            "admin", "password", "Часто admin/password, у части моделей admin/1234",
            listOf("netgear", "wnr", "dgn", "nighthawk", "genie")),

        // --- Tenda ---------------------------------------------------------
        RouterModel("tenda", "Tenda", "F3/W311R/N301/AC6/AC10",
            "(не задан)", "Задаётся при настройке", "У части моделей admin/admin",
            listOf("tenda", "tenda_", "f3", "w311r")),

        // --- Mercusys ------------------------------------------------------
        RouterModel("mercusys", "Mercusys", "MW300R/MW325R/MR30 (дочка TP-Link)",
            "admin", "admin", "", listOf("mercusys", "mw300", "mw325", "mr30")),

        // --- Sagemcom / Sercomm / Eltex (операторские) ----------------------
        RouterModel("sagemcom", "Sagemcom", "F@st 1744/2804/3504 (Ростелеком, МТС)",
            "admin", "admin", "Иногда логин — admin, пароль с наклейки",
            listOf("sagemcom", "fast 17", "fast 28", "fast 35")),
        RouterModel("sercomm", "Sercomm", "S1010, RV6699 (операторские)",
            "admin", "admin", "", listOf("sercomm", "s1010", "rv6699")),
        RouterModel("eltex", "Eltex", "NTU-RG-1402G-W, WEP-2ac",
            "admin", "admin", "", listOf("eltex", "ntu-rg", "wep-2")),

        // --- Прочие распространённые ---------------------------------------
        RouterModel("upvel", "Upvel", "UR-3xx/UR-8xx",
            "admin", "admin", "", listOf("upvel")),
        RouterModel("totolink", "TOTOLINK", "N150RT/N300RT/A800R",
            "admin", "admin", "", listOf("totolink")),
        RouterModel("linksys", "Linksys", "E-series, WRT, Velop",
            "admin", "admin", "Новые модели — пароль задаётся при настройке",
            listOf("linksys", "velop", "wrt54")),
        RouterModel("ubiquiti", "Ubiquiti", "UniFi, EdgeRouter, AirOS",
            "ubnt", "ubnt", "UniFi — свой контроллер, не веб-админка роутера",
            listOf("ubiquiti", "ubnt", "unifi", "airos")),
        RouterModel("routerboard-generic", "Прочие", "Любой неизвестный роутер",
            "admin", "admin", "Попробуйте admin/admin, admin/password, admin/1234",
            emptyList())
    )

    /** Модели, сгруппированные по производителю — для свёрнутого списка в UI. */
    fun grouped(): List<Pair<String, List<RouterModel>>> =
        models.groupBy { it.vendor }.map { (vendor, list) -> vendor to list }

    /**
     * Определяет модель по данным, полученным из админки.
     * @param haystack уже приведённая к нижнему регистру строка (title + server + realm + html)
     */
    fun detect(haystack: String): Detection? {
        if (haystack.isBlank()) return null

        val scored = models
            .filter { it.markers.isNotEmpty() }
            .map { model ->
                val hits = model.markers.count { haystack.contains(it) }
                model to hits
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }

        val best = scored.firstOrNull() ?: return null
        return Detection(
            model = best.first,
            confidence = when (best.second) {
                0 -> 0
                1 -> 55
                2 -> 75
                else -> 90
            }
        )
    }

    /** Уточнение производителя по MAC-адресу шлюза (OUI). */
    fun vendorByMac(mac: String?): RouterModel? {
        val vendor = vendorName(mac) ?: return null
        return models.firstOrNull {
            it.vendor.contains(vendor, ignoreCase = true) || vendor.contains(it.vendor, ignoreCase = true)
        }
    }

    /** Название производителя по первым трём байтам MAC. */
    fun vendorName(mac: String?): String? {
        if (mac.isNullOrBlank()) return null
        val clean = mac.trim().uppercase().replace('-', ':')
        val oui = clean.split(":").take(3).joinToString(":")
        if (oui.count { it == ':' } != 2) return null
        return OuiTable[oui]
    }

    data class Detection(
        val model: RouterModel,
        /** 0..100, насколько уверены. */
        val confidence: Int
    )

    /**
     * Небольшая таблица OUI самых распространённых производителей роутеров.
     * Расширять можно свободно — это просто справка для определения вендора.
     */
    private val OuiTable: Map<String, String> = mapOf(
        "50:C7:BF" to "TP-Link", "F4:F2:6D" to "TP-Link", "A0:F3:C1" to "TP-Link",
        "C0:4A:00" to "TP-Link", "9C:A6:15" to "TP-Link", "1C:3B:F3" to "TP-Link",
        "AC:84:C6" to "TP-Link", "60:32:B1" to "TP-Link", "98:DA:C4" to "TP-Link",
        "00:1E:58" to "D-Link", "00:24:01" to "D-Link", "B8:A3:86" to "D-Link",
        "28:10:7B" to "D-Link", "C4:A8:1D" to "D-Link", "FC:75:16" to "D-Link",
        "2C:56:DC" to "ASUS", "AC:9E:17" to "ASUS", "00:1B:FC" to "ASUS",
        "1C:87:2C" to "ASUS", "38:D5:47" to "ASUS", "04:D4:C4" to "ASUS",
        "54:AF:97" to "Zyxel", "5C:F4:AB" to "Zyxel", "00:1F:1F" to "Zyxel",
        "00:0C:42" to "MikroTik", "2C:C8:1B" to "MikroTik", "48:8F:5A" to "MikroTik",
        "E4:95:6E" to "MikroTik", "74:4D:28" to "MikroTik", "DC:2C:6E" to "MikroTik",
        "24:0A:64" to "Huawei", "48:46:FB" to "Huawei", "70:72:3C" to "Huawei",
        "E0:19:1D" to "Huawei", "00:E0:FC" to "Huawei", "C8:94:BB" to "Huawei",
        "64:64:9B" to "Xiaomi", "50:8F:4C" to "Xiaomi", "78:11:DC" to "Xiaomi",
        "F0:B4:29" to "Xiaomi", "28:D1:27" to "Xiaomi", "34:CE:00" to "Xiaomi",
        "C8:3A:35" to "Tenda", "50:2B:73" to "Tenda", "00:B0:0C" to "Tenda",
        "C0:3F:0E" to "Netgear", "A0:40:A0" to "Netgear", "20:E5:2A" to "Netgear",
        "44:94:FC" to "Netgear", "00:14:6C" to "Netgear", "E0:46:9A" to "Netgear",
        "38:94:ED" to "Netgear", "7C:8B:CA" to "Netgear",
        "00:0F:66" to "Sagemcom", "34:DB:FD" to "Sagemcom", "7C:03:4C" to "Sagemcom",
        "00:1D:BA" to "Sercomm", "44:32:2A" to "Sercomm", "AC:DB:DA" to "Sercomm",
        "00:1F:9F" to "Eltex", "E8:93:09" to "Eltex",
        "00:1C:DF" to "Belkin", "00:22:6B" to "Cisco", "00:1A:70" to "Cisco",
        "00:18:39" to "Cisco", "F8:1A:67" to "TOTOLINK", "00:0C:43" to "Mercusys",
        "00:1E:AB" to "Upvel", "04:18:D6" to "Ubiquiti", "24:5A:4C" to "Ubiquiti"
    )
}
