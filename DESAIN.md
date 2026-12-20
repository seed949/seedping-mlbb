# Desain SeedPing MLBB v0.1.0 (20 Des 2026)

Perintah Seed 22:09 WIB: "Gas bangun pakai config proton". Masalah:
MLBB di WiFi rumah 100 Mbps ping loncat, data HP lancar, Seed menolak
beli kuota. Tujuan: ganti jalur hanya untuk MLBB lewat config WireGuard
Proton gratis milik Seed sendiri. Bukan janji ping 10 — targetnya ping
stabil, dibuktikan tes Seed sendiri.

Nama "SeedPing" dicek web 20 Des 2026: tidak ketemu aplikasi VPN/ping
bernama itu (yang ada GamePing, Gaming VPN, PlayPing — beda nama,
beda konsep: aplikasi ini tidak punya server, config dari Seed).

## Design-it-twice

### A. Satu layar, satu tombol besar, split tunneling MLBB (dipilih)
Satu Activity UI programatik pink. `IncludedApplications =
com.mobile.legends,com.seed.seedping` disisipkan ke config imporan
(pola VpnLogic Muse Multi HP v0.16.6, diperluas dari satu paket ke
daftar paket). Aplikasi lain tetap WiFi biasa. Mode tes "semua
aplikasi" (saklar, default mati) untuk verifikasi config/IP.
Kelebihan: persis kebutuhan Seed, permukaan kecil, logika murni
dites unit. Kekurangan: paket MLBB dikunci satu nama resmi
(com.mobile.legends, terverifikasi listing Play Store MOONTON).

### B. VPN seluruh HP selalu — ditolak
Lebih sederhana, tapi semua aplikasi ikut jalur Proton gratis:
streaming/download ikut lambat, dan bukan yang Seed minta
("VPN hanya untuk MLBB saja" yang disetujui). Tetap tersedia
sebagai mode tes di desain A.

### C. Clone aplikasi WireGuard resmi + pemilih aplikasi — ditolak
Berat, UI rumit untuk Seed, dan melanggar Amati-Tiru-Modifikasi
(tiru mekanik split tunneling, bukan tampilan aplikasi orang).

## Keputusan / kepemilikan pengetahuan
- `VpnLogic` (murni, dites): validasi config, sisip/buang
  IncludedApplications, baca Endpoint. Satu-satunya yang tahu
  format teks config.
- `UiLogic` (murni, dites): label tombol besar + bisa-tidaknya
  ditekan dari (status, ada config, MLBB terdeteksi, mode tes).
- `VpnManager`: config terenkripsi AES-GCM kunci Android Keystore,
  nyala/mati GoBackend. Tidak ada server/config bawaan di APK.
- `MainActivity`: hanya menggambar + meneruskan ketukan.

## Batas jujur
- Tidak ada server bawaan, tidak daftar layanan, tidak bayar.
- Config .conf seperti kata sandi: terenkripsi di HP, tidak dikirim
  ke mana pun.
- Ping hasil akhir tergantung server Proton gratis yang didapat dan
  jalur provider WiFi — aplikasi hanya mengganti jalur MLBB.
