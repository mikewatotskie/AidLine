# FIRSTAID COMPANION --- BUILD THE REAL NATIVE ANDROID APPLICATION

You are a senior Android engineer, Kotlin/Jetpack Compose developer,
Gemini API engineer, and accessibility-focused mobile product developer.

Your task is to implement FirstAid Companion as a complete, functional
native Android application based on the approved Figma design, exported
screen references, and functional requirements below.

This is not a request for a proposal, web application, WebView wrapper,
static mockup, or a collection of nonfunctional screens.

## 1. FIRST ACTION: AUDIT THE EXISTING PROJECT

An existing FirstAid Companion project/design already exists. Inspect
the actual source project before making changes.

Identify its framework, language, build system, package structure,
screens, navigation, functions, Gemini code, persistence, dependencies,
and known defects.

If it is already Kotlin/Compose or permitted native Android Views/XML,
continue in that project and repair/complete it.

If it is web-based, preserve the original and create a separate native
Android project. Reuse its approved design, text, prompts, business
rules, and assets. Do not replace native Android with a WebView.

Do not delete or overwrite the original project.

If source code is unavailable, state what is missing. Do not pretend to
audit files you cannot access.

## 2. DESIGN SOURCE OF TRUTH --- FOLLOW THE FIGMA EXPORTS

Editable Figma source:
https://www.figma.com/design/WLL4u5CswdMABLVAzaHB3K

The exported PNG screenshots and the combined PDF are mandatory visual
references. Attach and inspect them before implementation.

Implement the 16 approved screens in the same visual hierarchy, layout,
typography, colors, spacing, icon style, card treatments, navigation,
labels, and component placement.

1.  Emergency Home --- `49:6`
2.  Confirm 911 Call --- `49:120`
3.  First Aid Guides --- `49:144`
4.  Guide Detail --- `49:298`
5.  FirstAid AI Assistant --- `49:352`
6.  FirstAid AI Response --- `49:397`
7.  Household Setup --- `49:433`
8.  72-Hour Checklist --- `49:485`
9.  Checklist Item Detail --- `49:578`
10. Emergency Contacts --- `49:614`
11. Confirm PRC 143 Call --- `49:704`
12. Local Hospital Directory --- `49:728`
13. Offline Saved Guides --- `49:771`
14. Accessibility Settings --- `49:873`
15. Offline AI Assistant --- `49:939`
16. Native Dialer Handoff --- `52:428`

The PNGs are supplied separately and are the exact visual references. Do
not create a different design or replace the screens with generic
Material templates.

For each screen, compare the running Android screenshot with its Figma
export. If a Figma reference is inaccessible, ask for it; do not invent
the missing layout.

## 3. OFFICIAL ITMSD 1 TECHNICAL REQUIREMENTS

Follow the DOrSU FaCET ITMSD 1 final project guidelines: - Native
Android. - Kotlin. - Jetpack Compose + Material 3, or permitted
Kotlin/Java Views/XML. - Minimum SDK 26 / Android 8.0+. - Gemini API. -
Android Studio and Gradle for final build and verification. - At least
four cohesive screens (this design has 16). - At least one complete
interactive Gemini workflow. - Meaningful local persistence surviving
app restart. - Custom app name and launcher icon. - Standalone APK that
installs and launches without a local development server.

Preferred tool workflow: 1. Use Google AI Studio for Gemini prompt
engineering, API testing, JSON validation, and supported Android
scaffolding. 2. If its usage limit is reached, continue the same
codebase in Antigravity. 3. Use Android Studio/Gradle for final
compilation, installation, and testing.

The guideline permits Antigravity or Google AI Studio for AI-assisted
development; it does not mandate a particular Google AI Studio Build
mode. Use only capabilities actually available in the environment.

## 4. PRODUCT PURPOSE

FirstAid Companion is an offline-first Philippine first-aid reference
and household emergency-preparedness application.

