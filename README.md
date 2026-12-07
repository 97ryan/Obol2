# Obol 2

**A minimalist, private, offline budget for Android.** Package ID `app.obol2`, so it installs alongside the original Obol. Free software under the GPLv3.

<!-- Badges: uncomment once published -->
<!-- [![F-Droid](https://img.shields.io/f-droid/v/app.obol2.svg)](https://f-droid.org/packages/app.obol2/) -->
[![Release](https://img.shields.io/github/v/release/97ryan/Obol2?include_prereleases&label=GitHub%20release)](https://github.com/97ryan/Obol2/releases)
[![CI](https://github.com/97ryan/Obol2/actions/workflows/ci.yml/badge.svg)](https://github.com/97ryan/Obol2/actions/workflows/ci.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1-overview-light.png" width="23%" alt="Overview">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2-periodic.png" width="23%" alt="Periodic expenses">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3-periodic-editor.png" width="23%" alt="Amortization editor">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5-overview-dark.png" width="23%" alt="Dark mode">
</p>

An *obol* was a small silver coin in ancient Greece, the everyday unit of spending. Obol the app helps you keep the everyday spending in check:

- **Monthly budget cap**: remaining balance, a pace marker and a month-end projection.
- **Simple or Detailed modes**: cashflow-only, or full categories with icons and colours. Switching never deletes data; Simple-mode items show as *Uncategorized*.
- **Amortized periodic expenses**: things you buy every *n* days/weeks/months/years are spread evenly into each month's budget. Logged lump-sum purchases are recorded but never double-counted.
- **Material You**: wallpaper colours, five curated palettes (Olive, Slate, Terracotta, Cobalt, Mono), light/dark/system and pure-black AMOLED.
- **Any currency**, formatted for your locale, with tabular numerals so figures line up.
- **Your data**: JSON backup/restore and CSV export/import through the system file picker.
- **Private by construction**: no `INTERNET` permission and no runtime permissions. The only manifest entry is AndroidX's app-private broadcast-guard permission. No Google Play Services, Firebase, analytics or proprietary SDKs.

## How amortization works

$$\text{Monthly cost} = \frac{\text{Total cost}}{\text{Interval in months}}$$

Days and weeks convert with the mean Gregorian month, $30.4375$ days ($365.25 / 12$). Example: $\$50$ every $3.5$ months $= \$14.29$/month.

The month's budget is then

$$\text{Spent} = \sum \text{one-off expenses} + \sum_{\text{active periodic}} \text{monthly cost}$$

When you **log a purchase** of a periodic item, it's stored as a transaction linked to that item. It shows up in your activity (it's real cash out) but is excluded from the budget total, because its cost is already being amortized.

All money is stored as integer cents (`Long`) and divided with `BigDecimal` using banker's rounding. There are no `Float`/`Double` values anywhere in the money maths.

## Building

Requirements: JDK 17+ and the Android SDK (API 36). Android Studio's bundled JDK works fine.

```bash
./gradlew assembleDebug
```

Run the tests (pure-Kotlin domain logic plus app unit tests):

```bash
./gradlew testDebugUnitTest :domain:test
```

Build a release APK (unsigned unless signing env vars are set; see below):

```bash
./gradlew assembleRelease
```

## Project structure

```
Obol2/
├── domain/                 Pure Kotlin (no Android): models, Money maths,
│   └── …/domain/           Amortization, BudgetCalculator, JSON/CSV codecs,
│                           repository interfaces. Fast JVM unit tests.
├── app/
│   ├── schemas/            Exported Room schemas (for reviewable migrations)
│   └── src/main/
│       ├── assets/changelog.json        In-app "What's new" content
│       ├── res/drawable/ic_launcher_*   Adaptive + monochrome vector icon
│       └── kotlin/app/obol/
│           ├── data/       Room (entities, DAOs), DataStore settings,
│           │               repositories, backup/import, changelog loader
│           ├── di/         Hand-rolled AppContainer (no DI framework)
│           └── ui/         Compose screens + ViewModels (MVVM, StateFlow)
│               ├── overview/  activity/  periodic/  transaction/
│               ├── settings/  categories/  changelog/  onboarding/
│               ├── components/  navigation/  theme/  util/
├── fastlane/metadata/      F-Droid store listing
└── .github/workflows/      ci.yml (every push) · release.yml (tags)
```

### Database schema (Room, v1)

| Table | Key columns |
|---|---|
| `categories` | `id`, `name`, `icon_key`, `color_index`, `sort_order`, `is_hidden` |
| `transactions` | `id`, `amount_cents`, `type` (EXPENSE/INCOME), `category_id` → categories (SET NULL), `date_epoch_day`, `note`, `created_at`, `periodic_expense_id` → periodic_expenses (CASCADE) |
| `periodic_expenses` | `id`, `name`, `total_cost_cents`, `category_id` → categories (SET NULL), `interval_value` (TEXT, exact decimal), `interval_unit`, `start_epoch_day`, `end_epoch_day`, `last_purchase_epoch_day` |

Deleting a category moves its items to *Uncategorized* (never deletes them). *Stopping* a periodic cost keeps its history; *deleting* it removes it and its logged purchases.

### Screenshots

The images above are rendered from the real app (real Room database and DataStore, seeded with a sample month) on the JVM with Robolectric. No emulator needed:

```bash
./gradlew testDebugUnitTest -Pobol.screenshots=true   # → app/build/screenshots/
```

CI runs this on every push and uploads the PNGs as the `screenshots` artifact.

## Releasing

1. Bump `versionCode` / `versionName` in `app/build.gradle.kts`.
2. Add an entry at the top of `app/src/main/assets/changelog.json` (a unit test checks it matches `versionName`) and a `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
3. Tag and push:

   ```bash
   git tag v1.0.0 && git push origin v1.0.0
   ```

`release.yml` runs the tests, builds the release APK, names it `Obol2-v1.0.0.apk` and publishes a GitHub Release with auto-generated notes.

### Signing (optional)

Add these repository secrets (*Settings → Secrets and variables → Actions*):

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | `base64 -w0 release.keystore` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias |
| `KEY_PASSWORD` | key password |

Without them the workflow still succeeds and publishes `Obol2-vX.Y.Z-unsigned.apk`. Android won't install an unsigned APK, so set the secrets before your first real release. Locally, export `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` to sign.

## F-Droid notes

- Only FOSS dependencies from Google Maven and Maven Central (AndroidX, Compose, Room, DataStore, kotlinx).
- `dependenciesInfo` and VCS info are excluded from the APK, and baseline-profile generation is disabled, for reproducible builds.
- Store metadata lives in `fastlane/metadata/android/`.

## CSV format

```
date,type,amount,currency,category,note,periodic_item
2026-12-01,expense,42.50,CAD,Food,Groceries,
```

On import, only `date` and `amount` are required; columns are matched by header name. A missing `type` means *expense*. Unknown categories are created, and a `periodic_item` matching an existing periodic cost links the row so it isn't double-counted.

## License

Copyright © 2026 the Obol contributors.

This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. See [LICENSE](LICENSE).
