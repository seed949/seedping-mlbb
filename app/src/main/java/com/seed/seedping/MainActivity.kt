package com.seed.seedping

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.VpnService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * Satu layar SeedPing MLBB: status, tombol besar nyala/mati, impor
 * config, panduan Proton. Aturan tombol ada di UiLogic (dites unit);
 * activity ini hanya menggambar dan meneruskan ketukan.
 */
class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var serverView: TextView
    private lateinit var bigButton: Button
    private lateinit var modeTesSwitch: Switch
    private val handler = Handler(Looper.getMainLooper())
    private var modeTesDiminta = false

    private val pink = Color.parseColor("#F48FB1")
    private val pinkGelap = Color.parseColor("#D81B60")
    private val latar = Color.parseColor("#FFF0F5")
    private val teks = Color.parseColor("#4A1028")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(32), dp(24), dp(32))
            setBackgroundColor(latar)
        }

        root.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_biji)
            layoutParams = LinearLayout.LayoutParams(dp(84), dp(84)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
        })

        root.addView(judul("SeedPing MLBB", 28f))
        root.addView(judul("Jalur khusus MLBB lewat Proton gratis.\nAplikasi lain tetap WiFi biasa.", 15f))

        statusView = judul("", 20f).apply { setPadding(0, dp(20), 0, 0) }
        root.addView(statusView)
        serverView = judul("", 14f)
        root.addView(serverView)

        bigButton = Button(this).apply {
            textSize = 20f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(84),
            ).apply { topMargin = dp(20) }
            setOnClickListener { tombolBesarDitekan() }
        }
        root.addView(bigButton)

        root.addView(tombolKecil("Buka MLBB") { bukaMlbb() })

        root.addView(judul("Config Proton", 18f).apply { setPadding(0, dp(24), 0, 0) })
        root.addView(tombolKecil("Impor file config (.conf)") { imporFile() })
        root.addView(tombolKecil("Tempel teks config") { tempelConfig() })
        root.addView(tombolKecil("Hapus config") { hapusConfig() })

        modeTesSwitch = Switch(this).apply {
            text = "Mode tes: VPN untuk semua aplikasi\n(buat cek config/IP, matikan lagi sesudahnya)"
            textSize = 15f
            setTextColor(teks)
            setPadding(0, dp(20), 0, 0)
            setOnCheckedChangeListener { _, _ -> segarkan() }
        }
        root.addView(modeTesSwitch)

        root.addView(
            judul(
                "Cara ambil config Proton gratis:\n" +
                    "1. Daftar Proton VPN gratis sendiri.\n" +
                    "2. Buka Downloads, pilih WireGuard configuration.\n" +
                    "3. Platform Android, server gratis yang disarankan.\n" +
                    "4. Tekan Create, lalu langsung Download file .conf.\n" +
                    "5. Impor file itu di aplikasi ini, lalu nyalakan.\n\n" +
                    "File .conf itu seperti kata sandi. Jangan dikirim ke " +
                    "siapa pun. Config tersimpan terenkripsi di HP ini.\n\n" +
                    "Jujur: aplikasi ini mengganti jalur MLBB, bukan janji " +
                    "ping 10. Targetnya ping diam tidak loncat. Kalau " +
                    "server gratis yang didapat jauh, ping bisa lebih besar.",
                15f,
            ).apply {
                gravity = Gravity.START
                setPadding(0, dp(24), 0, 0)
            },
        )

        setContentView(ScrollView(this).apply { addView(root) })
        segarkan()
    }

    override fun onResume() {
        super.onResume()
        segarkan()
        handler.postDelayed(penyegar, 1000)
    }

    override fun onPause() {
        handler.removeCallbacks(penyegar)
        super.onPause()
    }

    private val penyegar = object : Runnable {
        override fun run() {
            segarkan()
            handler.postDelayed(this, 1000)
        }
    }

    private fun mlbbAda(): Boolean = try {
        packageManager.getPackageInfo(VpnLogic.PAKET_MLBB, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    private fun segarkan() {
        val adaConfig = VpnManager.hasConfig(this)
        val status = VpnManager.status
        statusView.text = when (status) {
            VpnManager.Status.MATI -> "VPN mati"
            VpnManager.Status.MENYAMBUNG -> "Menyambung..."
            VpnManager.Status.TERHUBUNG ->
                if (modeTesSwitch.isChecked) "VPN menyala (mode tes, semua aplikasi)"
                else "VPN menyala buat MLBB"
            VpnManager.Status.GAGAL -> "VPN gagal: ${VpnManager.lastError ?: "tidak diketahui"}"
        }
        val endpoint = VpnManager.endpoint(this)
        serverView.text = when {
            !adaConfig -> "Belum ada config. Impor file .conf Proton dulu."
            endpoint != null -> "Server config: $endpoint" +
                if (mlbbAda()) "\nMLBB terdeteksi." else "\nMLBB tidak terdeteksi di HP ini."
            else -> ""
        }
        val tombol = UiLogic.tombolBesar(status, adaConfig, mlbbAda(), modeTesSwitch.isChecked)
        bigButton.text = tombol.label
        bigButton.isEnabled = tombol.bisaDitekan
        bigButton.background = GradientDrawable().apply {
            cornerRadius = dp(20).toFloat()
            setColor(
                when {
                    !tombol.bisaDitekan -> Color.parseColor("#C9A7B4")
                    status == VpnManager.Status.TERHUBUNG -> pinkGelap
                    else -> pink
                },
            )
        }
    }

    private fun tombolBesarDitekan() {
        if (VpnManager.status == VpnManager.Status.TERHUBUNG) {
            VpnManager.stop(this)
            segarkan()
            return
        }
        modeTesDiminta = modeTesSwitch.isChecked
        val prepare = VpnService.prepare(this)
        if (prepare != null) {
            startActivityForResult(prepare, REQ_VPN_PREPARE)
        } else {
            VpnManager.start(this, modeTesDiminta)
            segarkan()
        }
    }

    private fun bukaMlbb() {
        val intent = packageManager.getLaunchIntentForPackage(VpnLogic.PAKET_MLBB)
        if (intent == null) {
            toast("MLBB tidak terdeteksi di HP ini.")
        } else {
            startActivity(intent)
        }
    }

    private fun imporFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, REQ_IMPOR)
    }

    private fun tempelConfig() {
        val input = EditText(this).apply {
            hint = "Tempel isi file .conf di sini"
            minLines = 6
        }
        AlertDialog.Builder(this)
            .setTitle("Tempel teks config")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ -> simpan(input.text.toString()) }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun hapusConfig() {
        if (VpnManager.status == VpnManager.Status.TERHUBUNG) VpnManager.stop(this)
        VpnManager.deleteConfig(this)
        toast("Config dihapus.")
        segarkan()
    }

    private fun simpan(teksConfig: String) {
        val alasan = VpnManager.saveConfig(this, teksConfig)
        toast(alasan ?: "Config tersimpan terenkripsi. Tinggal nyalakan.")
        segarkan()
    }

    @Deprecated("startActivityForResult dipakai supaya tanpa dependensi tambahan")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_VPN_PREPARE -> {
                if (resultCode == RESULT_OK) {
                    VpnManager.start(this, modeTesDiminta)
                } else {
                    toast("Izin VPN tidak diberikan, VPN tidak menyala.")
                }
                segarkan()
            }
            REQ_IMPOR -> {
                val uri = data?.data
                if (resultCode == RESULT_OK && uri != null) {
                    try {
                        val teksConfig = contentResolver.openInputStream(uri)
                            ?.bufferedReader()?.readText().orEmpty()
                        simpan(teksConfig)
                    } catch (e: Exception) {
                        toast("File tidak bisa dibaca: ${e.message}")
                    }
                }
            }
        }
    }

    private fun judul(teksIsi: String, ukuran: Float): TextView =
        TextView(this).apply {
            text = teksIsi
            textSize = ukuran
            setTextColor(teks)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }

    private fun tombolKecil(label: String, aksi: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 16f
            setTextColor(teks)
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(2), pink)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56),
            ).apply { topMargin = dp(12) }
            setOnClickListener { aksi() }
        }

    private fun toast(pesan: String) =
        Toast.makeText(this, pesan, Toast.LENGTH_LONG).show()

    private fun dp(n: Int): Int = (n * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQ_VPN_PREPARE = 1
        private const val REQ_IMPOR = 2
    }
}
