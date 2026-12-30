# Ludo Ultra 3D — Android APK Packaging Guide

Complete single-file HTML5 game (`index.html`) + Capacitor 6 Android project with **Auto-Scan Offline Music Player** (`LocalAudioPlugin.java` MediaStore bridge) and **GitHub Actions** direct APK release workflow.

## Files Included
- `index.html` — Complete mobile-first Ludo Ultra 3D game (HTML + CSS + JS in one file)
- `package.json` — Minimal Capacitor 6 configuration (`@capacitor/core`, `@capacitor/cli`, `@capacitor/android`)
- `capacitor.config.json` — `appId: com.ludoultra3d.game`, `appName: Ludo Ultra 3D`, `webDir: www`
- `AndroidManifest.xml` — Permissions for P2P/PeerJS, optional voice/camera, haptics, and Android 13+/12- audio auto-scan
- `android-plugin/LocalAudioPlugin.java` — Native Capacitor MediaStore bridge scanning `.mp3`, `.m4a`, `.wav`, `.aac`, `.ogg`
- `android-plugin/MainActivity.java` — Registers `LocalAudioPlugin` on startup
- `.github/workflows/build-apk.yml` — Automated APK build & GitHub Release publisher

## Push to GitHub & Get Your Direct APK Link
```bash
git init
git add .
git commit -m "Initial Ludo Ultra 3D with auto-scan music player"
git branch -M main
git remote add origin https://github.com/<USERNAME>/<REPO>.git
git push -u origin main
```

Once the **Build Android APK & Release** GitHub Action finishes (~2–4 minutes), your permanent direct APK download URL is:

```
https://github.com/<USERNAME>/<REPO>/releases/download/latest/app-debug.apk
```
