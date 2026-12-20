package com.seed.seedping

/**
 * Logika murni config WireGuard — tanpa Android, bisa dites unit.
 *
 * Satu-satunya pemilik pengetahuan format teks config: validasi,
 * membatasi VPN hanya untuk aplikasi tertentu (split tunneling lewat
 * `IncludedApplications` format wg-quick resmi), mode semua aplikasi,
 * dan membaca Endpoint. Pola diperluas dari VpnLogic Muse Multi HP
 * v0.16.6 (satu paket -> daftar paket).
 */
object VpnLogic {

    /** Paket resmi Mobile Legends: Bang Bang (MOONTON, Play Store). */
    const val PAKET_MLBB = "com.mobile.legends"

    /** Null bila config lengkap; selain itu alasan penolakan bahasa sederhana. */
    fun validate(text: String): String? {
        val t = text.trim()
        if (t.isEmpty()) return "Config kosong."
        val iface = section(t, "Interface")
            ?: return "Tidak ada bagian [Interface]. Ini bukan config WireGuard?"
        val peer = section(t, "Peer")
            ?: return "Tidak ada bagian [Peer]. Ini bukan config WireGuard?"
        if (!hasKey(iface, "PrivateKey")) return "PrivateKey tidak ada di [Interface]."
        if (!hasKey(iface, "Address")) return "Address tidak ada di [Interface]."
        if (!hasKey(peer, "PublicKey")) return "PublicKey tidak ada di [Peer]."
        if (!hasKey(peer, "Endpoint")) return "Endpoint tidak ada di [Peer]."
        if (!hasKey(peer, "AllowedIPs")) return "AllowedIPs tidak ada di [Peer]."
        return null
    }

    /**
     * Salinan config yang VPN-nya hanya berlaku untuk [packages]:
     * baris IncludedApplications/ExcludedApplications lama dibuang, lalu
     * IncludedApplications disisipkan tepat sesudah [Interface].
     * Aplikasi lain di HP tetap memakai internet biasa (WiFi).
     */
    fun onlyApps(text: String, packages: List<String>): String {
        val bersih = buangBarisAplikasi(text)
        val out = mutableListOf<String>()
        var disisipkan = false
        for (line in bersih) {
            out.add(line)
            if (!disisipkan && line.trim().equals("[Interface]", ignoreCase = true)) {
                out.add("IncludedApplications = ${packages.joinToString(",")}")
                disisipkan = true
            }
        }
        return out.joinToString("\n")
    }

    /** Salinan config mode tes: VPN untuk semua aplikasi di HP. */
    fun allApps(text: String): String = buangBarisAplikasi(text).joinToString("\n")

    private fun buangBarisAplikasi(text: String): List<String> =
        text.lines().filterNot { line ->
            val k = line.substringBefore('=').trim()
            k.equals("IncludedApplications", ignoreCase = true) ||
                k.equals("ExcludedApplications", ignoreCase = true)
        }

    /** Nilai Endpoint pertama (server:port), untuk ditampilkan sebagai status. */
    fun endpointOf(text: String): String? {
        val peer = section(text, "Peer") ?: return null
        return peer.lines()
            .firstOrNull { it.substringBefore('=').trim().equals("Endpoint", true) }
            ?.substringAfter('=')?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    /** Isi satu bagian [Nama] sampai bagian berikutnya; null bila tidak ada. */
    private fun section(text: String, name: String): String? {
        val lines = text.lines()
        val start = lines.indexOfFirst {
            it.trim().equals("[$name]", ignoreCase = true)
        }
        if (start < 0) return null
        val body = mutableListOf<String>()
        for (i in start + 1 until lines.size) {
            val line = lines[i]
            if (line.trim().startsWith("[") && line.trim().endsWith("]")) break
            body.add(line)
        }
        return body.joinToString("\n")
    }

    private fun hasKey(sectionBody: String, key: String): Boolean =
        sectionBody.lines().any { line ->
            line.substringBefore('=').trim().equals(key, ignoreCase = true) &&
                line.substringAfter('=', "").trim().isNotEmpty()
        }
}