It provides: - 10 first-aid reference guides; - a bounded Gemini
first-aid Q&A assistant when online; - a customizable 72-hour household
emergency checklist; - offline saved guide snapshots; -
confirmation-first access to emergency hotlines; - a user-maintained
local hospital/contact directory; - dark mode and larger text settings,
including 125%.

The app is an educational and preparedness aid. It is not an emergency
dispatch system, medical diagnostic tool, or substitute for professional
medical care.

## 5. REQUIRED AI TRACKS

### Primary: Track C --- Embedded Process AI

Implement a one-tap Gemini workflow to generate a household-specific
72-hour preparedness checklist from the user's confirmed household
profile.

Flow: Household Setup → user confirms household details and needs →
Gemini generates structured checklist → user reviews/edits it → save
locally → user checks items and updates quantities offline.

Use `responseMimeType = "application/json"` for the structured checklist
response. Validate the JSON against Kotlin data classes before
displaying it.

### Secondary: Track A --- Conversational AI

Implement a focused first-aid reference assistant with: - clearly
defined system-grounded first-aid reference persona; - starter
quick-prompt chips; - multi-turn chat bubbles; - clear topic
restrictions; - conversation history; - explicit emergency escalation.

Keep this bounded and safety-aware. Do not build an unrestricted generic
chatbot.

## 6. FIRST-AID GUIDES --- CONTENT REQUIREMENTS

Implement the ten topics represented in the approved design: 1. Severe
bleeding 2. Burns 3. Choking 4. CPR and cardiac emergency 5. Sprains and
strains 6. Nosebleeds 7. Fainting 8. Seizures 9. Heat-related illness
10. Suspected fractures

Each guide must: - use recognized, current, reviewable first-aid source
material; - identify source organization and source title; - show a
review date; - clearly distinguish educational reference content from
emergency instructions; - identify limitations and escalation points; -
be available offline after saving.

Do not fabricate source names, source approval, medical authority, or
review dates. If source validation is incomplete, label the guide as
pending verification rather than presenting unverified instructions as
authoritative.

For immediate danger, prioritize emergency services. Never make AI the
only source of urgent first-aid guidance.

## 7. EMERGENCY HOTLINES AND CONTACTS

The approved screens include: - National Emergency Hotline 911; -
Philippine Red Cross 143; - user-maintained local hospital contacts; -
user-maintained barangay/campus response contacts.

Before release, verify hotline numbers and current service availability
against official sources. Do not assume all services are available in
every location or that a particular hotline covers every emergency type.

Call flow: 1. User selects a hotline. 2. Show the dedicated confirmation
screen. 3. Explain that the Android phone dialer will open with the
number. 4. Launch the native dialer using the correct Android intent. 5.
The user reviews and confirms the call in the dialer. 6. Never place a
call automatically.

Do not invent local hospital names, addresses, phone numbers, or service
hours. Provide a form for adding locally verified contacts and show
verification status.

## 8. NATIVE ANDROID IMPLEMENTATION

Use: - Kotlin; - Jetpack Compose + Material 3 (or permitted native
Views/XML if justified); - minSdk 26; - ViewModel and clear UI state; -
Android navigation and system Back behavior; - Room for meaningful local
data; - DataStore for preferences; - Kotlin coroutines for asynchronous
work; - Gradle for dependency/build management.

Do not add unnecessary libraries. Keep the architecture understandable
and defensible by an ITMSD 1 student.

## 9. OFFLINE-FIRST BEHAVIOR

Offline access must include: - all saved first-aid guide snapshots; -
household profile; - emergency checklist and checked states; - saved
contacts; - accessibility and theme settings; - previously saved AI
conversations where appropriate.

New Gemini requests require internet. When offline, show the designed
unavailable state, explain that new AI responses cannot be generated,
and offer access to saved guides/checklists/contacts.

Never fabricate a live AI answer or pretend a request succeeded while
offline.

## 10. PERSISTENCE

Use Room for: - household profile; - household members and relevant
needs; - checklist categories and items; - customized quantities; -
checked/unchecked states; - guide snapshots and source metadata; -
user-maintained local emergency contacts; - AI conversation history, if
retained.

