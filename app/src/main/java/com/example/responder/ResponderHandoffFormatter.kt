package com.example.responder

import com.example.data.local.IncidentEventEntity
import com.example.data.local.MedicalIdEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

val BloodTypeOptions: List<String> = listOf(
    "O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-", "Unknown"
)

data class QuickIncidentStamp(
    val id: String,
    val title: String,
    val eventType: String, // "CRITICAL", "INTERVENTION", "OBSERVATION"
    val defaultDetail: String = ""
)

val QuickClinicalStamps: List<QuickIncidentStamp> = listOf(
    QuickIncidentStamp("cpr_start", "CPR Started", "CRITICAL", "Chest compressions begun"),
    QuickIncidentStamp("call_911", "911 Called", "CRITICAL", "Emergency services contacted"),
    QuickIncidentStamp("tourniquet", "Tourniquet Applied", "CRITICAL", "Note limb & exact time for ER"),
    QuickIncidentStamp("seizure_start", "Seizure Started", "CRITICAL", "Airway & head protected"),
    QuickIncidentStamp("aed_shock", "AED Shock Delivered", "INTERVENTION", "Resumed CPR after prompt"),
    QuickIncidentStamp("med_given", "Medication Given", "INTERVENTION", "Recorded dose / medicine"),
    QuickIncidentStamp("seizure_stop", "Seizure Stopped", "OBSERVATION", "Placed in recovery position"),
    QuickIncidentStamp("breathing_ok", "Breathing Checked", "OBSERVATION", "Airway & chest rise assessed")
)

/**
 * Pure clinical formatter for Medical ID cards, incident timeline timestamps,
 * and unified Paramedic / ER Handoff reports.
 */
object ResponderHandoffFormatter {

    fun formatClockTime(
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.US).apply {
            this.timeZone = timeZone
        }
        return formatter.format(Date(timestampMillis))
    }

    fun formatShortClockTime(
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val formatter = SimpleDateFormat("HH:mm", Locale.US).apply {
            this.timeZone = timeZone
        }
        return formatter.format(Date(timestampMillis))
    }

    fun formatRelativeDelta(firstEventMillis: Long, eventMillis: Long): String {
        val diffSeconds = ((eventMillis - firstEventMillis) / 1000L).coerceAtLeast(0L)
        if (diffSeconds == 0L) return "T+0m"
        val hours = diffSeconds / 3600L
        val minutes = (diffSeconds % 3600L) / 60L
        val seconds = diffSeconds % 60L
        return when {
            hours > 0L -> "+${hours}h ${minutes.toString().padStart(2, '0')}m"
            minutes > 0L && seconds > 0L -> "+${minutes}m ${seconds}s"
            minutes > 0L -> "+${minutes}m"
            else -> "+${seconds}s"
        }
    }

    fun formatElapsedSummary(firstEventMillis: Long, nowMillis: Long): String {
        val diffSeconds = ((nowMillis - firstEventMillis) / 1000L).coerceAtLeast(0L)
        val hours = diffSeconds / 3600L
        val minutes = (diffSeconds % 3600L) / 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m elapsed"
            minutes > 0L -> "${minutes}m elapsed"
            else -> "${diffSeconds}s elapsed"
        }
    }

    fun buildMedicalIdShareCard(profile: MedicalIdEntity): String {
        return buildString {
            appendLine("=== EMERGENCY MEDICAL ID (ICE) ===")
            appendLine("Name: ${profile.fullName.ifBlank { "Not specified" }}")
            if (profile.ageOrBirthYear.isNotBlank()) {
                appendLine("Age / DOB: ${profile.ageOrBirthYear}")
            }
            appendLine("Blood Type: ${profile.bloodType.ifBlank { "Unknown" }}")
            appendLine("Allergies: ${profile.allergies.ifBlank { "None listed" }}")
            appendLine("Conditions: ${profile.medicalConditions.ifBlank { "None listed" }}")
            appendLine("Medications: ${profile.medications.ifBlank { "None listed" }}")
            if (profile.emergencyNotes.isNotBlank()) {
                appendLine("Responder Notes: ${profile.emergencyNotes}")
            }
            if (profile.iceContactName.isNotBlank() || profile.iceContactPhone.isNotBlank()) {
                val relation = profile.iceContactRelation.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                appendLine("ICE Contact: ${profile.iceContactName.ifBlank { "Emergency Contact" }}$relation — ${profile.iceContactPhone.ifBlank { "No phone" }}")
            }
        }.trim()
    }

    fun buildErHandoffReport(
        profile: MedicalIdEntity,
        events: List<IncidentEventEntity>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val chronological = events.sortedWith(compareBy<IncidentEventEntity> { it.timestampMillis }.thenBy { it.id })
        return buildString {
            appendLine("=== PARAMEDIC / ER HANDOFF SUMMARY ===")
            if (profile.isConfigured) {
                appendLine()
                appendLine(buildMedicalIdShareCard(profile))
            }
            appendLine()
            appendLine("=== INCIDENT TIMELINE (${chronological.size} EVENTS) ===")
            if (chronological.isEmpty()) {
                appendLine("No timeline events logged yet.")
            } else {
                val firstTs = chronological.first().timestampMillis
                chronological.forEach { event ->
                    val clock = formatClockTime(event.timestampMillis, timeZone)
                    val delta = formatRelativeDelta(firstTs, event.timestampMillis)
                    val detailSuffix = event.detailNote.trim().takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
                    appendLine("[$clock | $delta] ${event.title}$detailSuffix")
                }
            }
        }.trim()
    }
}
