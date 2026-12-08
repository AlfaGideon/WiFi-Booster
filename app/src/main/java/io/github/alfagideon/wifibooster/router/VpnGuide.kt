package io.github.alfagideon.wifibooster.router

/**
 * VPN «через роутер» — как это сделать, не ломая систему роутера.
 *
 * Приложение не может само «включить VPN в роутере», если в прошивке нет
 * официальной поддержки: это потребовало бы перепрошивки/установки пакетов,
 * что противоречит требованию «не сносить систему». Поэтому мы:
 *  - определяем, поддерживает ли роутер VPN-клиент штатно (OpenWrt, Keenetic,
 *    MikroTik, ASUS, некоторые TP-Link/GL.iNet);
 *  - ведём по шагам для каждого семейства;
 *  - для неподдерживаемых предлагаем безопасные обходные пути.
 */
data class VpnOption(
    val title: String,
    val routerSupport: String,
    val steps: List<String>,
    val risk: String
)

object VpnGuide {

    fun options(routerKind: RouterKind): List<VpnOption> = buildList {
        add(
            VpnOption(
                title = "Штатный VPN-клиент роутера (WireGuard / OpenVPN)",
                routerSupport = when (routerKind) {
                    RouterKind.OPENWRT -> "Да — пакеты wireguard-tools / openvpn-openssl"
                    RouterKind.KEENETIC, RouterKind.ZYXEL -> "Да — «Интернет-центр» → VPN-клиент"
                    RouterKind.MIKROTIK -> "Да — /interface wireguard, /ppp"
                    RouterKind.ASUS -> "Да — VPN Client (прошивка AsusWRT)"
                    else -> "Возможно — проверьте раздел VPN в админ-панели"
                },
                steps = listOf(
                    "Откройте админ-панель роутера (кнопка ниже) и найдите раздел VPN.",
                    "Импортируйте конфиг WireGuard (.conf) от вашего провайдера VPN.",
                    "Включите клиент и добавьте политику маршрутизации: «весь трафик» или «только список устройств».",
                    "Проверьте: на телефоне отключите VPN-приложение — скорость и IP должны остаться «через роутер»."
                ),
                risk = "Низкий: используется штатная функция, прошивка не меняется"
            )
        )

        add(
            VpnOption(
                title = "Отдельный мини-роутер с VPN (GL.iNet и подобные)",
                routerSupport = "Не зависит от основного роутера",
                steps = listOf(
                    "Оставьте основной роутер как есть — ничего не настраиваем.",
                    "Подключите VPN-роутер в LAN основного роутера.",
                    "Настройте VPN на мини-роутере, к нему подключайте нужные устройства (или весь дом — через режим шлюза)."
                ),
                risk = "Нулевой для основного роутера"
            )
        )

        add(
            VpnOption(
                title = "OpenWrt поверх — только если роутер в списке поддерживаемых",
                routerSupport = "Требует проверки модели на openwrt.org/toh",
                steps = listOf(
                    "Проверьте точную модель и ревизию роутера на openwrt.org/toh.",
                    "Сделайте бэкап заводской прошивки и настроек (обязательно!).",
                    "Прошивайте только при наличии recovery-режима (TFTP/веб-recovery)."
                ),
                risk = "Высокий: возможна потеря штатной прошивки. Не делайте без бэкапа"
            )
        )
    }
}
