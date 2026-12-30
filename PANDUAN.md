# YUDOT AI 0.1 (Tahap 1)

## Membuat APK dari HP (Termux + GitHub)
1. Buat repository kosong di github.com.
2. Buat token di GitHub: Settings > Developer settings > Personal access tokens (classic), centang `repo` dan `workflow`.
3. Di Termux:

       pkg install git unzip
       termux-setup-storage
       unzip ~/storage/downloads/YudotAI.zip -d ~
       cd ~/YudotAI
       git init -b main
       git add .
       git commit -m "Tahap 1"
       git remote add origin https://github.com/NAMA_ANDA/YudotAI.git
       git push -u origin main

   Saat diminta password, tempel token tadi.
4. Buka tab Actions di repository, tunggu "Build APK" selesai, unduh YudotAI-debug, ekstrak, lalu pasang APK-nya.

## Di komputer
Buka folder ini dengan Android Studio, lalu Run.
