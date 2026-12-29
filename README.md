<div align="center">

# Policy Safeguard for Android — v1.0.0

**Native Kotlin + Jetpack Compose Context-Aware Terms & Privacy Policy Threat Analyzer**

*Floating "Analyze Policy" pill across apps & browsers · Quick Settings Tile · Share Sheet · Screenshot OCR · 100% On-Device 42-Rule Engine · Friendly AI in English, తెలుగు & हिन्दी · Shareable PNG Report Cards*

![Version](https://img.shields.io/badge/Release-v1.0.0-4F46E5?style=for-the-badge)
![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Rules](https://img.shields.io/badge/On--Device%20Rules-42-4F46E5?style=for-the-badge)
![Languages](https://img.shields.io/badge/AI%20Languages-EN%20%C2%B7%20%E0%B0%A4%E0%B1%86%E0%B0%B2%E0%B1%81%E0%B0%97%E0%B1%81%20%C2%B7%20%E0%A4%B9%E0%A4%BF%E0%A4%A8%E0%A5%8D%E0%A4%A6%E0%A5%80-0F172A?style=for-the-badge)

<br />

<a href="https://github.com/LaxmiGunaShekar/policy-safeguard-mobile/releases/download/v1.0.0/PolicySafeguard-v1.0.0.apk">
  <img src="https://img.shields.io/badge/DOWNLOAD%20APK-v1.0.0%20(12.1%20MB)-10B981?style=for-the-badge&logo=android&logoColor=white" alt="Download APK v1.0.0" />
</a>
&nbsp;
<a href="https://github.com/LaxmiGunaShekar/policy-safeguard-mobile/releases/latest">
  <img src="https://img.shields.io/badge/GitHub-Releases-0F172A?style=for-the-badge&logo=github&logoColor=white" alt="GitHub Releases" />
</a>
&nbsp;
<a href="https://github.com/LaxmiGunaShekar/policy-threat-analyzer">
  <img src="https://img.shields.io/badge/Desktop%20Companion-Chrome%20MV3-6366F1?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Desktop Chrome Extension" />
</a>

</div>

---

## Resource Links

| Resource | Link | Description |
| :--- | :--- | :--- |
| **Android APK (v1.0.0)** | [Download PolicySafeguard-v1.0.0.apk](https://github.com/LaxmiGunaShekar/policy-safeguard-mobile/releases/download/v1.0.0/PolicySafeguard-v1.0.0.apk) | Direct sideloadable Android installer (`12.12 MB`, Android 8.0+) |
| **All Releases** | [GitHub Releases](https://github.com/LaxmiGunaShekar/policy-safeguard-mobile/releases) | Version history, release notes, and APK checksums |
| **Desktop Companion** | [policy-threat-analyzer](https://github.com/LaxmiGunaShekar/policy-threat-analyzer) | Chrome MV3 extension + FastAPI backend (v3.1) |
| **Free Gemini API Key** | [Google AI Studio](https://aistudio.google.com/) | Get a free-tier `GEMINI_API_KEY` (no paid plan required) |
| **Android Studio** | [developer.android.com/studio](https://developer.android.com/studio) | Required only if building from source |
| **Report an Issue** | [GitHub Issues](https://github.com/LaxmiGunaShekar/policy-safeguard-mobile/issues) | Bug reports, feedback, and feature ideas |

### APK Checksum (`v1.0.0` Release Build)

| Field | Value |
| :--- | :--- |
| **File** | `PolicySafeguard-v1.0.0.apk` |
| **Size** | `12.12 MB` (`12,710,532` bytes) |
| **Min Android** | Android 8.0 (`API 26`) — Target `API 37` |
| **SHA-256** | `0F1C2BA10D8C432B5227048049310E9C7A737E8A6C7CF530EEC70C5507AC3453` |

---

## Table of Contents

- [Why a Native Android App?](#why-a-native-android-app)
- [Key Features](#key-features)
- [Multilingual Human-First AI](#multilingual-human-first-ai)
- [System Architecture](#system-architecture)
- [3-Tier Smart AI Fallback](#3-tier-smart-ai-fallback)
- [Context-Aware Scoring & 42 Rules](#context-aware-scoring--42-rules)
- [Install via APK (Quick Sideload)](#install-via-apk-quick-sideload)
- [First-Time Setup on Phone](#first-time-setup-on-phone)
- [Build From Source (Android Studio)](#build-from-source-android-studio)
- [Project Structure](#project-structure)
- [Testing & Verification](#testing--verification)
- [Security & Academic Demo Notes](#security--academic-demo-notes)
- [Changelog & Roadmap](#changelog--roadmap)

---

## Why a Native Android App?

**Chrome on Android does not support desktop Chrome extensions.** Rather than leaving mobile users unprotected, **Policy Safeguard for Android** uses native Android APIs to bring instant, one-tap Terms & Privacy analysis across **browsers, consent modals, WebViews, and apps**:

- **No laptop required** — the full **42-rule Context-Aware Risk Engine**, **Negation Filter**, and **GDPR/CCPA/DPDPA Checklist** run **100% on-device in Kotlin**.
- **Works even without a paid AI plan** — supports Google AI Studio's free tier directly, an optional FastAPI backend, or a built-in **100% offline summary fallback**.
- **Explains legalese like a helpful friend** — in **English**, **తెలుగు (Telugu)**, or **हिन्दी (Hindi)**.

---

## Key Features

| Feature | How It Helps |
| :--- | :--- |
| **All-Window Accessibility Scanner** | Scans *all* interactive windows (including popup Terms dialogs, bottom sheets, and WebViews) using `flagIncludeNotImportantViews`, max-wait `600ms` throttling (zero 10-second stalls), and fast `180ms` screen-change detection. |
| **Draggable Floating Pill** | Shows a sleek Obsidian Slate **Analyze Policy** pill right over policy pages, stays steady while scrolling, and hides instantaneously (`0ms`) inside Policy Safeguard itself or on the Home launcher. |
| **Quick Settings Tile (`Scan Policy`)** | Swipe down your notification shade and tap **Scan Policy** on *any* screen — including short consent screens or apps where the pill was dismissed. |
| **Android Share Sheet (`ACTION_SEND`)** | Share any URL, copied policy text, or Terms screenshot from Chrome, Play Store, or PDF viewers straight into Policy Safeguard. |
| **4 In-App Scan Modes** | **Paste Text** · **Scan URL** (HTML boilerplate stripped) · **Screenshot OCR** (Gemini Vision) · **Demo Loan App** (instant live demo sample). |
| **Color-Highlighted Clauses** | Expandable accordion cards with live keyword search, severity filter pills (`Critical` / `Warning` / `Info`), context notes, and **red/yellow/green inline highlights** matching desktop v3.1. |
| **Full-Screen Settings & Live Tests** | Dedicated **Settings & AI Engine** screen with language selector, eye toggle, model chips, and live **`Test Gemini Key`** / **`Test Backend Connection`** diagnostics. |
| **Shareable PNG Report Card** | Renders a crisp `1080px`-wide dynamic-height visual card via Android `Canvas` (never clips or overlaps!) and shares straight to WhatsApp, Gmail, or Gallery via `FileProvider`. |
| **Local History & Policy Diff** | Stores up to 30 recent scans locally on device and highlights score changes (`was 50 -> 75 (+25 pts)`) on re-scans. |

---

## Multilingual Human-First AI

Most users ignore Privacy Policies because legalese is exhausting. Policy Safeguard's prompt instructs Gemini to act like a **warm, smart, trustworthy friend** — explaining what *actually happens to your phone, contacts, photos, location, or bank account* in simple everyday words (instead of cold legal jargon).

Choose your preferred **AI Explanation Language** in **Settings → AI Explanation Language**:

| Language | Script | Style |
| :--- | :--- | :--- |
| **English** *(default)* | Latin | Friendly, plain everyday English |
| **తెలుగు (Telugu)** | తెలుగు | Natural conversational Telugu (meaning-first, not word-for-word translation) |
| **हिन्दी (Hindi)** | देवनागरी | Natural conversational Hindi (meaning-first, not word-for-word translation) |

Both **AI Lawyer** (structured verdict, summary, top red flags, missing protections, good signs) and **Ask** (multi-turn Q&A chat) adapt automatically to your chosen language.

---

## System Architecture

```mermaid
flowchart TB
    subgraph Entry["Android Entry Points"]
        ACC["Accessibility Service\n(All Windows + Max-Wait Throttle)"]
        PILL["Floating Obsidian Pill\n(SYSTEM_ALERT_WINDOW)"]
        TILE["Quick Settings Tile\n(Scan Policy)"]
        SHARE["Android Share Sheet\n(URL · Text · Screenshot)"]
        HOME["Home Scan Modes\n(Paste · URL · OCR · Demo)"]
    end

    subgraph Engine["100% On-Device Kotlin Engine"]
        CTX["ContextProfiler\n(8 App Categories)"]
        RE["RiskEngine\n(42 Rules + Negation Filter)"]
        CMP["Compliance\n(8 GDPR / CCPA / DPDPA Checks)"]
        STORE["LocalStore\n(SharedPreferences History & Diff)"]
    end

    subgraph AI["3-Tier Smart AI Service"]
        T1["Tier 1: Free Gemini API\n(JSON Mode + Multi-Model Fallback + OCR)"]
        T2["Tier 2: FastAPI Backend\n(Optional Laptop/Cloud URL)"]
        T3["Tier 3: Offline Extractive\n(Rule Summary + Sentence Q&A)"]
    end

    subgraph UI["Jetpack Compose Edge-to-Edge UI"]
        TABS["5-Tab Report Screen\n(Overview · Clauses · AI · Ask · Checklist)"]
        SET["Full-Screen Settings\n(Language · API Tests · Pill Controls)"]
        PNG["ReportCardRenderer\n(Dynamic PNG + Native Share Sheet)"]
    end

    ACC --> PILL --> RE
    TILE --> ACC
    SHARE --> RE
    HOME --> RE
    CTX --> RE
    RE --> CMP
    RE --> STORE
    RE --> TABS
    SET --> AI
    TABS --> AI
    T1 -.->|"Fallback"| T2 -.->|"Fallback"| T3
    TABS --> PNG
```

---

## 3-Tier Smart AI Fallback

| Tier | Mode | Requirement | What It Powers |
| :---: | :--- | :--- | :--- |
| **Tier 1** | **Direct Gemini API** *(Recommended)* | Free `GEMINI_API_KEY` from [Google AI Studio](https://aistudio.google.com/) | Structured JSON **AI Lawyer**, multilingual **Ask** Q&A, **Screenshot OCR** (Vision), automatic failover across `gemini-3.5-flash-lite` → `gemini-3.1-flash-lite` → `gemini-3.6-flash` → `gemini-3.5-flash` → `gemini-3.7-flash` |
| **Tier 2** | **Optional FastAPI Backend** | Running your [desktop backend](https://github.com/LaxmiGunaShekar/policy-threat-analyzer) over Wi-Fi (`--host 0.0.0.0 --port 8000`) or cloud | Routes **AI Lawyer** & **Ask** through the server so your API key never leaves the PC/cloud |
| **Tier 3** | **Offline On-Device Mode** | None — **works in airplane mode** | Always-available structured rule summary + keyword-ranked sentence retrieval Q&A, clearly labeled with exact fallback diagnostics |

---

## Context-Aware Scoring & 42 Rules

Every scan detects one of **8 app/website profiles** (`Lending & Finance`, `Video/Voice & Media`, `Maps/Travel & Delivery`, `Health & Wellness`, `E-Commerce`, `Social Media`, `Productivity/SaaS`, `General`) and adjusts clause severity by proportionality:

- Active camera/mic on a **Video Call** app → downgraded to **Info**
- Camera/mic or contacts/SMS on a **Lending & Finance** app → **Critical** (+5 context weight)
- `background` / `continuous` / `persistent` / `without consent` qualifiers → **never downgraded**
- Anonymized/aggregated data (`DATA_SELL_002`), legal/court compliance (`DATA_SELL_006`), liability caps (`WAIVER_003`), and COPPA safeguards (`CHILD_002`) → **never escalated to Critical**

**Score Thresholds** *(deduplicated by unique category, capped at 100)*:
- **`0–25` SAFE** · **`26–55` CAUTION** · **`56–100` DANGEROUS**

**12 Risk Categories (`42` compiled regex rules):**
Data Selling (6) · Contact List Access (4) · Auto-Debit & Financial Penalties (5) · Location Tracking (4) · Camera & Microphone Access (4) · Indefinite Data Retention (3) · Waiver of Legal Rights (3) · Unilateral Policy Changes (2) · Arbitrary Account Termination (2) · Children's Data Collection (2) · Biometric Data Collection (2) · Cross-Device Tracking (5)

**8 GDPR / CCPA / India DPDPA Compliance Checks:**
No Data Selling Pledge · Data Deletion / Erasure Right · Encryption Safeguards · Privacy / DPO Contact · Advance Notice for Policy Changes · Children's Privacy Safeguard · Cookie / Marketing Opt-Out · Regulatory Framework Mentioned

---

## Install via APK (Quick Sideload)

1. Tap **[Download PolicySafeguard-v1.0.0.apk](https://github.com/LaxmiGunaShekar/policy-safeguard-mobile/releases/download/v1.0.0/PolicySafeguard-v1.0.0.apk)** on your Android phone.
2. Open the downloaded file — if prompted, allow **Install unknown apps** for your browser/file manager.
3. Tap **Install** and open **Policy Safeguard**.

*(Optional: verify integrity with `Get-FileHash PolicySafeguard-v1.0.0.apk -Algorithm SHA256` on Windows or `sha256sum PolicySafeguard-v1.0.0.apk` on Linux/macOS.)*

---

## First-Time Setup on Phone

1. On the Home screen, tap **Enable** next to **Accessibility Scanner** → enable *Policy Safeguard Scanner*.
2. Tap **Enable** next to **Floating Pill Overlay** → allow *Display over other apps*.
3. *(Optional)* Swipe down **Quick Settings**, tap the **edit/pencil** icon, and add the **Scan Policy** tile.
4. Tap the **gear icon** (top-right inside Policy Safeguard) → **Settings & AI Engine**:
   - Select your **AI Explanation Language** (**English**, **తెలుగు**, or **हिन्दी**).
   - Paste your free **`GEMINI_API_KEY`** into **Tier 1** → tap **`Test Gemini Key`** → wait for green **`Connected`**.
   - *(Or enter your PC/cloud FastAPI URL in **Tier 2** and tap **`Test Backend Connection`**.)*
   - Tap **Save Settings**.

---

## Build From Source (Android Studio)

```bash
git clone https://github.com/LaxmiGunaShekar/policy-safeguard-mobile.git
cd policy-safeguard-mobile
```

1. Open the folder in **Android Studio** (tested with Android Studio 2026.2.3, Gradle 9.6.0, AGP 9.0.1, OpenJDK 25, `compileSdk = 37`, `minSdk = 26`).
2. Wait for **Gradle Sync** to complete.
3. Connect your Android phone with **USB Debugging** enabled and press **Run (▶)**.
4. To build an APK from PowerShell:
   ```powershell
   .\gradlew.bat assembleDebug
   ```

---

## Project Structure

```text
policy-safeguard-mobile/
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradle/libs.versions.toml
└── app/
    ├── build.gradle.kts
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/
        │   │   ├── xml/accessibility_service_config.xml
        │   │   ├── xml/file_paths.xml
        │   │   ├── drawable/ic_shield_badge.xml
        │   │   └── values/{strings,themes}.xml
        │   └── java/com/policysafeguard/mobile/
        │       ├── PolicySafeguardApp.kt
        │       ├── MainActivity.kt              # Share Sheet, Edge-to-Edge, Navigation
        │       ├── model/Models.kt              # Data models & AppLanguage enum
        │       ├── engine/                      # 100% On-Device Kotlin Engine
        │       │   ├── RiskCategories.kt
        │       │   ├── RiskRules.kt             # 42 regex rules
        │       │   ├── ContextProfiler.kt       # 8 profiles & proportionality guards
        │       │   ├── Compliance.kt            # 8 GDPR / CCPA / DPDPA checks
        │       │   └── RiskEngine.kt            # Negation & contrast filtering
        │       ├── data/
        │       │   ├── LocalStore.kt            # Settings, language & scan history
        │       │   ├── UrlPolicyFetcher.kt      # HTML fetch & boilerplate cleaner
        │       │   └── HybridAiService.kt       # 3-Tier AI, JSON mode, OCR & diagnostics
        │       ├── service/
        │       │   ├── PolicyAccessibilityService.kt # All-window scanner + max-wait throttle
        │       │   ├── FloatingPillOverlay.kt        # Draggable Obsidian floating pill
        │       │   └── PolicyTileService.kt          # Quick Settings Tile
        │       ├── export/
        │       │   └── ReportCardRenderer.kt         # Dynamic PNG card + Share Sheet
        │       └── ui/
        │           ├── theme/Theme.kt
        │           ├── MainViewModel.kt
        │           ├── components/{ScoreRing,InputSheets}.kt
        │           └── screens/{HomeScreen,ReportScreen,SettingsScreen}.kt
        └── test/java/com/policysafeguard/mobile/
            └── RiskEngineTest.kt                # 11 JUnit tests
```

---

## Testing & Verification

Run unit tests and assemble the debug APK:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

Verified test coverage in [RiskEngineTest.kt](app/src/test/java/com/policysafeguard/mobile/RiskEngineTest.kt):
- All **42 unique rules** integrity check
- Predatory loan app detection (`lending_finance`, `DANGEROUS`)
- Negation filtering & **contrast-negation pivot** detection
- Context downgrading (`communication_media`) & upgrading (`lending_finance`)
- Non-escalating anonymized disclosures (`DATA_SELL_002`)
- User account deletion false-positive filtering (`TERM_001`)
- All **8 GDPR / CCPA / DPDPA compliance checks**
- Resilient fenced & truncated Gemini JSON recovery
- `AppLanguage` resolution (`en`, `te`, `hi`)

---

## Security & Academic Demo Notes

- **Academic / Major Project Demo:** Designed for direct APK sideloading and live demonstration. Google Play tightly restricts `AccessibilityService` and `SYSTEM_ALERT_WINDOW` permissions for consumer listings.
- **Protected Apps (`FLAG_SECURE` / `accessibilityDataSensitive`):** Banking and UPI apps on Android 14+ may block *all* accessibility readers for anti-fraud protection. On those screens, use the **Share Screenshot → Policy Safeguard** OCR workflow.
- **Privacy First:** API keys entered in Settings stay strictly in app-private `SharedPreferences` on your device and are never committed to Git.

---

## Changelog & Roadmap

### `v1.0.0` (Initial Public Release)
- Full 42-rule Context-Aware Kotlin Risk Engine + Negation Filter + 8-point GDPR/CCPA/DPDPA checklist
- All-window Accessibility Scanner, draggable Obsidian Floating Pill, instant `0ms` hide inside own app/launcher, max-wait throttling
- Quick Settings Tile (`Scan Policy`), Android Share Sheet (`URL` / `Text` / `Screenshot`)
- 3-Tier Hybrid AI (`Gemini` JSON mode + fallback chain → `FastAPI` → `Offline`) + live connection tests
- Friendly human-first explanations in **English**, **తెలుగు (Telugu)**, and **हिन्दी (Hindi)**
- 5-tab Edge-to-Edge Compose UI with highlighted excerpts + dynamic-height PNG Report Card sharing

### Future Roadmap
- [ ] Play Store signed release build & automated GitHub Actions APK releases
- [ ] On-device ML Kit OCR fallback (works without Gemini key for screenshots!)
- [ ] More regional languages (Tamil, Kannada, Malayalam, Marathi)
- [ ] Side-by-side policy version diff highlighting added/removed clauses

---

<div align="center">

Built by **[LaxmiGunaShekar](https://github.com/LaxmiGunaShekar)** · **Policy Safeguard Mobile v1.0.0**

Companion Desktop Extension: **[policy-threat-analyzer](https://github.com/LaxmiGunaShekar/policy-threat-analyzer)**

</div>
