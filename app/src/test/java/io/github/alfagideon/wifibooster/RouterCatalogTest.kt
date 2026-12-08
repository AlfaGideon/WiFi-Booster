package io.github.alfagideon.wifibooster

import io.github.alfagideon.wifibooster.router.RouterCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterCatalogTest {

    @Test
    fun `finds tp-link by admin page markers`() {
        val d = RouterCatalog.detect("<title>TP-LINK Wireless Router Archer C6</title>".lowercase())
        assertNotNull(d)
        assertEquals("TP-Link", d!!.model.vendor)
    }

    @Test
    fun `finds asus`() {
        val d = RouterCatalog.detect("asuswrt rt-ac66u wireless router login".lowercase())
        assertNotNull(d)
        assertEquals("ASUS", d!!.model.vendor)
    }

    @Test
    fun `finds openwrt luci`() {
        val d = RouterCatalog.detect("luci - openwrt configuration /luci-static/".lowercase())
        assertNotNull(d)
        assertEquals("OpenWrt / ImmortalWrt", d!!.model.vendor)
    }

    @Test
    fun `finds mikrotik webfig`() {
        val d = RouterCatalog.detect("mikrotik routeros webfig".lowercase())
        assertNotNull(d)
        assertEquals("MikroTik", d!!.model.vendor)
    }

    @Test
    fun `unknown haystack returns null`() {
        assertEquals(null, RouterCatalog.detect("какой-то непонятный текст"))
    }

    @Test
    fun `mac vendor detection`() {
        assertEquals("TP-Link", RouterCatalog.vendorName("50:C7:BF:11:22:33"))
        assertEquals("ASUS", RouterCatalog.vendorName("2c:56:dc:aa:bb:cc"))
        assertEquals(null, RouterCatalog.vendorName("zz:zz:zz:zz:zz:zz"))
    }

    @Test
    fun `every vendor group is non-empty and has defaults`() {
        val groups = RouterCatalog.grouped()
        assertTrue(groups.isNotEmpty())
        groups.forEach { (vendor, models) ->
            assertTrue("пустая группа $vendor", models.isNotEmpty())
            models.forEach {
                assertTrue("нет логина у ${it.model}", it.defaultLogin.isNotBlank())
                assertTrue("нет пароля у ${it.model}", it.defaultPassword.isNotBlank())
            }
        }
    }
}
