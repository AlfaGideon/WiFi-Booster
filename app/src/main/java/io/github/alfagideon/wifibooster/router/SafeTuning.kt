package io.github.alfagideon.wifibooster.router

/**
 * «Безопасные ускорения» — то, что реально помогает и не требует прошивки.
 *
 * Ключевая мысль, которую важно донести до пользователя в UI:
 * приложение НЕ может «выдать больше скорости, чем даёт тариф/оператор».
 * Что реально можно сделать и что делает этот модуль:
 *
 *  1. Выбрать самый свободный канал и ширину канала (ChannelAdvisor).
 *  2. Поднять PHY-режим (Wi-Fi 5/Wi-Fi 6) и отключить устаревшие 802.11b/g.
 *  3. Убрать «узкое место» на 2.4 ГГц, уведя тяжёлые устройства на 5 ГГц.
 *  4. DNS-over-HTTPS на уровне устройства (не роутера) — быстрый резолв и меньше «тупняка».
 *  5. Правильный MTU / отключение legacy-функций (WMM обязателен для 11n/ac).
 *
 * Всё это применяется либо в родной админке (мы ведём пользователя по шагам),
 * либо через официальный API роутера — и всегда с бэкапом текущих значений.
 */
data class TuningStep(
    val title: String,
    val detail: String,
    val risk: Risk,
    val automatic: Boolean
) {
    enum class Risk { NONE, LOW, MEDIUM }
}

object SafeTuning {

    fun plan(band: String, recommendedChannel: Int, width: Int): List<TuningStep> = listOf(
        TuningStep(
            title = "Канал $recommendedChannel ($band), ширина $width МГц",
            detail = "Наименее загруженный канал по результатам сканирования соседних сетей. " +
                "Меняется в разделе Wireless → Channel админ-панели.",
            risk = TuningStep.Risk.NONE,
            automatic = true
        ),
        TuningStep(
            title = "Включить WMM (Wi-Fi Multimedia)",
            detail = "Без WMM не работают скорости 802.11n/ac/ax выше 54 Мбит/с. " +
                "Обычно включён — проверьте, что не выключен.",
            risk = TuningStep.Risk.NONE,
            automatic = true
        ),
        TuningStep(
            title = "Отключить legacy 802.11b/g",
            detail = "Режим «b/g/n mixed» заставляет роутер тратить эфирное время на медленные кадры. " +
                "Оставьте «n/ac/ax only», если нет старых устройств.",
            risk = TuningStep.Risk.LOW,
            automatic = true
        ),
        TuningStep(
            title = "Ширина канала: 20 МГц на 2.4 ГГц, 80 МГц на 5 ГГц",
            detail = "40 МГц на 2.4 ГГц в многоквартирном доме чаще вредит: ловит соседние сети. " +
                "На 5 ГГц 80 МГц — оптимум по скорости и стабильности.",
            risk = TuningStep.Risk.LOW,
            automatic = true
        ),
        TuningStep(
            title = "Разнести устройства по диапазонам",
            detail = "ТВ/консоли/ноутбуки — на 5 ГГц, умный дом и телефоны «фоном» — на 2.4 ГГц. " +
                "Это освобождает эфир и снижает лаги.",
            risk = TuningStep.Risk.NONE,
            automatic = false
        ),
        TuningStep(
            title = "DNS-over-HTTPS на устройстве",
            detail = "Ускоряет открытие сайтов и защищает DNS-запросы. Делается в самом Android " +
                "(Настройки → Сеть → Частный DNS), роутер не трогаем.",
            risk = TuningStep.Risk.NONE,
            automatic = false
        )
    )
}
