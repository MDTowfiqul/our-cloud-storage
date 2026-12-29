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

### Push result (2026-12-13, later)
- Repo created via browser: https://github.com/MDTowfiqul/our-cloud-storage (public).
- Single snapshot push rejected: HTTP 413 request body too large (6.55 MB).
  Split into 7 batches (~1.2 MB each); workflow file held for last batch so
  Actions would not trigger on incomplete source.
- Batches 1–6 pushed OK (1,264 of 1,265 files): commits 7f7926e, da96776,
  adfcd01, d699616, 7ab6822, a02f2ee on main (plus provider Initial commit
  866d341). Verified via connector: root tree complete.
- Batch 7 (only `.github/workflows/build.yml`) FAILED:
  `POST .../git/trees: 403 Resource not accessible by integration` —
  the Muse GitHub App installation lacks the **Workflows** permission, so
  it cannot create/update files under `.github/workflows/`.
- Unblock options: (a) Towfiqul approves Workflows permission for the Muse
  GitHub App (Settings → Applications → Muse → Configure → approve new
  permissions), then re-push batch 7; or (b) add `.github/workflows/build.yml`
  via the GitHub web UI while signed in as MDTowfiqul (content is the local
  file of the same path), which triggers the build immediately.
- Until then: no Actions run, no APK. Sync record written for the 1,264
  confirmed paths.

### First Actions build — SUCCESS (2026-12-14 00:03 Dhaka)
- Workflow file added via browser (commit eb4fd98); run #1:
  https://github.com/MDTowfiqul/our-cloud-storage/actions/runs/49143659124
- Result: completed / success in ~6.5 min. All steps green: checkout,
  JDK 21 setup, Gradle setup, Generate icons, Download Plus Jakarta Sans,
  **Unit tests**, Assemble arm64 debug APK, Show APK info, upload-artifact.
  No compile fixes were needed on the first run.
- Artifact `OurCloudStorage-android-arm64` (id 16687889346, 45,348,650
  bytes, expires 2027-03-13). API download requires auth (401); fetched via
  nightly.link public proxy; zip sha256
  a1ac682afcb7271c5d1e454bcaa2e6e38a9804d0d456bb812c17177d4ee2ebc6
  matches the digest reported by the GitHub API exactly.
- APK placed at
  `~/workspace/your_files/our-cloud-storage/OurCloudStorage-v0.1.0.apk`
  (inside zip: OurCloudStorage-0.1.0-arm64-v8a-debug.apk).
  - Size: 60,241,505 bytes (57.5 MiB)
  - md5: c7860fc74627392e0396edbb4916db84
  - sha256: 9660f83511f1d1574664aba8f9cb3e8a00530369f9bed9c0b08dba56cba1e1db
  - aapt2 badging: package com.our.cloudstorage, versionCode 1,
    versionName 0.1.0, label "Our Cloud Storage", minSdk 26, targetSdk 37,
    compileSdk 37, native-code arm64-v8a (libtdjni.so 21.7 MB present),
    launcher alias LauncherIconClassic enabled (MAIN/LAUNCHER),
    MainActivity exported with LEANBACK_LAUNCHER + SEND share intake.
  - apksigner verify: Verifies, v2 scheme, 1 signer, Android Debug cert
    SHA-256 bf773375a32ab26afa6e27d006d126d39fed90d664e8eb8979c3ef968ed25883.
    WARNING: this debug key was generated on the CI runner; the next CI
    build will have a different debug cert and will NOT install over this
    one. Before v0.1.1, pin a stable signing keystore (repo secret +
    workflow signing config — workflow edit needs browser route or
    Workflows permission), or Towfiqul uninstalls/reinstalls each build
    (losing local session/settings; Telegram-side files unaffected).
- Test evidence: CI unit tests passed; APK signature + badging verified
  locally. NOT proven: on-device launch (no emulator/KVM in VM), real
  Telegram login/upload/download (needs Towfiqul's api_id/api_hash),
  Telistore UI fidelity on a real screen, background backup behaviour.

### v0.1.1 — About links + stable signing (2026-12-14)
- Towfiqul installed v0.1.0 and asked (About screenshot): Telegram row →
  https://t.me/Our_Family_bd/136 ("Our Family on Telegram"); Buy-me-a-coffee
  → SupportKori https://www.supportkori.com/mdtowfiqul (all locales; summary
  mentions bKash/Nagad); Source code → github.com/MDTowfiqul/our-cloud-storage
  with engine credit "Built on Mahmud0808/TeleDrive (Apache-2.0)".