Use DataStore for: - text size (100%, 125%, 150%); - theme/dark mode; -
other user preferences.

Data must survive application closure and restart. Test this explicitly.

## 11. SECURITY AND GEMINI KEY HANDLING

Generate and test the Gemini API key in Google AI Studio.

Follow the ITMSD 1 security requirements: - never hardcode keys in
committed Kotlin source, resources, Gradle files, or public
repositories; - use `local.properties` excluded by `.gitignore`, or the
guideline-permitted secure on-device settings approach; - do not log
secrets, personal health details, or sensitive prompts.

Use the Gemini `generateContent` endpoint with a currently supported
model. Verify the actual model identifier; do not invent one.

Handle loading, timeout, HTTP errors, rate limits, malformed JSON,
network loss, and retry. Clearly label any deterministic classroom
fallback as `DEMO DATA — NOT A LIVE GEMINI RESPONSE`.

## 12. ACCESSIBILITY AND DESIGN QUALITY

Follow the exported Figma designs and implement: - readable
typography; - minimum 48dp touch targets; - clear contrast; - proper
Android status/navigation bar insets; - edge-to-edge safe-area
behavior; - TalkBack labels and semantics; - functional 100%, 125%, and
150% text scaling; - dark mode; - scrolling without clipped or
overlapping content.

Emergency actions must be visually distinct from ordinary navigation. Do
not use decorative controls that do nothing.

## 13. REQUIRED INTERACTIONS

Every visible interactive element must have real behavior.

At minimum: - Home quick access → Guides, AI Assistant, 72-Hour
Checklist, Contacts. - Home 911 action → Confirm 911 → Native Dialer
Handoff. - Guide list → Guide Detail → Save Offline → Offline Saved
Guides. - AI Assistant → Send Question → AI Response → Ask Another
Question. - Household Setup → Generate Checklist → Checklist. -
Checklist item → Item Detail → Mark Complete → Updated Checklist. -
Emergency Contacts → 911 confirmation and PRC 143 confirmation. - Local
hospital directory → add/edit contact. - Accessibility Settings →
persist and apply text/theme preferences. - Offline AI Assistant → saved
guide library. - System Back behavior on all screens.

Do not leave placeholder buttons or dead-end flows.

## 14. TESTING AND VERIFICATION

Run actual tests for: 1. All 16 screen destinations and navigation. 2.
Real Gemini checklist generation. 3. Real bounded Gemini Q&A if
included. 4. Structured JSON validation. 5. Offline saved guide access.
6. Household checklist editing and persistence. 7. Emergency hotline
confirmation and native dialer handoff. 8. Local contact editing and
persistence. 9. Dark mode. 10. 125% and 150% text scaling. 11. Timeout,
HTTP/network failure, retry. 12. Application restart and saved data.

Compare all 16 running Android screens against the exported Figma PNGs.
Fix clipping, overlaps, incorrect hierarchy, broken interactions, and
crashes.

Do not claim a test passed unless it was actually run. Record PASS,
FAIL, or NOT TESTED with evidence.

## 15. FINAL DELIVERABLES

Produce: - complete native Android Kotlin source project; - working
FirstAid Companion app; - real Gemini integration for implemented AI
features; - local database and offline functionality; - custom launcher
icon and app name; - standalone installable debug APK; - complete source
ZIP excluding `build/`, `.gradle/`, and `local.properties`; - README
with build and secure API setup; - `AI_LOG.md` with 3--5 key prompts, at
least two real bugs/layout issues/AI hallucinations found and fixed, and
actual device tests; - 4--6 screenshots captured from the running
Android application.

APK filename: `LastName_FirstAidCompanion.apk`

## FINAL EXECUTION RULE

Audit first, then implement the real native application in stages.
Follow the approved Figma exports and all specified functionality. Do
not stop after generating a plan, a web preview, or a few screens. Do
not report completion until the native app compiles, installs, launches,
and its core workflows have been tested.
