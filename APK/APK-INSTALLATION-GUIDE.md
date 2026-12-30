# WastickMaker v2.0 — Android APK Installation Guide

## APK Details
- **App Name:** WastickMaker
- **Package ID:** `com.aistudio.stickerstudioai.qwkzmp` (preserved so existing sticker packs upgrade cleanly without data loss)
- **Version:** `2.0` (Build `2`)
- **File:** `APK/app-debug.apk`
- **Minimum Android Version:** Android 7.0 (API 24)
- **Signing:** Signed debug APK (compatible for direct Android installation)

---

## How to Install on Android

1. Download or copy `APK/app-debug.apk` to your Android device.
2. Open the file from your **Files** app or browser downloads.
3. If prompted, tap **Settings** and enable **Install unknown apps** for the app you opened it from.
4. Tap **Install** (or **Update** if you already had Sticker Studio AI v1.0 installed — your existing stickers and packs are safely migrated via Room `MIGRATION_1_2`).
5. Tap **Open** to launch **WastickMaker**.

---

## What's New in WastickMaker v2.0

- **Redesigned Dark UI:** Obsidian dark theme (`#0A0912` / `#151322`) with purple, pink, and blue gradient accents across 5 bottom tabs: **Home**, **Create**, **AI Studio**, **My Packs**, and **Settings**.
- **Image to Sticker Packs (Offline Bulk Converter):** Select multiple photos (JPG, JPEG, PNG, WebP) at once using Android Photo Picker, apply Auto Square / Manual Crop / Fit Transparent, optional background removal, white sticker border thickness, and convert to compressed 512×512 WebP stickers (≤ 100 KB) — **zero API calls required**.
  - Supports **Create New Pack** (custom name, publisher, cover icon) and **Add to Existing Pack** (multi-select, WhatsApp 30-sticker slot check, SHA-256 duplicate prevention).
  - Real-time progress bar, per-item status, failed item retry, and quick **Add to WhatsApp**.
- **Direct Gemini REST API (No Firebase):** Firebase AI and App Check have been completely removed. AI Studio now connects directly to `generativelanguage.googleapis.com` using OkHttp.
- **Upgraded My Packs:** Sort packs by **Recent**, **Name A–Z**, or **Most Stickers**, plus search, WA Ready / Needs 3+ filters, rename, delete, and per-pack WhatsApp import buttons.

---

## Configuring Gemini AI (Optional)

All offline features (Sticker Editor, **Image to Sticker Packs**, My Packs, WhatsApp integration, Backup & Restore) work **without an API key**.

To enable **AI Studio** sticker generation:
1. Open **WastickMaker** → **Settings** → **Gemini API Configuration**.
2. Paste your Google Gemini API key (`AIza...`) obtained from Google AI Studio.
3. Tap **Save Key** (stored locally on your device in app-private DataStore).
4. Choose a model (default: `gemini-2.5-flash-image`) or enter a custom model ID and tap **Apply**.
5. Tap **Test Gemini Connection** to verify your key works.

> **Security Note:** Never hardcode a production Gemini API key inside source code or commit it to a repository. Packaged APKs can be decompiled, so keeping your key inside **Settings** on-device (rather than baked into `BuildConfig`) is safer for shared builds.

---

## Troubleshooting

- **"App not installed"**: If a previous APK was signed with a different keystore, uninstall the older build first (back up your stickers via Settings → Backup & Restore before uninstalling).
- **WhatsApp button disabled**: Each WhatsApp sticker pack requires **3 to 30** valid static stickers (512×512 WebP, ≤ 100 KB). Add more stickers to enable direct import.
- **AI generation returns 401/403**: Double-check your API key in Settings → Gemini API Configuration and tap **Test Gemini Connection**.
