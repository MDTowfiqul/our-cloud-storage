# Dr. Unslopovich's diagnosis — Our Cloud Storage v0.1.1

**Verdict:** A real drive app with honest numbers and excellent skeletons, whose empty screens lie when loading fails and whose upload button keeps moving one tab away.
**Stack:** Kotlin / Compose Multiplatform, Android arm64 (desktop code exists; Android judged here). Native-app profile.
**Reviewed:** First-run/onboarding, Home, Files, Gallery, About. Top tasks: (1) first login + drive creation + first upload; (2) returning user find/open/upload a file or photo fast, one thumb. From code + Towfiqul's About screenshot; no emulator/device screenshots, so Native fit / States / Access are estimated (`~`).
**Score: 14/24 — Admitted.** Task path 2 · Truth 2 · Native fit ~3 · States ~2 · Access ~3 · Specificity 2
**Performance:** Not profiled. Static leads are clean: lazy/paged lists everywhere, Coil thumbnails (no full-size decode for thumbs found), bounded `forEach` renders only.

**Case call: heavy — by the rule, not by looks.** The treatment rules call a case heavy when Task path or Truth scores 2 or less; both do. But this is *not* a visual rebuild: the brand, navigation, density, and most screens survive untouched. The heavy part is a short list of task/truth repairs plus one pass over the shared row/card components. If only the visual unslop is wanted, that part alone is a light treatment; the three Critical items should not wait for it either way.

Detector: `detect.js ui android --json --platform mobile` — 667 files, 4 findings, 1 verified real (minor), 3 false positives. This codebase is unusually clean by pattern-matching; the real problems are task-path and truthfulness issues a detector cannot see, plus the "new default" look (grey grouped cards + icon tiles + grey subtitles), which fires no rules here.

Path shorthand: `P/` = `ui/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/presentation/`.

## Critical

