package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R

data class ChecklistItemImageSpec(
    @DrawableRes val drawableRes: Int,
    val caption: String,
    val badgeLabel: String,
    val contentDescription: String,
    val useCropScale: Boolean = false
)

/**
 * Resolves every 72-hour emergency kit item (all 18 default supplies plus custom user items)
 * to a dedicated, item-specific illustration so every supply shows a real image rather than a generic icon.
 */
object ChecklistItemVisuals {

    fun resolve(title: String, category: String): ChecklistItemImageSpec {
        val lower = title.lowercase()

        return when {
            "flashlight" in lower || "torch" in lower || "lamp" in lower || "lantern" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_flashlight,
                    caption = "LED Flashlight & Spare Batteries",
                    badgeLabel = "Lighting",
                    contentDescription = "Emergency LED flashlight with spare batteries"
                )

            "power bank" in lower || "powerbank" in lower || "charger" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_power_bank,
                    caption = "Portable Emergency Power Bank",
                    badgeLabel = "Power",
                    contentDescription = "Portable battery power bank with charge indicator lights"
                )

            "cable" in lower || "usb" in lower || "cord" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_charging_cable,
                    caption = "Portable Device Charging Cables",
                    badgeLabel = "Power",
                    contentDescription = "Coiled braided smartphone USB charging cables"
                )

            "whistle" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_whistle_radio,
                    caption = "Emergency Rescue Whistle",
                    badgeLabel = "Signaling",
                    contentDescription = "Bright red emergency rescue whistle with lanyard"
                )

            "radio" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_emergency_radio,
                    caption = "Battery-Powered AM/FM Radio",
                    badgeLabel = "Alerts",
                    contentDescription = "Compact battery-powered AM/FM emergency weather radio"
                )

            "batter" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_spare_batteries,
                    caption = "Spare AA & AAA Alkaline Batteries",
                    badgeLabel = "Power",
                    contentDescription = "Pack of spare AA and AAA alkaline batteries"
                )

            "water" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_drinking_water,
                    caption = "Sealed Drinking Water Supply",
                    badgeLabel = "Hydration",
                    contentDescription = "Sealed drinking water bottles and clean emergency water jug"
                )

            "first-aid" in lower || "first aid" in lower || "bandage" in lower || "gauze" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_emergency_kit_1796559767063,
                    caption = "Household First-Aid Supplies",
                    badgeLabel = "First Aid",
                    contentDescription = "Household first-aid kit with bandages, gauze, and medical tools",
                    useCropScale = true
                )

            "medic" in lower || "prescription" in lower || "pill" in lower || "inhaler" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_personal_medications,
                    caption = "Personal Maintenance Medications",
                    badgeLabel = "Medical",
                    contentDescription = "Waterproof medical pouch with prescription medicine bottles and blister pack"
                )

            "pet" in lower || "dog" in lower || "cat food" in lower || "leash" in lower || "kibble" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_pet_supplies,
                    caption = "Pet Food, Water Bowl & Leash",
                    badgeLabel = "Pet Care",
                    contentDescription = "Bag of dry pet food, collapsible water bowl, and leash"
                )

            "food" in lower || "canned" in lower || "biscuit" in lower || "ration" in lower || "snack" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_ready_food,
                    caption = "Ready-to-Eat Food & Can Opener",
                    badgeLabel = "Nutrition",
                    contentDescription = "Easy-open canned food, sealed biscuits, energy bars, and manual can opener"
                )

            "contact" in lower || "phone list" in lower || "hotline" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_contact_list,
                    caption = "Printed Emergency Contact Card",
                    badgeLabel = "Contacts",
                    contentDescription = "Laminated emergency contact list card with ballpoint pen"
                )

            "important id" in lower || "copies of" in lower || "ids" in lower || "passport" in lower || "license" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_id_copies,
                    caption = "Laminated Copies of Important IDs",
                    badgeLabel = "Identity",
                    contentDescription = "Laminated copies of personal ID cards inside a waterproof sleeve"
                )

            "cash" in lower || "money" in lower || "bills" in lower || "coins" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_emergency_cash,
                    caption = "Emergency Small Bills & Coins",
                    badgeLabel = "Emergency Funds",
                    contentDescription = "Folded emergency cash bills and coins beside a zippered pouch"
                )

            "document" in lower || "certificate" in lower || "record" in lower || "insurance" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_important_documents,
                    caption = "Waterproof Important Documents",
                    badgeLabel = "Documents",
                    contentDescription = "Sealed waterproof zippered pouch holding important family documents"
                )

            "sanitation" in lower || "trash" in lower || "tissue" in lower || "toilet" in lower || "garbage" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_sanitation_supplies,
                    caption = "Sanitation & Waste Supplies",
                    badgeLabel = "Sanitation",
                    contentDescription = "Toilet tissue rolls, heavy-duty trash bags, and hand sanitizer"
                )

            "hygiene" in lower || "soap" in lower || "toothbrush" in lower || "alcohol" in lower || "wipe" in lower || "towel" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_hygiene_supplies,
                    caption = "Basic Personal Hygiene Supplies",
                    badgeLabel = "Hygiene",
                    contentDescription = "Rubbing alcohol, soap bar, toothbrushes, wet wipes, and cotton towel"
                )

            "cloth" in lower || "poncho" in lower || "rain" in lower || "jacket" in lower || "blanket" in lower || "shoe" in lower ->
                ChecklistItemImageSpec(
                    drawableRes = R.drawable.img_item_extra_clothing,
                    caption = "Dry Extra Clothing & Rain Gear",
                    badgeLabel = "Clothing",
                    contentDescription = "Folded dry shirt, pants, waterproof rain poncho, and socks"
                )

            else -> fallbackForCategory(title, category)
        }
    }

    private fun fallbackForCategory(title: String, category: String): ChecklistItemImageSpec {
        return when (category.lowercase()) {
            "water" -> ChecklistItemImageSpec(
                drawableRes = R.drawable.img_item_drinking_water,
                caption = title.ifBlank { "Water Supply" },
                badgeLabel = "Water",
                contentDescription = "$title water emergency supply"
            )

            "food" -> ChecklistItemImageSpec(
                drawableRes = R.drawable.img_item_ready_food,
                caption = title.ifBlank { "Food Supply" },
                badgeLabel = "Food",
                contentDescription = "$title food emergency supply"
            )

            "power" -> ChecklistItemImageSpec(
                drawableRes = R.drawable.img_item_power_bank,
                caption = title.ifBlank { "Power Supply" },
                badgeLabel = "Power",
                contentDescription = "$title power emergency supply"
            )

            "first aid" -> ChecklistItemImageSpec(
                drawableRes = R.drawable.img_emergency_kit_1796559767063,
                caption = title.ifBlank { "First-Aid Supply" },
                badgeLabel = "First Aid",
                contentDescription = "$title first-aid emergency supply",
                useCropScale = true
            )

            "documents" -> ChecklistItemImageSpec(
                drawableRes = R.drawable.img_item_important_documents,
                caption = title.ifBlank { "Important Document" },
                badgeLabel = "Documents",
                contentDescription = "$title important document supply"
            )

            else -> ChecklistItemImageSpec(
                drawableRes = R.drawable.img_item_whistle_radio,
                caption = title.ifBlank { "Safety Supply" },
                badgeLabel = category.ifBlank { "Safety" },
                contentDescription = "$title emergency safety supply"
            )
        }
    }
}
