package com.seed.seedping

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiLogicTest {

    @Test
    fun belumAdaConfigTombolMati() {
        val s = UiLogic.tombolBesar(VpnManager.Status.MATI, adaConfig = false, mlbbAda = true, modeTes = false)
        assertFalse(s.bisaDitekan)
        assertEquals("IMPOR CONFIG DULU", s.label)
    }

    @Test
    fun siapNyalakan() {
        val s = UiLogic.tombolBesar(VpnManager.Status.MATI, adaConfig = true, mlbbAda = true, modeTes = false)
        assertTrue(s.bisaDitekan)
        assertEquals("NYALAKAN BUAT MLBB", s.label)
    }

    @Test
    fun mlbbTidakAdaModeBiasaDiblokirModeTesBoleh() {
        val biasa = UiLogic.tombolBesar(VpnManager.Status.MATI, adaConfig = true, mlbbAda = false, modeTes = false)
        assertFalse(biasa.bisaDitekan)
        val tes = UiLogic.tombolBesar(VpnManager.Status.MATI, adaConfig = true, mlbbAda = false, modeTes = true)
        assertTrue(tes.bisaDitekan)
        assertEquals("NYALAKAN MODE TES", tes.label)
    }

    @Test
    fun menyalaJadiMatikan() {
        val s = UiLogic.tombolBesar(VpnManager.Status.TERHUBUNG, adaConfig = true, mlbbAda = true, modeTes = false)
        assertTrue(s.bisaDitekan)
        assertEquals("MATIKAN", s.label)
    }

    @Test
    fun menyambungTidakBisaDitekan() {
        val s = UiLogic.tombolBesar(VpnManager.Status.MENYAMBUNG, adaConfig = true, mlbbAda = true, modeTes = false)
        assertFalse(s.bisaDitekan)
    }

    @Test
    fun gagalBolehCobaLagi() {
        val s = UiLogic.tombolBesar(VpnManager.Status.GAGAL, adaConfig = true, mlbbAda = true, modeTes = false)
        assertTrue(s.bisaDitekan)
        assertEquals("COBA NYALAKAN LAGI", s.label)
    }
}
