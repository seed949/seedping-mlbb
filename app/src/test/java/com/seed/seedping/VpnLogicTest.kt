package com.seed.seedping

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnLogicTest {

    private val config = """
        [Interface]
        PrivateKey = abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQ=
        Address = 10.2.0.2/32
        DNS = 10.2.0.1

        [Peer]
        PublicKey = abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQ=
        AllowedIPs = 0.0.0.0/0, ::/0
        Endpoint = nl-free-01.protonvpn.net:51820
    """.trimIndent()

    @Test
    fun configLengkapLolos() {
        assertNull(VpnLogic.validate(config))
    }

    @Test
    fun configKosongDitolak() {
        assertNotNull(VpnLogic.validate("  "))
    }

    @Test
    fun tanpaPeerDitolak() {
        assertNotNull(VpnLogic.validate("[Interface]\nPrivateKey = x\nAddress = 10.0.0.2/32"))
    }

    @Test
    fun hanyaMlbbMenyisipkanPaket() {
        val hasil = VpnLogic.onlyApps(config, listOf(VpnLogic.PAKET_MLBB, "com.seed.seedping"))
        assertTrue(hasil.contains("IncludedApplications = com.mobile.legends,com.seed.seedping"))
        // Isi lain tidak berubah.
        assertTrue(hasil.contains("Endpoint = nl-free-01.protonvpn.net:51820"))
        assertTrue(hasil.contains("PrivateKey ="))
    }

    @Test
    fun barisIncludedLamaDiganti() {
        val lama = config.replace(
            "DNS = 10.2.0.1",
            "DNS = 10.2.0.1\nIncludedApplications = com.contoh.lama\nExcludedApplications = com.contoh.buang",
        )
        val hasil = VpnLogic.onlyApps(lama, listOf(VpnLogic.PAKET_MLBB))
        assertTrue(!hasil.contains("com.contoh.lama"))
        assertTrue(!hasil.contains("com.contoh.buang"))
        assertEquals(1, hasil.lines().count { it.startsWith("IncludedApplications") })
    }

    @Test
    fun modeSemuaAplikasiMembuangIncluded() {
        val hasil = VpnLogic.allApps(
            VpnLogic.onlyApps(config, listOf(VpnLogic.PAKET_MLBB)),
        )
        assertTrue(!hasil.contains("IncludedApplications"))
        assertTrue(hasil.contains("[Peer]"))
    }

    @Test
    fun endpointTerbaca() {
        assertEquals("nl-free-01.protonvpn.net:51820", VpnLogic.endpointOf(config))
    }
}
