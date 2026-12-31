# UDA File Manager 2.0 • ARM64 Android 8+

Ekspor proyek sebelum menghapus aplikasi lama. Kunci uji dibuat ulang pada setiap build. Instal APK dari artefak Actions. Editor mendukung teks UTF-8 sampai 512 KB. APK hasil pengemasan ulang masih perlu zipalign dan signing.

1. Buat tunnel privat khusus di [OpenAI Platform](https://developers.openai.com/api/docs/guides/secure-mcp-tunnels) dan kaitkan ke workspace ChatGPT yang mendukung MCP. Buat runtime key terbatas Tunnels Read + Use. Jangan kirim kunci ke chat atau GitHub.
2. Ekstrak APK milik Anda, pilih file teks, Buka sesi MCP, masukkan Tunnel ID dan runtime key. Izinkan notifikasi. Tunggu status Tunnel siap. Setiap pengguna yang memiliki akses ke tunnel dapat membaca dan menimpa file pilihan.
3. Di ChatGPT web pilih Plugins > Add custom MCP server > Tunnel. Pilih tunnel yang sama. Batasi akses untuk diri sendiri. Minta android_read_file dulu. Untuk mengedit, gunakan android_write_file dengan revision terbaru. android_restore_backup memulihkan cadangan terakhir.
4. Putuskan dari aplikasi atau notifikasi. Sesi maksimum 15 menit. Android dapat menghentikan proses lebih awal. Tidak perlu USB, komputer, Python atau server.py versi lama.

Build menggunakan OpenAI tunnel-client Go SDK, Android NDK dan toolchain sesuai workflow. Tidak ada kredensial di APK.