- `P/files/FilesScreen.kt:800` + `P/gallery/GalleryScreen.kt:932` — a paging refresh error with zero items renders as "Nothing here yet" / "No media". The app tells the user their drive is empty when loading failed. There is no `LoadState.Error` branch anywhere, and the `ErrorState` component exists but is never used. -> Add an error branch with retry on both screens, using `P/components/ErrorState.kt`.
- `P/onboarding/OnboardingScreen.kt` (whole flow) — no back handling; system Back on step 4 (code entry, mistyped number) exits the app instead of returning to the phone step. In a 7-step flow where the likeliest error is a wrong number or api_hash, this is the worst first-run friction. -> Back steps to the previous onboarding step, predictive-back friendly.
- `P/home/HomeScreen.kt:427-429` — the empty-state button labelled "Upload files" only switches to the Files tab, landing a brand-new user on a second empty screen. -> Wire it to the file picker (Files' own empty state already does this correctly), or relabel it honestly.

## Noticeable

- `P/gallery/GalleryScreen.kt:673-745,932-937` — Gallery has no upload and no search entry; its empty state has no action button. The photo screen offers no path to add a photo. -> At minimum give the empty state the Upload action; consider FAB/search (ask first).
- `P/home/HomeScreen.kt:180-240` — Home has no upload and no search; the landing screen is read-only, so the top task always starts with a tab switch. -> Add upload/search entry (ask first: frequently seen surface).
- `P/files/FilesScreen.kt:488-500,728-792` — upload is two taps inside the FAB menu, and the FAB auto-hides on scroll, so the primary action moves. -> Keep the menu if the three create actions justify it, but stop hiding the FAB (ask first).
- `P/home/components/CollectionRow.kt`, `P/components/GroupedList.kt`, `P/settings/SettingsClickRow.kt` — the new-default triad: every group in a rounded grey card, an icon in a tinted rounded square on Home rows, a grey subtitle under nearly every title repeating it ("Favorites / Files you starred", "Trash / Deleted files kept before removal"). This is what makes Home/About/Settings cover-the-logo-able as any monochrome drive or banking app. -> Subtitles must add a fact or go; drop icon tiles on collection rows; group with space and hairlines where the card adds nothing.
- `P/scaffold/NavigationPillItem.kt:50` — bottom-nav targets are ~40dp tall, under Android's 48dp floor, on the most-tapped control in the app. -> Raise pill height/padding to reach 48dp targets.
- `P/onboarding/steps/WelcomeStep.kt` — Welcome promises nothing about the API-keys wall on the next screen. -> One line: "You'll need free API keys from Telegram — about two minutes, once."
- `P/onboarding/components/OnboardingField.kt` — no keyboard submit action and no SMS autofill on the code field; the keyboard's action key does nothing. -> `ImeAction.Next/Done` wired to each step's primary button; autofill `contentType` on the code field.
- `P/settings/sections/AppearanceSection.kt:174-182` vs `P/theme/Theme.kt:72` — the "Pure black" toggle writes a preference the theme explicitly ignores; dark background is already pure black, so it can never do anything. A dead control is a small lie. -> Remove it (or implement it, but there is nothing to implement).
- `P/home/components/BackupCard.kt:102-145` — gradient hero card with icon tile occupies Home's top slot even when backup is healthy and idle; prime space spent reassuring. -> Shrink to a quiet status row when nothing needs action; keep the size when something does (ask first).

## Minor

- `P/onboarding/steps/BackupSetupStep.kt:71` — hardcoded English "Finish setup" / "Syncing your drive…" in an app shipping ~19 locales; also the vaguest button in the flow. -> Localize; "Open my drive".
- `P/onboarding/components/ToggleCard.kt` — only the switch toggles, not the row (Settings rows toggle whole-row). -> Make the card toggleable.
- `P/home/components/SectionHeader.kt:43-44` — grey section titles are the weakest hierarchy element; monochrome guidance says semibold, text colour, sentence case. -> Restyle.
- `P/settings/AboutSection.kt` — "Version 0.1.1" in primary white is metadata dressed as headline; long centred grey tagline duplicates the Source-code subtitle's attribution. -> Version in secondary; shorten tagline (ask first, it's his name on the door).
- About rows that leave the app (Source/Telegram/SupportKori) look identical to in-app rows. -> Small open-in-new affordance.
- `strings.xml:1038` — fallback "Something went wrong" has no next step (the detector's one real hit; the other ~28 error strings are specific and good). -> Add "Try again. If it keeps happening, check your connection."
- `P/theme/Type.kt` — no tabular figures, so storage/transfer numbers jitter as they update; no monospace for api_id/hash fields. -> `tnum` on numeric styles; mono on credential fields.
- `P/gallery/GalleryScreen.kt:539-540` — All/Photos/Videos/Albums tabs auto-hide on scroll, moving a primary control. -> Keep tabs pinned or hide only the top bar.

## Ask first

- Upload/search on Home; Gallery FAB; Files FAB menu/hide behaviour; pill-bar icon behaviour (unselected tabs are text-only — unusual, arguably distinctive); explicit consent line before the app auto-creates the Telegram channel during onboarding (currently honest copy explains it *after*); BackupCard size when healthy; About tagline/version emphasis. Each changes a frequently used control, navigation feel, or a product decision.

## Waived (brand wins)

- Monochrome black/white palette with a single black/white accent, and Plus Jakarta Sans replacing system type — Towfiqul's chosen brand; the monochrome style waives exactly these two tells.
- Original cloud/plane icon; rounder Telistore-style radii (8/14/20/28/36dp, grouped-list 24/6dp).
- Liquid glass exists but is opt-in and off by default; not flagged.

## Worth keeping

- Onboarding copy and structure: specific, honest ("Your keys stay on this device, encrypted"), guide dialog for API keys, QR and proxy fallbacks, skippable permissions.
- Real numbers everywhere; no invented stats, no social proof, no buzzwords (no seamless/effortless/supercharge anywhere); buttons are verbs.
- Layout-matched skeletons on Home/Files/Gallery instead of spinners; pull-to-refresh; offline shown as status, not a blocking screen.
- Files/Gallery density and drive-specific affordances: breadcrumbs, day headers, date-labelled fast scroller, drag-select, pinch zoom. These screens could not belong to another app.
- Contrast is genuinely good: secondary text 7–10:1 in both modes (grey-on-black is *not* a problem here); icon buttons labelled; heading semantics; sentence-case section titles — no tracked caps anywhere.
- Adaptive navigation: bottom bar on phones, rail on wide windows, edge-to-edge with insets done properly. No drawer, no hamburger, no website-in-a-phone.

## Not checked

- Running app (no emulator/device): visual fit, gesture feel, pill-bar target feel, largest-text clipping, TalkBack order, light/dark rendering beyond token maths.
- Performance profiling (static leads only).
- Screens outside scope: Preview, Transfers, Search, Channels, Settings sections beyond About/Appearance, desktop/TV layouts.
- Whether paging refresh errors actually occur with the local-DB source; the code path exists regardless.

## Direction (heavy case, five lines — for approval before any edit)

- **Product.** Towfiqul's own cloud drive: files in his private Telegram channel, under his control, no subscription.
- **Use.** One thumb, many times a day, often on mobile data in Bangladesh: find a file, upload a photo, check backup is safe. Density and truth over decoration.
- **Character.** Exact, calm, a little dry. Numbers are real, errors say what happened, nothing performs.
- **The bright spot.** The content itself — photos in Gallery, recents on Home — and one honest status line for backup. Everything else stays grey and quiet.
- **Signature.** The cloud-and-plane mark plus the grouped-list corner morph, kept; the signature is *restraint with real data*, not another card style.

## Concrete fix list (mapped, in treatment order — no edits made)

**Pass 1 — Truth & task repairs (Critical + dead controls)**
1. `P/files/FilesScreen.kt` + `P/gallery/GalleryScreen.kt`: `LoadState.Error` branch -> `P/components/ErrorState.kt` with retry; empty state only when load succeeded with zero items.
2. `P/onboarding/OnboardingScreen.kt`: `BackHandler` stepping back through `OnboardingStep`s.
3. `P/home/HomeScreen.kt:429`: empty-state action opens the upload picker (reuse Files' `onPickUploads` path).
4. `P/settings/sections/AppearanceSection.kt`: delete Pure black toggle (+ pref if unused elsewhere).
5. `strings.xml:1038`: fallback error gains a next step.

**Pass 2 — Reachability (after ask-first answers)**
6. Gallery empty-state Upload action (`P/gallery/GalleryScreen.kt:932`); Home/Gallery upload+search entries if approved.
7. `P/files/FilesScreen.kt`: stop FAB auto-hide; `P/gallery/GalleryScreen.kt`: stop tab auto-hide.
8. `P/scaffold/NavigationPillItem.kt` + `FloatingNavigationBar.kt`: 48dp targets.
9. `P/onboarding/`: Welcome API-keys line; `ImeAction` + code autofill in `OnboardingField.kt`; whole-row `ToggleCard`; localize `BackupSetupStep.kt:71`.

**Pass 3 — The §6 pass (tokens/shared components first)**
10. Subtitle audit in `SettingsClickRow` call sites + `CollectionRow`: keep only subtitles that add a fact (offline bytes, active transfers, "once a day", bKash/Nagad); delete the rest.
11. `P/home/components/CollectionRow.kt`: remove tinted icon tiles (plain icon, text colour, like About rows already do).
12. `P/components/GroupedList.kt` usage review: keep for Settings/About grouping; on Home, collections become plain rows with hairlines if approved.
13. `P/home/components/SectionHeader.kt`: semibold, text colour. `P/theme/Type.kt`: tabular figures. `P/home/components/BackupCard.kt`: quiet state when healthy (if approved).

**Pass 4 — Details**
14. About external-link affordance; version secondary; tagline trim (if approved).

Estimated effort: Pass 1 ≈ half a day; Pass 2 ≈ half a day; Pass 3 ≈ one day (mostly deletions); Pass 4 ≈ an hour. Verification needs device screenshots (light/dark, largest text) — Towfiqul's phone or an emulator pass — plus detector re-run (must stay at the one fixed string).
