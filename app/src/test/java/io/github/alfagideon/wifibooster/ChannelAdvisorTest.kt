package io.github.alfagideon.wifibooster

import io.github.alfagideon.wifibooster.wifi.ChannelAdvisor
import io.github.alfagideon.wifibooster.wifi.ChannelAdvisor.Neighbor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelAdvisorTest {

    @Test
    fun `frequency to channel conversion`() {
        assertEquals(1, ChannelAdvisor.frequencyToChannel(2412))
        assertEquals(6, ChannelAdvisor.frequencyToChannel(2437))
        assertEquals(11, ChannelAdvisor.frequencyToChannel(2462))
        assertEquals(36, ChannelAdvisor.frequencyToChannel(5180))
        assertEquals(149, ChannelAdvisor.frequencyToChannel(5745))
    }

    @Test
    fun `band detection`() {
        assertEquals(ChannelAdvisor.BAND_24, ChannelAdvisor.bandOf(2412))
        assertEquals(ChannelAdvisor.BAND_5, ChannelAdvisor.bandOf(5180))
        assertEquals(null, ChannelAdvisor.bandOf(900))
    }

    @Test
    fun `empty air picks preferred channel`() {
        val rec = ChannelAdvisor.recommend(ChannelAdvisor.BAND_24, emptyList())
        assertTrue(rec.channel in ChannelAdvisor.PREFERRED_24)
    }

    @Test
    fun `busy channel 1 gets avoided`() {
        val neighbors = (0 until 6).map {
            Neighbor("neighbor$it", "aa:bb:cc:dd:ee:0$it", 2412, -50)
        }
        val rec = ChannelAdvisor.recommend(ChannelAdvisor.BAND_24, neighbors)
        assertTrue("Рекомендация не должна быть каналом 1", rec.channel != 1)
    }

    @Test
    fun `5GHz recommendation avoids DFS busy channel`() {
        val neighbors = listOf(Neighbor("n", "aa", 5180, -40), Neighbor("n2", "bb", 5180, -45))
        val rec = ChannelAdvisor.recommend(ChannelAdvisor.BAND_5, neighbors)
        assertTrue(rec.channel != 36)
        assertTrue(rec.channel in ChannelAdvisor.CHANNELS_5)
    }
}
