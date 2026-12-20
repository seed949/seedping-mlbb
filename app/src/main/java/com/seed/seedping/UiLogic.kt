package com.seed.seedping

/**
 * Logika murni tombol besar — tanpa Android, bisa dites unit.
 * Satu-satunya pemilik aturan label + bisa-tidaknya tombol ditekan,
 * supaya MainActivity hanya menggambar (pelajaran dialog v0.16.6:
 * aturan tampilan yang tidak dites bisa lolos sebagai bug).
 */
object UiLogic {

    data class Tombol(val label: String, val bisaDitekan: Boolean)

    fun tombolBesar(
        status: VpnManager.Status,
        adaConfig: Boolean,
        mlbbAda: Boolean,
        modeTes: Boolean,
    ): Tombol = when (status) {
        VpnManager.Status.TERHUBUNG -> Tombol("MATIKAN", true)
        VpnManager.Status.MENYAMBUNG -> Tombol("MENYAMBUNG...", false)
        VpnManager.Status.MATI, VpnManager.Status.GAGAL -> when {
            !adaConfig -> Tombol("IMPOR CONFIG DULU", false)
            !mlbbAda && !modeTes -> Tombol("MLBB TIDAK TERDETEKSI", false)
            status == VpnManager.Status.GAGAL -> Tombol("COBA NYALAKAN LAGI", true)
            modeTes -> Tombol("NYALAKAN MODE TES", true)
            else -> Tombol("NYALAKAN BUAT MLBB", true)
        }
    }
}
