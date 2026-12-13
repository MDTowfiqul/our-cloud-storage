# Our Cloud Storage

Towfiqul's personal cloud drive: files, photos, books and backups stored in
private Telegram channels on his own account, with a black/white monochrome
UI (Plus Jakarta Sans).

- Package: `com.our.cloudstorage`
- Engine: fork of [Mahmud0808/TeleDrive](https://github.com/Mahmud0808/TeleDrive)
  (Apache-2.0) — see `NOTICE`, `LICENSE`, `README.upstream.md`
- UI inspiration: Awd TeleDrive and Telistore's monochrome design

## Features

Multiple drives (private channels), folders, gallery, search, starred,
collections, notes, trash, transfers with pause/resume, auto backup with
Wi-Fi/charging rules and version keeping, optional AES-256-GCM encryption,
streaming playback with seeking, deduplication, biometric app lock.

**Google Photos migration (v0.2.0):** import Google Takeout archives
(2 GB parts recommended) from Settings or the Home card. Streaming import
with a bounded staging window (no need to extract the whole library),
SHA-256 dedupe (album duplicates become server-side copies, never
re-uploaded), taken dates/favorites/description/geo from Takeout sidecars,
albums as folders, pause/resume across reboots, Wi-Fi/charging options,
and a final report. Defaults: active drive, `Google Photos/Photos from
YYYY/` layout, album copies on, people metadata off, Trash skipped.

**v0.2.0 unslop fixes:** failed loads now show an error with retry instead
of an empty drive; onboarding Back steps back instead of exiting; Home's
empty-state upload opens the picker; Gallery empty state can upload;
48dp bottom-nav targets; dead "Pure black" toggle removed; keyboard
submit + SMS autofill on onboarding fields; external-link affordances in
About; tabular figures for storage/transfer numbers.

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
