# UDA File Manager — Android 8+

Unduh artefak UDA-File-Manager dari Actions dan ekstrak ZIP. APK aplikasi ditandatangani dengan kunci uji sementara yang berbeda pada setiap build. Ekspor data sebelum menghapus versi sebelumnya. APK yang dikemas ulang pengguna masih perlu zipalign dan signing. Gunakan APK yang Anda miliki atau diizinkan untuk diedit. Editor hanya untuk teks UTF-8 sampai 512 KB, tanpa dekompilasi biner.

## Sambungan MCP opsional
GitHub hanya untuk build. Hubungkan HP ke komputer tepercaya via USB debugging dan setujui komputer itu. Buka proyek hasil ekstraksi, ketuk file teks dan buka sesi MCP. Biarkan dialog tetap tampil. Siapa pun dengan akses ke server MCP tersebut dapat membaca dan mengganti file pilihan selama sesi. Jangan bagikan kode atau tunnel.

Pada komputer dengan Python 3.11, Android platform-tools dan OpenAI tunnel-client, dari folder berisi server.py dalam Bash:

```bash
python3 -m pip install 'mcp>=1.12,<2'
adb devices
adb forward tcp:18765 localabstract:uda_file_manager_mcp
read -rs -p "Kode HP: " UDA_SESSION_TOKEN
export UDA_SESSION_TOKEN
python3 -c 'import server; print(server.android_read_file()["revision"])'
```

Ikuti [panduan tunnel privat OpenAI](https://developers.openai.com/api/docs/guides/secure-mcp-tunnels) untuk membuat tunnel dan mengatur CONTROL_PLANE_API_KEY di komputer. Gunakan perintah stdio python3 /path/absolut/server.py, teruskan UDA_SESSION_TOKEN ke proses Python dan pastikan kunci control plane tetap privat. Tambahkan tunnel di ChatGPT bila akun mendukung. Uji android_read_file sebelum menulis. Jika sesi berubah mulai ulang proses dengan kode baru. Tekan Putuskan, hentikan tunnel, jalankan adb forward --remove tcp:18765 dan unset UDA_SESSION_TOKEN setelah selesai. Matikan debugging USB.

## Build
JDK 17, SDK platform & build-tools 35.0.0, zip, ANDROID_HOME. Jalankan bash build.sh.
