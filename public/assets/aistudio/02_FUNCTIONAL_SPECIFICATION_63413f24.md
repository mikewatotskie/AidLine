# FirstAid Companion --- Functional Specification

## Core modules

### 1. Emergency Home

-   App identity and offline-ready state.
-   Immediate emergency panel with 911 confirmation path.
-   Quick access to guides, AI, household kit, and contacts.
-   72-hour kit progress summary.
-   Continue-learning/guide preview.
-   Persistent bottom navigation.

### 2. Emergency call confirmation

-   Show selected hotline and number.
-   Explain that the phone dialer opens for user confirmation.
-   No automatic calling.

### 3. First-aid guide library

-   Ten topic entries.
-   Search/filter if shown in the approved design.
-   Offline availability state.
-   Source organization/title and review date.
-   Saved guide snapshots.

### 4. Guide detail

-   Topic title and short introduction.
-   Scene-safety and emergency escalation notice.
-   Numbered, source-reviewed guide steps.
-   Source-quality/verification status.
-   Save offline action.

### 5--6. FirstAid AI Q&A

-   Focused first-aid reference persona.
-   Quick-prompt chips.
-   User/assistant chat bubbles.
-   Multi-turn context.
-   Bounded scope and emergency escalation.
-   Source metadata where actually verified.
-   Offline unavailable state.

### 7--9. Household preparedness

-   Household size and members.
-   Relevant household hazards/needs.
-   Generate checklist with Gemini Track C.
-   Review/edit quantities.
-   Check/uncheck items.
-   Progress tracking.
-   Save locally and work offline.

### 10--12. Emergency contacts

-   911 and Philippine Red Cross 143 entries.
-   Separate confirmation screens.
-   Native Android dialer handoff.
-   Local hospital directory.
-   User-maintained local contact records.
-   Verification status for all local details.

### 13. Offline saved guides

-   Saved guide list.
-   Offline state label.
-   Local storage management.
-   Review/update status.

### 14. Accessibility settings

-   100%, 125%, 150% text-size options.
-   Dark mode / follow system.
-   Contrast and touch accessibility.
-   Preferences persist after restart.

### 15. Offline AI Assistant

-   Honest no-internet state.
-   No fabricated AI response.
-   Links to saved guides, checklist, and contacts.
-   Emergency reminder.

### 16. Native Dialer Handoff

-   Explain selected hotline and number.
-   Explain that the app opens the phone dialer.
-   User confirms the call in the dialer.
-   Return to app.

## Persistence requirements

-   Household profile and member details.
-   Checklist items, quantities, and checked states.
-   Saved guides and source metadata.
-   Local emergency contacts.
-   Theme and accessibility settings.
-   Relevant AI conversation history.

## Safety and trust

-   No diagnosis.
-   No fake citations.
-   No unverified local phone numbers.
-   No automatic calls.
-   No fake AI success while offline.
-   No claim that FirstAid replaces emergency services, professional
    care, or certified training.
