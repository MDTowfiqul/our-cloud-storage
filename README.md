<div align="center">

# ☁️ Our Cloud Storage

**Your personal cloud storage, powered by your own Telegram account.**

Files, photos, books and backups live in your private Telegram channels —
under your control, with no subscription and no third-party server.

[![Latest release](https://img.shields.io/github/v/release/MDTowfiqul/our-cloud-storage?label=release&color=057A40)](https://github.com/MDTowfiqul/our-cloud-storage/releases/latest)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20arm64-3DDC84?logo=android&logoColor=white)](#install)
[![Website](https://img.shields.io/badge/website-mdtowfiqul.github.io-057A40)](https://mdtowfiqul.github.io/our-cloud-storage/)

### 🌐 [Website](https://mdtowfiqul.github.io/our-cloud-storage/) · ⬇️ [Download v0.3.0](https://github.com/MDTowfiqul/our-cloud-storage/releases/tag/v0.3.0) · 💬 [Our Family on Telegram](https://t.me/Our_Family_bd/136) · ❤️ [Support on SupportKori](https://www.supportkori.com/mdtowfiqul)

</div>

---

## ✨ Features

- **Private channels as drives** — multiple drives, folders, gallery, search,
  starred items, collections, notes, trash, hidden/archived items
- **Optional AES-256-GCM encryption** — file bodies, names, captions and the
  folder tree, encrypted on-device before upload
- **Streaming with seeking** — video/audio playback straight from the cloud,
  including encrypted files
- **SHA-256 deduplication** — the same file never uploads twice; duplicates
  become server-side copies
- **Transfers that survive reboots** — parallel queue with pause/resume,
  >2 GB files auto-split (Telegram limit: 2 GB, 4 GB with Premium)
- **Scheduled folder backup** — Wi-Fi/charging rules, exclusions, keep every
  version
- **App lock & recovery** — biometric lock, screenshot blocking, encrypted
  local cache, passphrase recovery on a new phone
- **Honest states** — failed loads show an error with retry, never a fake
  empty drive; real numbers everywhere

## 🔄 Migrate from other cloud storage

Settings → **Migrate from other cloud storage** opens a hub for:

**Google Photos · Google Drive · Dropbox · OneDrive · iCloud · MEGA ·
pCloud · Box · any ZIP/folder**

No fake sign-in buttons — export a ZIP/folder from the provider (the app
gives instructions and links to each export page), then import it here.
Folder structure is preserved, duplicates are skipped by hash, and imports
pause/resume across reboots. Google Photos uses Takeout archives (2 GB parts
recommended) with streaming import, albums/dates/favourites preserved, and a
final report — delete from Google Photos only when it shows failures = 0.

## 🎨 Themes

Not everyone wants minimalist. Settings → Appearance → Colors offers five
complete light + dark Material 3 themes, applied instantly:

| Theme | Primary |
|---|---|
| Monochrome (default) | `#0A0A0A` / `#FFFFFF` |
| Emerald | `#057A40` light · `#069A51` dark |
| Ocean | `#0369A1` |
| Sunset | `#C2410C` |
| Violet | `#6D28D9` |

Plus a floating tab-bar HUD with a sliding highlighted segment and
icon + label on every tab. Preview them live on the
[website](https://mdtowfiqul.github.io/our-cloud-storage/#themes).

## 🚀 Setup

Bring your own free Telegram API keys — the app talks to Telegram as you,
not through anyone's server:

1. Go to [my.telegram.org](https://my.telegram.org) and log in with your
   phone number.
2. Open **API development tools**, create an app (any title/short name).
3. Copy the **api_id** and **api_hash** into Our Cloud Storage on first
   launch.
4. Sign in by phone number + code, or QR code.

> ⚠️ Never share your api_hash with anyone — treat it like a password.
> Credentials are stored encrypted on the device and are never in this repo.

## 📥 Install

- Android 8.0+ (API 26), arm64-v8a
- Download the APK from
  [Releases](https://github.com/MDTowfiqul/our-cloud-storage/releases/latest)
- Installs straight over v0.2.0 / v0.1.1. Still on v0.1.0? Uninstall it
  first (one-time signing change) — your Telegram-side files are safe, you
  just log in again.

## 🛠️ Build from source

GitHub Actions (`.github/workflows/build.yml`) builds a signed arm64 APK on
every push to `main`. Locally:

```bash
./gradlew :android:assembleDebug -Pabi=arm64-v8a
```

Requires JDK 17+ (CI uses 21) and Android SDK platform 37.
Package: `com.our.cloudstorage`

## ⚠️ Honest limits

- Telegram is not a guaranteed storage provider: policies can change and
  inactive accounts may be deleted. **Keep a second copy of anything
  irreplaceable.**
- Normal drives use Telegram cloud encryption (not end-to-end). Encrypted
  drives encrypt on-device first — and passphrase loss means data loss, by
  design.
- File size limit is Telegram's: 2 GB per file (4 GB with Premium); larger
  files are split automatically.

## 🙏 Credits

- Engine: fork of [Mahmud0808/TeleDrive](https://github.com/Mahmud0808/TeleDrive)
  (Apache-2.0) — see [`NOTICE`](NOTICE), [`LICENSE`](LICENSE),
  [`README.upstream.md`](README.upstream.md)
- UI inspiration: Awd TeleDrive and Telistore's monochrome design
- Part of the **Our** family of apps by
  [MD Towfiqul Islam](https://github.com/MDTowfiqul) —
  [Our Family on Telegram](https://t.me/Our_Family_bd/136) ·
  [SupportKori](https://www.supportkori.com/mdtowfiqul)

<div align="center">

**Your files. Your Telegram. Your cloud.**

</div>
