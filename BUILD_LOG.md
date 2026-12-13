# Our Cloud Storage — Build Log

## Phase 1 status (2026-12-13): source ready, APK not yet built — GitHub repo creation blocked

### What was done
- Engine: Mahmud0808/TeleDrive v1.7.1 (commit a52e008, Apache-2.0) copied to
  `~/workspace/our-cloud-storage/`; LICENSE kept, `NOTICE` added with credit to
  Mahmud0808/TeleDrive and inspiration note (Awd TeleDrive MIT, Telistore UI).
  Upstream README preserved as `README.upstream.md`.
- Rebrand: app name **Our Cloud Storage**, applicationId **com.our.cloudstorage**,
  versionName 0.1.0 / versionCode 1, drive channels renamed to
  "Our Cloud Storage …", downloads folder renamed, upstream update checker
  disabled (it would offer the wrong package), About screen credits the engine.
- Telistore-style UI: fixed black/white monochrome color schemes (light + dark,
  no dynamic Material You), Plus Jakarta Sans (OFL, from tokotype/PlusJakartaSans)
  for all typography, rounder card shapes (8/14/20/28/36dp), original monochrome
  cloud + paper-plane icon (not Telistore's logo), pure white/black splash
  backgrounds, color-picker and launcher-icon-variant settings removed so nothing
  in Settings is a dead control. Home already had storage/backup cards; all
  existing features kept (login phone/QR, drives, files, gallery, search,
  transfers, trash, collections, notes, settings, app lock, auto backup,
  encryption). No fake Books/Vault screens.
- Repo made text-only for snapshot push: binary assets (icons, notification icon,
  TV banner, compose drawable icons) are generated in CI by
  `tools/generate_assets.py`; Plus Jakarta Sans TTFs are downloaded in CI from
  the official tokotype repo. Snapshot selection: 1,264 UTF-8 files, 6.5 MB
  (limits: 2,000 files / 16 MiB). Manifest: `~/workspace/our-cloud-storage-paths.bin`.
- CI: `.github/workflows/build.yml` — JDK 21, Gradle 9.7.0, generate assets,
  download fonts, unit tests, `assembleDebug -Pabi=arm64-v8a`, upload artifact
  `OurCloudStorage-android-arm64`.
- Desktop module kept in tree but excluded from the build (Phase 1 Android-only);
  `gradle/gradle-daemon-jvm.properties` (JDK 25 daemon pin) and the foojay
  toolchain plugin removed so builds use the installed JDK.

### Why no local APK
Local Gradle build is impossible in this VM, verified by experiment:
- Java outbound TCP is reset (Java client → Java server on 127.0.0.1 never
  connects; Gradle daemon handshake and all Java HTTPS downloads fail with
  "Connection reset"), while curl/python networking works.
- Worked around the daemon (in-process GradleMain with matching JVM opts) and
  installed Android SDK platform 37 + build-tools 37.0.0 by direct download,
  but dependency resolution still needs Java HTTPS through the egress proxy,
  which is reset. A local CONNECT bridge proxy also fails because Java's
  CONNECT never reaches it.
- Therefore GitHub Actions is the build route, as instructed.

### GitHub blocker (exact)
Account verified: MDTowfiqul (account_id f48793c8cb4e46eab3f7fdbfa5425eca).
Repo `MDTowfiqul/our-cloud-storage` does not exist yet, and creating it via the
connector failed:
`POST https://api.github.com/user/repos: 403 Resource not accessible by integration`
The Muse GitHub App installation cannot create repositories.

What Towfiqul needs to click (one time):
1. github.com/new while signed in as MDTowfiqul → repository name
   `our-cloud-storage`, Public, **do not** add README/.gitignore/license → Create.
2. Then grant the Muse GitHub App access to the new repo with write permission:
   GitHub Settings → Applications → Muse (GitHub App) → Configure →
   Repository access: select `our-cloud-storage` (or All repositories) → Save.
   If a permissions upgrade is requested, approve it.
3. Tell Muse it's done; then the snapshot push + Actions build can proceed
   with no further clicks.

Alternative: unzip `our-cloud-storage-source.zip` and push it with git from a PC,
or upload via the GitHub web UI (note: web upload caps at 100 files per commit,
so git push is strongly preferred).

### Verification so far
- Source edits reviewed; secret scan clean (no credentials in repo).
- Snapshot selection validated locally: 1,264 files, all UTF-8, 6,545,577 bytes.
- Icon artwork visually checked (monochrome cloud + plane).
- NOT done yet: APK build, aapt badging, launch test, real Telegram login
  (needs Towfiqul's own api_id/api_hash from my.telegram.org — see README).

### After the repo exists
1. Snapshot-push the 1,264 text files to `main`.
2. Watch Actions run; fix any compile errors (first real compile of the
   rebrand — theme/typography/icon-switcher edits are uncompiled until then).
3. Download `OurCloudStorage-android-arm64` artifact, place at
   `~/workspace/your_files/our-cloud-storage/OurCloudStorage-v0.1.0.apk`,
   verify badging (com.our.cloudstorage, "Our Cloud Storage", 0.1.0/1),
   size + hashes, and run a Robolectric launch test (no KVM/emulator here;
   TDLib native loads only after credentials, so onboarding should compose).
4. Phase 2: Books reader, Courses/Lectures, Photos/People, App Backups,
   Vault, Tools, Bangla UI + Hijri date.
