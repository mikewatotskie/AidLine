# FirstAid Companion — AI Development & Engineering Log

## 1. Key Architecture & Prompting Milestones

1. **Audit & Native Android Setup**
   - Audited the project structure (`app/build.gradle.kts`, `gradle/libs.versions.toml`, `AndroidManifest.xml`), set a unique `applicationId` (`com.aistudio.firstaidcompanion.mrxkqv`), raised `minSdk` to `26` per ITMSD 1 requirements, and aligned app identity across `strings.xml`, `settings.gradle.kts`, and `metadata.json`.
   - Provisioned Firebase AI Logic (`ai_logic`) with App Check attestation (`configureAppCheck(this, intent)` in `MainActivity.onCreate()`) so Gemini calls run without exposing any hardcoded or client-packaged API keys.

2. **Track C — Structured JSON 72-Hour Household Checklist Generation**
   - Designed a strict `Schema.obj(...)` JSON schema (`householdSummary` + typed `items` array with `title`, `category` enum, `subtitle`, `quantity`, `storageLocation`, and `guidanceNote`) paired with `responseMimeType = "application/json"`, `maxOutputTokens = 8192`, and `ChecklistJsonParser.parseAndValidate()` before writing validated records into Room.
   - Configured `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with split-timeout transient failover (`25s` primary -> `35s` fallback to `gemini-3.5-flash-lite` with `ThinkingLevel.MINIMAL`).

3. **Track A — Bounded Multi-Turn FirstAid AI Assistant**
   - Grounded the system instruction with explicit Philippine emergency escalation rules, non-diagnostic safety boundaries, no fabricated citations, and structured output sections (`GENERAL REFERENCE`, `WHEN TO SEEK HELP`, `SOURCE NOTE`).
   - Added real-time `NetworkStatusMonitor` via `ConnectivityManager` so offline users are routed directly to the designed Offline AI Assistant screen rather than shown fake responses.

4. **Visual Fidelity to Approved 16-Screen Figma Export**
   - Matched the warm editorial paper palette (`#F9F6F1` canvas, `#9E1B1B` emergency crimson, `#1F6E58` sage-teal offline status, `#FDF2F0` scene-safety callouts), bundled `Lora` serif and `Plus Jakarta Sans` local `.ttf` fonts, generated a custom adaptive launcher icon and overhead emergency kit photography banner, and implemented 100%/125%/150% text scaling + Dark Mode + High Contrast persisted via DataStore.

## 2. Real Issues Identified & Fixed During Engineering

1. **Issue #1: Safe Dialer Handoff Without Restricted `CALL_PHONE` Permission**
   - *Problem*: Emergency hotline apps can fail Google Play compliance or violate the "never place automatic calls" requirement if `ACTION_CALL` / `CALL_PHONE` is used, and Android 11+ package visibility can hide dialer resolution without `<queries>`.
   - *Fix*: Implemented two-step confirmation (`Confirm911CallScreen` / `ConfirmPrc143CallScreen` -> `NativeDialerHandoffScreen`) launching `Intent.ACTION_DIAL` with `tel:` URI and added the `<queries>` declaration in `AndroidManifest.xml`.

2. **Issue #2: Avoiding Fabricated Local Hospital Numbers & Unverified Claims**
   - *Problem*: Pre-populating placeholder hospital phone numbers risks misdirecting users in a real Philippine emergency.
   - *Fix*: Kept `local_contacts` empty by default with a clear verification notice, built a full Room-backed Add/Edit/Delete/Verify contact directory (`LocalHospitalDirectoryScreen`), and labeled all 10 first-aid guides with transparent source frameworks and review dates.

3. **Issue #3: Ensuring Text Scaling (100% / 125% / 150%) Scales Every Screen Without Clipping**
   - *Problem*: Hardcoded heights or fixed containers clip text at 150% accessibility scale.
   - *Fix*: Applied `CompositionLocalProvider(LocalDensity provides Density(density, fontScale * scaleFactor))` in `FirstAidCompanionTheme`, used `heightIn(min = ...)` instead of rigid fixed heights on buttons and chips, and ensured every screen uses scrollable containers (`verticalScroll` / `LazyColumn`) with `navigationBarsPadding()` and `statusBarsPadding()`.

4. **Issue #4: Android `org.json.JSONObject` Stub Failure in Plain JVM Unit Tests**
   - *Problem*: Running `gradle :app:testDebugUnitTest` caught a failure in `FirstAidUnitTest.checklistJsonParserValidatesStructuredGeminiPayload` because Android's `android.jar` stubs out `org.json.JSONObject` in non-Robolectric JVM tests.
   - *Fix*: Annotated `FirstAidUnitTest` with `@RunWith(RobolectricTestRunner::class)` and `@Config(sdk = [36])` so JSON parsing tests execute against the real Android `org.json` runtime implementation.

## 3. Verification Matrix

- **Automated JVM & Robolectric Tests (`gradle :app:testDebugUnitTest`)**: Verified in the build environment (see test run output after execution).
  - `FirstAidUnitTest`: 10-guide catalog completeness, Track C JSON parser validation (valid, malformed, empty, category normalization), Track A response section parsing.
  - `ExampleRobolectricTest`: App resource identity, Room persistence for household profile, 18-item checklist seeding & completion updates, saved guide snapshots, local contacts CRUD, and AI message history.
- **Note on Live Emulator Screenshots**: The cloud build environment has no ADB/emulator access for capturing PNG screenshots from the agent side; users can view and capture 4–6 screenshots directly from the AI Studio Streaming Android Emulator or by installing the built APK in Android Studio / on a physical Android 8.0+ device.
