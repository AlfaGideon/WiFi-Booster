package io.github.alfagideon.wifibooster.wifi

import kotlin.math.abs

/**
 * Чистая логика подбора канала — без Android-зависимостей, покрыта unit-тестами.
 *
 * Идея: для каждого кандидата считаем "цену" по перекрывающимся каналам
 * (ширина 2.4 ГГц = 20 МГц, перекрытие ±4 канала; 5 ГГц берём без перекрытий),
 * взвешивая её силой сигнала чужой сети. Чем ниже цена — тем чище канал.
 */
object ChannelAdvisor {

    const val BAND_24 = "2.4 GHz"
    const val BAND_5 = "5 GHz"

    val CHANNELS_24 = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13)
    val CHANNELS_5 = listOf(
        36, 40, 44, 48, 52, 56, 60, 64,
        100, 104, 108, 112, 116, 120, 124, 128,
        132, 136, 140, 144,
        149, 153, 157, 161, 165
    )

    /** Каналы, которые реально стоит предлагать на 2.4 ГГц: 1/6/11 (и 13 как региональный). */
    val PREFERRED_24 = listOf(1, 6, 11, 13)

    data class Neighbor(
        val ssid: String,
        val bssid: String,
        val frequencyMhz: Int,
        val rssiDbm: Int
    )

    data class Recommendation(
        val band: String,
        val channel: Int,
        val widthMhz: Int,
        val score: Double,
        val competitors: Int,
        val alternatives: List<Int>,
        val explanation: String
    )

    fun frequencyToChannel(freqMhz: Int): Int = when {
        freqMhz == 2484 -> 14
        freqMhz in 2407..2472 -> (freqMhz - 2407) / 5
        freqMhz in 5000..5925 -> {
            val c = (freqMhz - 5000) / 5
            if (c in 36..177) c else 0
        }
        else -> 0
    }

    fun bandOf(frequencyMhz: Int): String? = when {
        frequencyMhz in 2400..2500 -> BAND_24
        frequencyMhz in 4900..5925 -> BAND_5
        else -> null
    }

    /**
     * Подбирает лучший канал для указанного диапазона.
     * @param neighbors соседние сети (свою сеть тоже можно передать — она тоже занимает канал)
     */
    fun recommend(band: String, neighbors: List<Neighbor>): Recommendation {
        val candidates = if (band == BAND_24) CHANNELS_24 else CHANNELS_5
        val usable = if (band == BAND_24) PREFERRED_24 else CHANNELS_5
        val inBand = neighbors.filter { bandOf(it.frequencyMhz) == band }

        val scored = candidates.map { ch ->
            val competitors = inBand.filter { overlaps(band, ch, frequencyToChannel(it.frequencyMhz)) }

            // Сила сигнала: -40 dBm => ~1.0, -90 dBm => ~0.05
            val cost = competitors.sumOf { n ->
                val strength = ((n.rssiDbm + 90) / 50.0).coerceIn(0.05, 1.0)
                strength * strength * 10.0
            } + penalty(band, ch)

            Triple(ch, cost, competitors.size)
        }

        val bestOverall = scored.minByOrNull { it.second }!!
        val bestUsable = scored.filter { usable.contains(it.first) }.minByOrNull { it.second }!!

        // На 2.4 ГГц предпочитаем 1/6/11, если разница невелика: у них меньше
        // внеполосной интерференции, чем у «промежуточных» каналов.
        val chosen = if (band == BAND_24 && bestOverall.second + 8.0 < bestUsable.second) {
            bestOverall
        } else {
            bestUsable
        }

        val alternatives = scored
            .filter { it.first != chosen.first }
            .sortedBy { it.second }
            .take(3)
            .map { it.first }

        val width = if (band == BAND_5) 80 else 20

        val explanation = buildString {
            append(
                if (chosen.third == 0) "Канал свободен"
                else "Соседних сетей на канале: ${chosen.third}"
            )
            if (usable.contains(chosen.first)) append(", непересекающийся набор")
            append(". Ширина $width МГц.")
        }

        return Recommendation(
            band = band,
            channel = chosen.first,
            widthMhz = width,
            score = chosen.second,
            competitors = chosen.third,
            alternatives = alternatives,
            explanation = explanation
        )
    }

    private fun penalty(band: String, channel: Int): Double = when {
        band == BAND_5 && channel in 52..64 -> 2.0   // DFS (радары/погода)
        band == BAND_5 && channel in 100..144 -> 1.0 // DFS
        channel == 13 -> 0.5                         // не во всех регионах
        else -> 0.0
    }

    /** Перекрытие каналов: на 2.4 ГГц 20 МГц канал занимает ±4; на 5 ГГц считаем по сетке 20 МГц. */
    fun overlaps(band: String, a: Int, b: Int): Boolean =
        if (band == BAND_24) abs(a - b) < 5 else a == b
}