- Removed old upstream links everywhere: AppLinks, issue templates,
  .github/FUNDING.yml (now SupportKori custom), docs README donate buttons.
  UpdateChecker still disabled honestly (no GitHub releases yet) but its URL
  now points at MDTowfiqul/our-cloud-storage releases.
- Version bumped: 0.1.1 / versionCode 2.
- Stable signing: dedicated RSA-4096 keystore generated locally
  (alias ourcloudstorage, valid to 2056, cert SHA-256
  5D:4D:20:C7:F3:91:04:02:2B:D6:ED:82:02:89:C2:F9:50:11:89:3A:5A:C0:C1:9E:BA:77:7C:EF:63:9A:88:CF).
  Keystore + credentials kept ONLY in ~/workspace/our-cloud-storage/signing/
  (mode 700/600, gitignored, never committed). Towfiqul MUST back this folder
  up somewhere safe — losing it means the app can never be updated in place.
- Gradle signing config already reads KEYSTORE_FILE / KEYSTORE_PASSWORD /
  KEY_ALIAS / KEY_PASSWORD env vars. Workflow updated locally to decode
  KEYSTORE_BASE64 secret and fail loudly if missing (no ephemeral debug key).
  Workflow file + repo secrets need the browser route (connector lacks
  Workflows permission and cannot set secrets): secrets KEYSTORE_BASE64,
  KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD from signing/credentials.json,
  then replace .github/workflows/build.yml with the prepared content.
- v0.1.1 will NOT install over v0.1.0 (different cert): one-time
  uninstall/reinstall; Telegram-side files safe, local session/settings lost.
  Future updates will install over cleanly.
