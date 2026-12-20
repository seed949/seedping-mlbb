package com.seed.seedping

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.BufferedReader
import java.io.File
import java.io.StringReader
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * VPN WireGuard khusus MLBB (perintah Seed 20 Des 2026).
 *
 * Satu pintu untuk UI: impor/hapus config, nyalakan, matikan, status.
 * Config milik Seed sendiri (Proton gratis, diimpor Seed), tersimpan
 * terenkripsi AES-GCM dengan kunci Android Keystore. Tidak ada
 * server/config bawaan di APK, tidak ada layanan yang didaftarkan.
 *
 * Mode biasa: VPN hanya untuk MLBB + aplikasi ini sendiri
 * (IncludedApplications), aplikasi lain tetap WiFi biasa.
 * Mode tes: VPN untuk semua aplikasi, buat verifikasi config/IP.
 */
object VpnManager {

    enum class Status { MATI, MENYAMBUNG, TERHUBUNG, GAGAL }

    @Volatile
    var status: Status = Status.MATI
        private set

    /** Pesan kegagalan terakhir, bahasa sederhana; null bila tidak ada. */
    @Volatile
    var lastError: String? = null
        private set

    private var backend: GoBackend? = null

    private val tunnel = object : Tunnel {
        override fun getName(): String = "seedping"
        override fun onStateChange(newState: Tunnel.State) {
            status = when (newState) {
                Tunnel.State.UP -> Status.TERHUBUNG
                Tunnel.State.DOWN -> Status.MATI
                Tunnel.State.TOGGLE -> status
            }
        }
    }

    // ---------- config tersimpan (terenkripsi) ----------

    private const val FILE = "vpn_wireguard.enc"
    private const val KEY_ALIAS = "seedping_vpn_key"

    fun hasConfig(context: Context): Boolean = loadConfig(context) != null

    fun endpoint(context: Context): String? =
        loadConfig(context)?.let { VpnLogic.endpointOf(it) }

    /** Simpan config sesudah lolos validasi; kembalikan alasan bila ditolak. */
    fun saveConfig(context: Context, text: String): String? {
        VpnLogic.validate(text)?.let { return it }
        // Pastikan library WireGuard juga bisa membacanya sebelum disimpan,
        // supaya config rusak ketahuan saat impor, bukan saat menyalakan.
        try {
            parse(context, text, modeTes = false)
        } catch (e: Exception) {
            return "Config ditolak WireGuard: ${e.message ?: "format tidak dikenal"}"
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val stored = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(
                cipher.doFinal(text.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP,
            )
        val f = File(context.filesDir, FILE)
        val tmp = File(context.filesDir, "$FILE.tmp")
        tmp.writeText(stored)
        tmp.renameTo(f)
        return null
    }

    fun deleteConfig(context: Context) {
        try {
            File(context.filesDir, FILE).delete()
        } catch (e: Exception) {
            // Menghapus yang sudah tidak ada bukan kegagalan untuk Seed.
        }
    }

    private fun loadConfig(context: Context): String? {
        val f = File(context.filesDir, FILE)
        if (!f.exists()) return null
        return try {
            val parts = f.readText().trim().split(":", limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val body = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(body), Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let {
            return it.secretKey
        }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return gen.generateKey()
    }

    // ---------- nyala / mati ----------

    private fun parse(context: Context, text: String, modeTes: Boolean): Config {
        val siap = if (modeTes) {
            VpnLogic.allApps(text)
        } else {
            VpnLogic.onlyApps(text, listOf(VpnLogic.PAKET_MLBB, context.packageName))
        }
        return Config.parse(BufferedReader(StringReader(siap)))
    }

    /**
     * Nyalakan VPN. Pemanggil wajib memastikan izin sistem sudah diberikan
     * (VpnService.prepare == null) sebelum memanggil ini.
     */
    fun start(context: Context, modeTes: Boolean) {
        val appContext = context.applicationContext
        val text = loadConfig(appContext)
        if (text == null) {
            lastError = "Belum ada config VPN. Impor dulu file .conf-nya."
            status = Status.GAGAL
            return
        }
        lastError = null
        status = Status.MENYAMBUNG
        Thread {
            try {
                val be = backend ?: GoBackend(appContext).also { backend = it }
                be.setState(tunnel, Tunnel.State.UP, parse(appContext, text, modeTes))
                status = Status.TERHUBUNG
            } catch (e: Exception) {
                lastError = "VPN gagal menyala: ${e.message ?: e.javaClass.simpleName}"
                status = Status.GAGAL
            }
        }.start()
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        Thread {
            try {
                backend?.setState(tunnel, Tunnel.State.DOWN, null)
            } catch (e: Exception) {
                // Mematikan yang sudah mati bukan kegagalan untuk Seed.
            }
            status = Status.MATI
        }.start()
    }
}
