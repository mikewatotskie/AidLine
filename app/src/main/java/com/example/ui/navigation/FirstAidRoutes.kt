package com.example.ui.navigation

import android.net.Uri

object FirstAidRoutes {
    const val HOME = "home"
    const val CONFIRM_911 = "confirm_911"
    const val GUIDES = "guides"
    const val GUIDE_DETAIL = "guide_detail/{guideId}"
    const val AI_ASSISTANT = "ai_assistant"
    const val AI_RESPONSE = "ai_response"
    const val HOUSEHOLD_SETUP = "household_setup"
    const val CHECKLIST = "checklist"
    const val CHECKLIST_ITEM_DETAIL = "checklist_item/{itemId}"
    const val CONTACTS = "contacts"
    const val CONFIRM_PRC_143 = "confirm_prc_143"
    const val LOCAL_HOSPITALS = "local_hospitals"
    const val OFFLINE_LIBRARY = "offline_library"
    const val ACCESSIBILITY = "accessibility"
    const val OFFLINE_AI = "offline_ai"
    const val DIALER_HANDOFF = "dialer_handoff/{hotlineLabel}/{phoneNumber}"
    const val MEDICINE_SCANNER = "medicine_scanner"
    const val CPR_METRONOME = "cpr_metronome"
    const val RAPID_TRIAGE = "rapid_triage"
    const val GPS_SOS = "gps_sos?reason={reason}"
    const val TOOLS_HUB = "tools_hub"
    const val MEDICAL_ID = "medical_id"
    const val INCIDENT_LOG = "incident_log"
    const val DISASTER_BEACON = "disaster_beacon"

    fun guideDetail(guideId: String): String = "guide_detail/${Uri.encode(guideId)}"
    fun checklistItemDetail(itemId: Long): String = "checklist_item/$itemId"
    fun dialerHandoff(hotlineLabel: String, phoneNumber: String): String =
        "dialer_handoff/${Uri.encode(hotlineLabel)}/${Uri.encode(phoneNumber)}"
    fun gpsSos(reason: String = ""): String =
        if (reason.isBlank()) "gps_sos?reason=" else "gps_sos?reason=${Uri.encode(reason)}"
}
