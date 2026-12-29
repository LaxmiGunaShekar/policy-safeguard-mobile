<div align="center">

# Policy Safeguard for Android

**Native Kotlin + Jetpack Compose Context-Aware Terms & Privacy Policy Threat Analyzer**

*Floating "Analyze Policy" pill across ANY Android app · Share Sheet · Screenshot OCR · 100% On-Device 42-Rule Engine · 3-Tier Free AI Fallback · Shareable PNG Report Cards*

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Rules](https://img.shields.io/badge/On--Device%20Rules-42-4F46E5?style=for-the-badge)
![Companion](https://img.shields.io/badge/Desktop%20Companion-Chrome%20MV3-0F172A?style=for-the-badge)

</div>

---

> Companion Android repository to **[Policy Safeguard Desktop (`policy-threat-analyzer`)](https://github.com/LaxmiGunaShekar/policy-threat-analyzer)** — kept in a completely separate repo and codebase.

## Why a Native Android App?

Chrome on Android does **not** support desktop Chrome extensions. Instead of settling for a limited web page, **Policy Safeguard Mobile** uses native Android APIs to bring the exact same one-tap protection across **every app on your phone**:

- **Accessibility Service + Draggable Floating Pill** — detects Privacy Policy and Terms screens inside loan apps, shopping apps, and browsers, displaying a sleek dark **Analyze Policy** pill right over the screen.
- **Android Share Sheet (`ACTION_SEND`)** — share any policy link, copied text, or Terms screenshot from Chrome, Play Store, or PDF viewers straight into the app.
- **4 Scan Modes:** Live On-Screen Pill · **Paste Text** · **URL Scanner** · **Screenshot OCR** (via Gemini Vision) — plus a one-tap **Demo Loan App** sample!
- **100% On-Device Risk Engine:** Full **42 regex rules**, **8 app context profiles**, **negation & user-rights filtering**, and **8 GDPR/CCPA/DPDPA compliance checks** run locally in milliseconds — zero server or internet required.
- **3-Tier Smart AI Fallback (No Paid Subscription Required!):**
  1. **Tier 1:** Direct free-tier **Google Gemini API key** (stored locally on device) with automatic multi-model fallback (`gemini-3.5-flash-lite` → `gemini-3.1-flash-lite` → `gemini-3.6-flash` → `gemini-3.5-flash` → `gemini-3.7-flash`).
  2. **Tier 2:** Optional **FastAPI Backend URL** (e.g., your laptop Wi-Fi IP `http://192.168.x.x:8000` or cloud deploy).
  3. **Tier 3:** **Offline On-Device Fallback** — structured summary from rule findings + keyword-ranked sentence retrieval Q&A, clearly labeled `ON-DEVICE MODE`.
- **5-Tab Obsidian Slate UI:** `Overview` · `Clauses` (search + filters + accordions) · `AI Lawyer` · `Ask` (multi-turn chat) · `Checklist` (GDPR / CCPA / India DPDPA).
- **High-DPI PNG Visual Report Card:** Generates a crisp 1080px-wide dynamic-height PNG card via Android `Canvas` and opens the native Share Sheet (WhatsApp, Gmail, Gallery).

---

## Architecture

```mermaid
flowchart TB
    subgraph Triggers["Android Entry Points"]
        ACC["Accessibility Service\n(Auto-detects policy screens)"]
        PILL["Floating Obsidian Pill\n(SYSTEM_ALERT_WINDOW)"]
        SHARE["Android Share Sheet\n(URL · Text · Screenshot)"]
        HOME["Home Screen Modes\n(Paste · URL · OCR · Demo)"]
    end

    subgraph Engine["100% On-Device Kotlin Engine"]
        CTX["ContextProfiler\n(8 App Categories)"]
        RE["RiskEngine\n(42 Rules + Negation Filter)"]
        CMP["Compliance\n(8 GDPR / CCPA / DPDPA Checks)"]
        STORE["LocalStore\n(History · Policy Diff · Settings)"]
    end

    subgraph AI["3-Tier Smart AI Service"]
        T1["Tier 1: Free Gemini API\n(Multi-Model Fallback + Vision OCR)"]
        T2["Tier 2: FastAPI Backend\n(Optional Laptop/Cloud URL)"]
        T3["Tier 3: Offline Extractive\n(Rule Summary + Sentence Q&A)"]
    end

    subgraph UI["Jetpack Compose UI & Export"]
        TABS["5-Tab Report Screen\n(Overview · Clauses · AI · Ask · Checklist)"]
        PNG["ReportCardRenderer\n(High-DPI PNG + FileProvider Share)"]
    end

    ACC --> PILL --> RE
    SHARE --> RE
    HOME --> RE
    CTX --> RE
    RE --> CMP
    RE --> STORE
    RE --> TABS
    TABS --> AI
    T1 -.->|"Fallback"| T2 -.->|"Fallback"| T3
    TABS --> PNG
```

---

## Setup & Build in Android Studio

1. **Clone the repository:**
   ```bash
   git clone https://github.com/LaxmiGunaShekar/policy-safeguard-mobile.git
   ```
2. **Open `policy-safeguard-mobile` in Android Studio** (tested with Android Studio 2026.2.3, AGP 9.0.1, compileSdk 37, minSdk 26).
3. Wait for **Gradle Sync** to finish (it generates/downloads the Gradle wrapper and dependencies automatically).
4. **Run on a real Android phone (recommended for Floating Pill + Accessibility demo):**
   - Enable **Developer Options → USB Debugging** on your phone.
   - Connect via USB and click **Run (▶)** in Android Studio.
5. **Enable live protection (one-time on phone):**
   - Inside Policy Safeguard Home → tap **Enable** next to **Accessibility Scanner** and turn on *Policy Safeguard Scanner*.
   - Tap **Enable** next to **Floating Pill Overlay** and allow *Display over other apps*.
6. *(Optional)* Tap the **Settings** gear icon to add a free Google AI Studio `GEMINI_API_KEY` (for Tier 1 Gemini AI + Screenshot OCR) or your laptop's FastAPI URL (Tier 2).

---

## Running Unit Tests

In Android Studio, right-click `app/src/test/java/com/policysafeguard/mobile/RiskEngineTest.kt` → **Run 'RiskEngineTest'**, or via terminal once Gradle wrapper is synced:

```bash
./gradlew testDebugUnitTest
```

Covers all **42 unique rules**, predatory loan detection, negation filtering, contrast-negation tricks, `communication_media` vs `lending_finance` proportionality adjustments, non-escalating anonymized disclosures (`DATA_SELL_002`), user account deletion filtering (`TERM_001`), and all 8 GDPR/CCPA/DPDPA compliance checks.

---

## Security & Demo Notes

- Designed specifically for **academic / Major Project demos** (sideloaded APK). Google Play tightly restricts `AccessibilityService` and `SYSTEM_ALERT_WINDOW` for consumer listings.
- API keys entered in Settings are stored strictly in app-private `SharedPreferences` on your device — **never committed to Git**.
- `local.properties`, `.gradle/`, `build/`, APKs, and keystores are excluded via `.gitignore`.

---

<div align="center">

Built by **[LaxmiGunaShekar](https://github.com/LaxmiGunaShekar)** · **Policy Safeguard Mobile**

</div>
