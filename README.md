# AidLine — Native Android Application

AidLine is an offline-first Philippine emergency response, clinical first-aid reference, and 72-hour household disaster preparedness app built natively in **Kotlin**, **Jetpack Compose**, and **Material 3** (minSdk 26 / Android 8.0+).

## Features Implemented (All 16 Approved Screens)

1. **Emergency Home** — App branding, live offline-ready badge, immediate 911 confirmation panel, 2x2 quick access grid, live 72-hour kit progress tracker, continue-learning card, and persistent 4-tab navigation.
2. **Confirm 911 Call** — Confirmation-first national emergency hotline screen before native dialer handoff (never places automatic calls).
3. **First Aid Guides** — All 10 first-aid topics (Severe bleeding, Burns, Choking, CPR and cardiac emergency, Sprains and strains, Nosebleeds, Fainting, Seizures, Heat-related illness, Suspected fractures) with live search and category filters (`All topics`, `Injury`, `Medical`).
4. **Guide Detail** — Scene-safety callout, numbered step-by-step reference, escalation warning signs, source metadata & review date, and one-tap Room offline snapshot saving.
5. **FirstAid AI Assistant (Track A)** — Bounded educational first-aid Q&A powered by Gemini via Firebase AI Logic with quick-prompt chips, multi-turn conversation history, and emergency escalation reminders.
6. **FirstAid AI Response** — Live streaming response with structured `General Reference`, `When to Seek Help`, and `Source References` cards, save-to-device toggle, and timeout/error retry handling.
7. **Household Setup (Track C)** — Household composition steppers (Adults, Children, Older adults, Pets), Philippine hazard chips (Flooding, Strong winds, Earthquake, Power outage, Extreme heat, Ashfall), and one-tap Gemini structured JSON (`application/json` + `responseSchema`) 72-hour checklist generation.
8. **72-Hour Checklist** — Editable, category-filterable emergency kit checklist with live completion progress persisted offline in Room.
9. **Checklist Item Detail** — Editable quantity and storage location fields with rotation guidance and completion toggle.
10. **Emergency Contacts** — Confirmation-first access to 911 and Philippine Red Cross 143, plus shortcuts to user-maintained local hospital and barangay/campus contacts.
11. **Confirm PRC 143 Call** — Confirmation-first Philippine Red Cross 143 hotline screen.
12. **Local Hospital Directory** — User-maintained, searchable local hospital and barangay/campus emergency directory with verification badges, add/edit/delete forms, and dialer handoff (no fabricated local numbers).
13. **Offline Saved Guides** — Device-stored first-aid snapshots accessible without internet, with snapshot management and bulk restore.
14. **Accessibility Settings** — Persistent DataStore preferences for 100%, 125%, and 150% text scaling with live preview, Dark Mode (`Follow system`, `Light`, `Dark`), and High Contrast mode.
15. **Offline AI Assistant** — Honest no-internet state explaining AI requires connectivity while providing immediate access to offline guides, checklist, contacts, and saved AI answers.
16. **Native Dialer Handoff** — Uses `Intent.ACTION_DIAL` (`tel:`) to pre-fill the Android phone dialer without `CALL_PHONE` permission so the user always confirms the call manually.

## Architecture & Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material 3, Navigation Compose, Edge-to-Edge (`enableEdgeToEdge()`)
- **Typography**: Bundled Google Fonts (`Lora` editorial serif + `Plus Jakarta Sans`)
- **Gemini AI Integration**: Firebase AI Logic (`Firebase.ai`) + Firebase App Check (no client-side `GEMINI_API_KEY` exposed in source or APK)
  - Primary model: `gemini-4-hydrogen` (`ThinkingLevel.LOW`)
  - Automatic transient failover: `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`)
  - Track C structured checklist generation uses `responseMimeType = "application/json"` with strict `Schema.obj(...)` and domain JSON validation (`ChecklistJsonParser`)
- **Local Persistence**:
  - **Room** (`FirstAidDatabase`): Household profile, 72-hour checklist items, saved guide snapshots, local emergency contacts, and AI conversation history
  - **DataStore Preferences** (`AccessibilityPreferencesRepository`): Text scale (100/125/150%), theme mode, and high contrast mode

## Building & Exporting the APK

1. Open the exported project in **Android Studio** (or build via Gradle in AI Studio).
2. Ensure `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` from Firebase provisioning are present.
3. Run unit & Robolectric tests:
   ```bash
   gradle :app:testDebugUnitTest
   ```
4. Build the installable debug APK:
   ```bash
   gradle :app:assembleDebug
   ```
   The generated APK is located at `app/build/outputs/apk/debug/app-debug.apk`.

## Safety & Medical Disclaimer

AidLine is an educational reference and household emergency preparedness tool. It does not diagnose medical conditions, place automatic emergency calls, or replace emergency services (911), licensed medical professionals, or certified Philippine Red Cross first-aid training.