- Source changes pushed 2026-12-14: commit 3fefcf3 (45 files), verified
  remotely (AppLinks). This triggered run #2 with the OLD workflow
  (ephemeral debug signing) — do NOT deliver that artifact. Signed build
  happens after secrets + workflow update via browser (run #3+).
- Signing delivery changed to SINGLE-SECRET design (2026-12-14): transcribing
  the 5 KB KEYSTORE_BASE64 through the browser was too error-prone. Instead
  the keystore is committed openssl-encrypted at
  signing/our-cloud-storage.jks.enc (aes-256-cbc, pbkdf2, salt; base64 text
  output so the UTF-8-only connector snapshot can push it; 5,225 bytes).
  Encryption passphrase = the keystore password itself (32 chars, randomly
  generated — strong enough for a public-repo encrypted blob; pbkdf2 slows
  guessing). Decrypt round-trip verified locally: byte-identical .jks
  (sha256 8c7397ecaec4e64331d68039c5e5022aaf85041a6e1ee853bf698c361d1a808d).
  .gitignore: signing/* ignored except !signing/*.jks.enc; plaintext .jks and
  credentials.json remain local-only (verified with git check-ignore).
  Workflow now decrypts with the ONE Actions secret KEYSTORE_PASSWORD
  (fails loudly if empty), KEY_ALIAS=ourcloudstorage hardcoded,
  KEY_PASSWORD = same secret (key and store passwords are identical).
  Browser steps reduced to: add secret KEYSTORE_PASSWORD + replace
  .github/workflows/build.yml with the prepared content
  (~/workspace/your_files/our-cloud-storage/build-workflow-v0.1.1.yml).
  BACKUP WARNING REMAINS: Towfiqul must back up signing/credentials.json
  (the password) somewhere safe — the encrypted keystore in the repo is
  useless without it, and losing it means no in-place updates ever again.
- SIGNED BUILD DONE (2026-12-14): secret KEYSTORE_PASSWORD added and workflow
  replaced via browser (commit acc23af). Run #4
  https://github.com/MDTowfiqul/our-cloud-storage/actions/runs/49151505606
  — Success, 5m19s total (job 4m58s), artifact OurCloudStorage-android-arm64
  43.2 MB, zip sha256 f908de20dbb45e1e964d5f6a69ab9f6c4ef502c5fb17f4a1cc8a2cd6debc44ab
  (downloaded via nightly.link proxy; digest matches GitHub exactly).
  Runs #2/#3 (old workflow, ephemeral signing) ignored/not delivered.
- v0.1.1 APK verified locally: ~/workspace/your_files/our-cloud-storage/
  OurCloudStorage-v0.1.1.apk, 60,241,973 bytes, md5
  4891c8660328ab551f9908905a2fbe8d, sha256
  ac89c3e68269877bd6bc3c2850fa874008e99d2c9fb9af447fa87888959da78f.
  aapt2 badging: com.our.cloudstorage, versionCode 2, versionName 0.1.1,
  label "Our Cloud Storage", minSdk 26, target/compileSdk 37, arm64-v8a.
  apksigner: Verifies (v2), 1 signer, CN=Our Cloud Storage, O=MDTowfiqul,
  C=BD, RSA-4096, cert SHA-256
  5D:4D:20:C7:F3:91:04:02:2B:D6:ED:82:02:89:C2:F9:50:11:89:3A:5A:C0:C1:9E:BA:77:7C:EF:63:9A:88:CF
  — matches the pinned stable keystore. Future builds install over v0.1.1.
- Delivery note: v0.1.1 will NOT install over v0.1.0 (different cert) —
  one-time uninstall/reinstall; Telegram-side files safe, local
  session/settings lost, re-login needed. Not phone-proven: on-device
  launch of v0.1.1, About links tapping through, real Telegram login.

### v0.2.0 — Unslop treatment + Google Photos Takeout migration (2026-12-14)
- Scope (approved together): full Dr. Unslopovich treatment of the
  v0.1.1 audit (14/24 Admitted, heavy by rule) plus Google Photos
  migration v1 = in-app Takeout import. No Picker API (v2, later):
  since 2025-03-31 the Library API cannot read a whole library, so
  Takeout is the honest bulk route.
- Unslop passes: (1) truth/task — Files/Gallery load errors show an
  error with retry instead of an empty drive, onboarding Back steps
  back instead of exiting, Home empty-state upload opens the picker,
  dead "Pure black" toggle removed, fallback error string gains a
  next step; (2) reachability — Gallery empty-state upload, Home
  upload/search entries, FAB/Gallery tabs stop auto-hiding, 48dp
  bottom-nav targets, Welcome warns about API keys, keyboard submit +
  SMS autofill on onboarding fields, whole-row toggle cards, localized
  "Open my drive"; (3) shared components — subtitle audit, collection
  icon tiles dropped, section-header restyle, tabular figures, quiet
  BackupCard when healthy; (4) About external-link affordance, version
  secondary, tagline trimmed. Detector re-run: 668 files, 3 false
  positives, the one real hit fixed. Follow-up note:
  .unslop-anything/visits/2026-12-14-v0.2.0-follow-up.md. Scores after
  treatment are estimated, not device-verified.
- Migration design: wizard (Explain → Pick → Summary → Options →
  Progress → Report) at Route.Migrate / Route.MigrateReport(sessionId);
  Home card while a session is active/unfinished (renders nothing when
  none or dismissed); Settings entry in the first group beside
  Account/Backup/Storage. Streaming import with bounded staging window
  (~3 GB free peak part-by-part for a 15 GB library in 2 GB parts),
  SHA-256 dedupe, album duplicates as server-side copies in a second
  pass, sidecar pairing (supplemental-metadata, truncated names,
  (1)-suffix, -edited), taken-date precedence sidecar → EXIF → zip
  entry, favorites/description/geo in caption extra under budget
  (people off by default), resumable/idempotent sessions surviving
  reboot, Wi-Fi/charging gate via TransferType.MIGRATION.
- Approved defaults: target = active drive; layout
  Google Photos/Photos from YYYY/; album copies ON; favorites ON;
  description+geo ON; people OFF; Trash folder skipped; Archive
  imported as archived.
- DB v29 → v30 (MIGRATION_29_30): import_sessions / import_items /
  import_sources tables. shared/schemas/.../30.json does not exist
  locally (no local build in this VM; KSP schema export runs in CI) —
  not fabricated; commit it after the first CI build if the export
  produces it in the repo. Room builds without the committed schema
  file; it is needed for migration tests going forward.
- Tests added: Takeout planner/pairing/fixture, caption-extra budget,
  metadata merge, migration gate (android/src/test/.../core/migrate/),
  plus DB migration coverage in shared desktopTest. CI runs unit tests.
- Cuts (explicit): date-filter UI (onlyAfterMs exists in options, no
  picker UI yet); geo/description display in file info (Phase 2 —
  preserved in captions now, not shown); desktop bindings for the
  migration picker/scheduler (Android-first; desktop code compiles
  against stubs/no-ops where applicable).
- Honesty limits: not phone-proven — no on-device run of the wizard
  with a real Takeout, no reboot/airplane-mode soak, unslop visual fit
  estimated from code. Uploads are serial; a 15 GB library is hours,
  resumable across days. "Safe to delete from Google Photos" guidance
  only when failures = 0.
- Version bumped: 0.2.0 / versionCode 3. Installs over v0.1.1 (same
  pinned signing cert).
- CI shipped 2026-12-14: run #5 unit-test failure root-caused to
  TakeoutFixtureTest reusing a fixed temp zip filename on its second
  planWith() call (temp.newFile throws); fixed with File(temp.root, name)
  and the CI diagnostics hook removed from build.gradle.kts
  (commit 529f17a). Run #10 green:
  https://github.com/MDTowfiqul/our-cloud-storage/actions/runs/49207250444
  Artifact OurCloudStorage-android-arm64 (id 16715296845) zip sha256
  feb710420574a785e053fd3d71d05c9fb0f2038bd259ef53505101288230e04d,
  digest-matched via nightly.link.
- APK verified: OurCloudStorage-v0.2.0.apk 60,558,711 bytes,
  md5 2e2ce33d0bd4eca519503f760edff4f8,
  sha256 f1e6f53cbd0d10012eb03fc976bc09db13cd70a99d31b2dc55649722ddeab959,
  badging com.our.cloudstorage 0.2.0/3, label Our Cloud Storage,
  arm64-v8a, minSdk 26 targetSdk 37; apksigner v2 CN=Our Cloud
  Storage cert SHA-256 5d4d20c7...639a88cf (pinned; installs over
  v0.1.1). Still not phone-proven: real Takeout import, login, UI feel.

## v0.3.0 (2026-12-14, build confirmed by Towfiqul)
- Migration hub: Settings row redesigned like other sections (icon tile,
  "Migrate from other cloud storage", subtitle, chevron) → MigrateHubScreen
  with providers Google Photos (existing Takeout wizard unchanged), Google
  Drive, Dropbox, OneDrive, iCloud, MEGA, pCloud, Box, Other ZIP/folder.
  Generic providers: honest export instructions + open-export-page button +
  generic ZIP/folder import (ArchiveImportPlanner: structure preserved under
  provider root, wrapper stripping, junk ignored, nested ZIPs as files,
  hash dedupe + server-side folder copies, resumable sessions, no Room
  schema change). Home card redesigned/always visible as hub invitation.
  Tests: ArchiveImportPlannerTest (13).
- Themes: 5 complete M3 schemes (Monochrome default/existing users,
  Emerald #069A51, Ocean, Sunset, Violet), Appearance picker with preview
  cards, persisted via existing THEME_COLOR preference, light/dark/system
  respected. Emerald: Towfiqul chose readability — light primary darkened
  #069A51 -> #057A40 (white onPrimary 5.43:1); dark keeps #069A51 primary
  (5.75:1 on black) with near-black onPrimary #0B1510 (5.09:1 vs white
  3.65:1). Picker swatch derives from light primary, so it shows #057A40.
  Color-role redesign pass
  on cards/chips/rows/empty states.
- Tab bar HUD: floating rounded bar, spring sliding segment + indicator
  line, icon+label every tab, theme-role colors (dark bar in light themes
  via inverseSurface), BottomBarHeight 88→96dp, rail unchanged.
- Version 0.3.0 / versionCode 4. Unslop detector: 1028 files, 9 findings
  (4 unvirtualized-list incl. 9-row hub = fine, 3 status-dot pre-existing,
  2 oops-error strings that do state next step). Strings XML valid, no
  duplicates. Not compiled (no local Gradle); first CI build is the check.
- DELIVERED 2026-12-14: source pushed 61b8dee (47 files), Actions run
  #12 success first try (unit tests incl. ArchiveImportPlannerTest pass),
  artifact zip sha256 4774cd08...43b5f matched GitHub digest.
  OurCloudStorage-v0.3.0.apk 60,628,591 bytes, md5
  f675228e4d457c97850dea4fdbd5bd65, sha256
  0c291045c06a9df631e423805111aa1aec4eae8cdd571320148458e5bd1c8442,
  badging com.our.cloudstorage 0.3.0/4 arm64 minSdk26 targetSdk37,
  apksigner v2 cert 5d4d20c7...639a88cf (pinned; installs over v0.2.0).
  Not phone-proven: theme look, HUD animation, real provider exports.

## v0.3.1 size reduction (2026-12-26, source only — build NOT confirmed yet)
- Towfiqul: APK too big, compress as much as possible. v0.3.0 was
  60,628,591 B: dex 33.7 MB compressed (102.6 MB raw, no R8 — CI built
  assembleDebug), libtdjni.so 21.7 MB stored uncompressed, arsc 2.35 MB
  stored, libsqliteJni.so 1.28 MB stored, assets 0.80, res 0.45.
- Release buildType already had minify+shrinkResources+pinned signing;
  CI now must switch assembleDebug -> assembleRelease (workflow file
  cannot be connector-pushed; prepared copy at
  your_files/our-cloud-storage/build-workflow-v0.3.1.yml, apply via
  browser; artifact path debug/*-debug.apk -> release/*-release.apk).
- proguard-rules.pro strengthened: all-package kotlinx.serialization
  keeps (MigrationOptions/GitHubRelease/FileBase/CollectionSections/
  Route were outside old telegram-only rule), @Serializable name keeps,
  enum valueOf keeps (persisted names), WorkManager worker keeps
  (class names persisted in WorkManager DB), Room database pkg keep.
- packaging jniLibs useLegacyPackaging=true: .so deflated in APK
  (libtdjni 21.7 -> ~9.1 MB measured zlib, sqlite 1.28 -> 0.65);
  trade-off installed size grows / slower install.
- resConfigs limited to the 18 shipped locales (no bn shipped);
  compose-resource strings for all languages kept.
- Removed unused deps: material-kolor (ui, no imports), documentfile
  (android, no usage); ui-tooling-preview -> debugImplementation.
- Font subsetting tested: only ~45 KB total saving, skipped.
- README/docs download links -> releases/latest, stale MD5 removed.
- Version 0.3.1 / versionCode 5. Estimated APK ~23-28 MB.
  R8 runtime behaviour NOT proven until CI build + phone test
  (login, migration resume, scheduled backup, navigation).
- BUILT 2026-12-26: run #16 (b8e77b9, assembleRelease) produced no
  artifact; raised Gradle heap 2g -> 6g (dca1db5, gradle.properties,
  connector push approved) and run #17 succeeded in 6m24s:
  https://github.com/MDTowfiqul/our-cloud-storage/actions/runs/51965154047
  Artifact zip 15,447,488 B via nightly.link branch URL.
  OurCloudStorage-v0.3.1.apk = 16,028,410 bytes (15.3 MiB), down from
  v0.3.0 60,628,591 (73.6% smaller), md5
  1104fa922c18ea77b7f50bf396d5da05, sha256
  8ef10a5e04921c8020d4f45493fd1e4465085215c992a78784d7c023fd9a0b3d.
  aapt2: com.our.cloudstorage 0.3.1/versionCode 5, arm64-v8a,
  minSdk 26 targetSdk 37; apksigner v2 cert SHA-256
  5d4d20c7...639a88cf (pinned; installs over v0.3.0).
  Saved goals/our-cloud-storage-app/files/our-cloud-storage/.
  R8 runtime NOT phone-proven: login, migration resume, scheduled
  backup, navigation, playback need Towfiqul's phone test.

## v0.3.2 (source only, 2026-12-29) — Takeout scan zero fix
- Bug: user picked 5 real Takeout parts, scan found 0 photos/videos,
  Continue disabled, no reason shown. Root causes in code: planner only
  recognized the English "Google Photos" folder segment (localized
  exports fell through to ignore-everything), the Photos summary never
  showed ignoredEntries, and zip read failures / empty zips were
  swallowed as an empty scan.
- Planner: localized Google Photos folder names, plus content proof —
  media paired with sidecars / album metadata.json prove a Photos root
  in any language; evidence is global across parts (sidecar in another
  part still pairs). Other products (Mail/Drive) stay ignored.
  Album-vs-canonical under evidence roots uses metadata.json presence,
  so localized year/archive/trash folders stay canonical.
- Never silent zero: plan/summary carry totalEntries + topFolders;
  summary always shows scanned/ignored counts, and on zero shows a
  hint plus folders found inside. Zip scan now returns Result; empty
  or unreadable zips are errors with reasons, shown per file.
- Tests: localized layout via real reader, unknown-root evidence,
  other-products zero + diagnostics, cross-part sidecar pairing,
  no-prefix nested, unreadable/empty zip errors (both readers).
- Version 0.3.2 / versionCode 6. NOT pushed/built — awaiting his
  build confirmation.
- BUILT 2026-12-29: run #22 success (554420e):
  https://github.com/MDTowfiqul/our-cloud-storage/actions/runs/52554995610
  Runs #18-21 red at Unit tests: root cause compile error
  `photosRoots += emptyList()` (ambiguous +=, val reassignment) in
  TakeoutPlanner, found by standalone kotlinc compile; fixed to
  `photosRoots.add(emptyList())` (c070196). Also PlatformLog runCatching
  (Log stub crash in corrupt-zip test, 0fd05a2) and verbose test logging
  via tasks.withType<Test> (554420e; unitTests.all broke AGP9 config).
  Local .github/workflows/build.yml has unpushed diagnostics edits
  (--stacktrace + test-report artifact upload) — apply via browser or
  discard; not in repo.
  OurCloudStorage-v0.3.2.apk = 16,031,042 bytes, md5
  0078056f5a6150c66c20b3e831c7b7a1, sha256
  7129ffa5376a4527a5072ffb5b113096308bef79dae0f34fe41d803e1e25621c.
  Verified: com.our.cloudstorage 0.3.2/versionCode 6, arm64-v8a,
  minSdk 26 targetSdk 37, v2 signer cert SHA-256 5d4d20c7...639a88cf
  (pinned; installs over v0.3.1). Saved
  goals/our-cloud-storage-app/files/our-cloud-storage/.
  Real Takeout scan on his parts NOT phone-proven yet.

## v0.3.3 (source only, 2026-12-29) — Takeout partial-recognition honesty
- Bug: user's ~9 GB Takeout parts imported only 16 uploaded / 76 album
  copies / 0 failed, yet report said "Everything imported. It is safe to
  delete the Takeout zips...". safeToDeleteSource only checked failed/
  remaining; ignored/unrecognized entries were never accounted, report
  showed no scanned/ignored diagnostics, summary topFolders only on
  zero-result. Also uploadedBytes double-counted album-copy bytes.
- Planner: ignoredMediaEntries/Bytes/Folders tracked. Recognition
  broadened: ONE evidence folder now promotes its product parent
  (Takeout/<product>) to Photos root (was 2+; album-metadata-only
  evidence could leave canonical year folders ignored); sidecar body
  photoTakenTime proves a folder even when names don't pair; album
  metadata.json with albumData but unparseable title still evidence;
  nested folders under an evidence folder recognized; localized/Bengali
  year-folder names count as year evidence.
- Diagnostics frozen into MigrationOptions at start (no schema change);
  report shows unrecognized media count/bytes/folders and safe-to-delete
  requires sourceFullyRecognized (0 ignored media, 0 unreadable sources).
  Summary warns in red whenever ignored media > 0, with folders.
- Tests: lone-album-evidence promotion w/ Bengali year folder, ignored
  media accounting, sidecar-body proof, safe-to-delete gate.
- Version 0.3.3 / versionCode 7. NOT pushed/built — awaiting his
  build confirmation. Static checks only (no Java in VM).
