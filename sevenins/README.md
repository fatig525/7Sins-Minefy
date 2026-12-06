# 7Sins Client (Tahap 1-2)

Minecraft 1.21.11, Fabric, Java 21, client-side only. Created by 7Sins Community.

## Status
| Bagian | Status |
|---|---|
| Gradle/Fabric, config tersimpan, 5 keybind, komponen Liquid Glass | Ada |
| Music: Spotify OAuth PKCE, Now Playing, kontrol, queue/recent/playlist/favorit, search, lirik (LRCLIB), cover album | Ada |
| Settings: tema, transparansi, glow, skala UI, animasi, reset | Ada |
| Performance (monitor hardware) | Tahap 3, belum |
| Sky (render langit) | Tahap 4, belum |
| Mini HUD melayang | Tahap 5, belum (tombol N baru mengubah config) |

## Build
```
./gradlew build          # Windows: gradlew.bat build
```
Hasil: `build/libs/7sins-client-1.0.0.jar` (jangan pakai yang `-sources`).
Butuh JDK 21 dan internet (Loom mengunduh Minecraft + mapping Mojang).

## Install
1. Install Fabric Loader (>= 0.20.1) untuk Minecraft 1.21.11.
2. Letakkan Fabric API (0.141.7+1.21.11 atau lebih baru) dan `7sins-client-1.0.0.jar` di folder `mods`.
3. Masuk ke dunia, tekan **M**.

## Setup Spotify
1. Buka https://developer.spotify.com/dashboard, buat app.
2. Redirect URI: `http://127.0.0.1:8888/callback` (harus IP loopback, bukan `localhost`; tombol "Copy Redirect URI" ada di game).
3. Tempel **Client ID** di halaman Music, klik **Connect Spotify**, setujui di browser.

Batasan Spotify (2026):
- Development Mode butuh akun Premium, 1 Client ID per developer, maksimal 5 pengguna terotorisasi.
- Isi playlist hanya bisa dibaca untuk playlist milik/kolaborasi akun itu sendiri.
- Mod ini **mengendalikan** perangkat Spotify aktif (Spotify Connect); audio tidak diputar di dalam Minecraft.
  Buka Spotify di PC/HP, putar lagu sekali, baru kontrol dari game.
- Visualizer adalah animasi ambient yang bereaksi pada play/pause, **bukan** analisis audio nyata.
- Tidak ada password atau client secret yang disimpan; hanya refresh token di `config/7sins/spotify_token.json`.

## Kontrol
Klik kiri baris = putar. Klik kanan baris = tambah ke queue. Heart = favorit (disimpan lokal).

## Keybind (ubah di Options > Controls > 7Sins Client)
M buka/tutup, N Mini HUD, O Music, P Performance, K Sky.
