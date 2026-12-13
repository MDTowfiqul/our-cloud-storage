# Our Cloud Storage

Towfiqul's personal cloud drive: files, photos, books and backups stored in
private Telegram channels on his own account, with a black/white monochrome
UI (Plus Jakarta Sans).

- Package: `com.our.cloudstorage`
- Engine: fork of [Mahmud0808/TeleDrive](https://github.com/Mahmud0808/TeleDrive)
  (Apache-2.0) — see `NOTICE`, `LICENSE`, `README.upstream.md`
- UI inspiration: Awd TeleDrive and Telistore's monochrome design

## Features (Phase 1)

Multiple drives (private channels), folders, gallery, search, starred,
collections, notes, trash, transfers with pause/resume, auto backup with
Wi-Fi/charging rules and version keeping, optional AES-256-GCM encryption,
streaming playback with seeking, deduplication, biometric app lock.

Phase 2 (planned): Books reader, Courses/Lectures player, family
Photos/People, App Backups, Vault, Tools.

## First login

You need your own Telegram API credentials (free):
1. Go to https://my.telegram.org and log in with your phone number.
2. Open **API development tools**, create an app (any title/short name).
3. Copy the **api_id** and **api_hash** into Our Cloud Storage on first launch.
4. Sign in by phone number + code, or QR code.

Credentials are stored encrypted on the device and are never in this repo.

## Build

GitHub Actions (`.github/workflows/build.yml`) builds an installable arm64
debug APK on every push to `main`. Locally:

```
./gradlew :android:assembleDebug -Pabi=arm64-v8a
```

Requires JDK 17+ (CI uses 21) and Android SDK platform 37.

## Honest limits

Telegram is not a guaranteed storage provider: normal drives use Telegram
cloud encryption (not end-to-end); encrypted drives/Vault encrypt on-device
first and passphrase loss means data loss. Keep a second copy of anything
irreplaceable.
