package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LocalContactEntity
import com.example.ui.components.EditorialCard
import com.example.ui.components.FilterChipPill
import com.example.ui.components.FirstAidBottomBar
import com.example.ui.components.FirstAidSubTopBar
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionEyebrow
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.StickyBottomActionBar
import com.example.ui.components.VerificationNoticeCard
import com.example.ui.components.ZeroWindowInsets
import com.example.ui.navigation.FirstAidRoutes
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LocalFirstAidColors

/**
 * Screen 10 — Emergency Contacts (Figma 49:614)
 */
@Composable
fun EmergencyContactsScreen(
    localContacts: List<LocalContactEntity>,
    onBack: () -> Unit,
    onOpenConfirm911: () -> Unit,
    onOpenConfirmPrc143: () -> Unit,
    onOpenLocalHospitals: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onDialLocalContact: (String, String) -> Unit,
    onSaveLocalContact: (LocalContactEntity) -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val extended = LocalFirstAidColors.current
    var showAddBarangayDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Emergency contacts",
                onBack = onBack,
                trailingAction = {
                    IconButton(
                        onClick = onOpenAccessibility,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            )
        },
        bottomBar = {
            FirstAidBottomBar(
                currentRoute = FirstAidRoutes.CONTACTS,
                onNavigateTab = onNavigateTab
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Know who to contact.",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Quick access to national emergency hotlines and saved local services.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // National Emergency Hotline 911
                EditorialCard(
                    containerColor = extended.warningSurface,
                    borderColor = extended.warningBorder,
                    onClick = onOpenConfirm911,
                    modifier = Modifier.testTag("contacts_911_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "National Emergency Hotline",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "911",
                                fontFamily = EditorialSerifFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                                color = extended.warningText
                            )
                            Text(
                                text = "Confirm before opening the phone dialer",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(extended.emergencyCardBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Confirm 911 call",
                                tint = extended.emergencyCardOnBg
                            )
                        }
                    }
                }

                // Philippine Red Cross 143
                EditorialCard(
                    onClick = onOpenConfirmPrc143,
                    modifier = Modifier.testTag("contacts_143_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Philippine Red Cross",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "143",
                                fontFamily = EditorialSerifFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                                color = extended.emergencyCardBg
                            )
                            Text(
                                text = "Confirm current service availability",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(extended.warningSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Confirm Philippine Red Cross 143 call",
                                tint = extended.warningText
                            )
                        }
                    }
                }

                // Local emergency services section
                SectionEyebrow(text = "LOCAL EMERGENCY SERVICES")

                EditorialCard(
                    onClick = onOpenLocalHospitals,
                    modifier = Modifier.testTag("contacts_local_hospitals_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(extended.sageSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalHospital,
                                contentDescription = null,
                                tint = extended.sageText
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Add verified local hospital",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (localContacts.isEmpty()) "Name, address, and phone number"
                                else "${localContacts.count { it.category == "HOSPITAL" }} hospital(s) saved in directory",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open local hospital directory",
                            tint = extended.mutedText
                        )
                    }
                }

                EditorialCard(
                    onClick = { showAddBarangayDialog = true },
                    modifier = Modifier.testTag("contacts_barangay_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(extended.softSand),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationCity,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Add barangay or campus response",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Use an official contact source",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add barangay or campus contact",
                            tint = extended.mutedText
                        )
                    }
                }

                // Quick view of user's saved local contacts if any exist
                if (localContacts.isNotEmpty()) {
                    SectionEyebrow(text = "YOUR SAVED LOCAL CONTACTS (${localContacts.size})")
                    localContacts.take(3).forEach { contact ->
                        EditorialCard(
                            onClick = {
                                if (contact.phoneNumber.isNotBlank()) {
                                    onDialLocalContact(contact.name, contact.phoneNumber)
                                } else {
                                    onOpenLocalHospitals()
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = contact.phoneNumber.ifBlank { "Phone number pending" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPillBadge(
                                    text = if (contact.isVerified) "Verified" else "Verify details",
                                    containerColor = if (contact.isVerified) extended.sageSurface else extended.amberSurface,
                                    contentColor = if (contact.isVerified) extended.sageText else extended.amberText
                                )
                            }
                        }
                    }
                }

                VerificationNoticeCard(
                    title = "Verification reminder",
                    body = "Hotline availability and local contact details must be verified against current official sources before relying on them in an emergency."
                )
            }
        }
    }

    if (showAddBarangayDialog) {
        LocalContactEditorDialog(
            initialContact = null,
            defaultCategory = "BARANGAY_CAMPUS",
            onDismiss = { showAddBarangayDialog = false },
            onSave = { contact ->
                onSaveLocalContact(contact)
                showAddBarangayDialog = false
            },
            onDelete = null
        )
    }
}

/**
 * Screen 12 — Local Hospital Directory (Figma 49:728)
 */
@Composable
fun LocalHospitalDirectoryScreen(
    contacts: List<LocalContactEntity>,
    onBack: () -> Unit,
    onSaveContact: (LocalContactEntity) -> Unit,
    onDeleteContact: (Long) -> Unit,
    onDialContact: (String, String) -> Unit
) {
    val extended = LocalFirstAidColors.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var editingContact by remember { mutableStateOf<LocalContactEntity?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    val filtered = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) contacts
        else contacts.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.addressLandmark.contains(searchQuery, ignoreCase = true) ||
                it.phoneNumber.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ZeroWindowInsets,
        topBar = {
            FirstAidSubTopBar(
                title = "Local hospitals",
                onBack = onBack
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryCrimsonButton(
                    text = "Add local hospital",
                    onClick = { showAddDialog = true },
                    icon = Icons.Filled.Add,
                    modifier = Modifier.testTag("hospitals_add_button")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Saved care contacts.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Only use contact details checked against an official source.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search saved contacts") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = extended.mutedText
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = extended.emergencyCardBg,
                            unfocusedBorderColor = extended.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hospitals_search_input")
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        EditorialCard(
                            containerColor = extended.softSand,
                            borderColor = extended.cardBorder
                        ) {
                            Text(
                                text = if (contacts.isEmpty()) "No local contacts added yet"
                                else "No saved contacts match \"$searchQuery\"",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "For safety, AidLine never pre-fills unverified local hospital or barangay phone numbers. Tap \"Add local hospital\" below to store verified contacts offline on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { contact ->
                        EditorialCard(modifier = Modifier.testTag("hospital_card_${contact.id}")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = contact.addressLandmark.ifBlank { "Address and landmark not entered" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = contact.phoneNumber.ifBlank { "Phone number pending" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                StatusPillBadge(
                                    text = if (contact.isVerified) "Verified" else "Verify details",
                                    containerColor = if (contact.isVerified) extended.sageSurface else extended.amberSurface,
                                    contentColor = if (contact.isVerified) extended.sageText else extended.amberText,
                                    borderColor = if (contact.isVerified) extended.sageBorder else extended.amberBorder
                                )
                            }

                            if (contact.sourceChecked.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Source checked: ${contact.sourceChecked}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.mutedText
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SecondaryOutlinedButton(
                                    text = "Edit details",
                                    onClick = { editingContact = contact },
                                    icon = Icons.Filled.Edit,
                                    modifier = Modifier.weight(1f)
                                )
                                if (contact.phoneNumber.isNotBlank()) {
                                    SecondaryOutlinedButton(
                                        text = "Dial",
                                        onClick = { onDialContact(contact.name, contact.phoneNumber) },
                                        icon = Icons.Filled.Call,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        LocalContactEditorDialog(
            initialContact = null,
            defaultCategory = "HOSPITAL",
            onDismiss = { showAddDialog = false },
            onSave = { contact ->
                onSaveContact(contact)
                showAddDialog = false
            },
            onDelete = null
        )
    }

    editingContact?.let { current ->
        LocalContactEditorDialog(
            initialContact = current,
            defaultCategory = current.category,
            onDismiss = { editingContact = null },
            onSave = { updated ->
                onSaveContact(updated)
                editingContact = null
            },
            onDelete = {
                onDeleteContact(current.id)
                editingContact = null
            }
        )
    }
}

@Composable
private fun LocalContactEditorDialog(
    initialContact: LocalContactEntity?,
    defaultCategory: String,
    onDismiss: () -> Unit,
    onSave: (LocalContactEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember(initialContact) { mutableStateOf(initialContact?.name.orEmpty()) }
    var category by remember(initialContact) { mutableStateOf(initialContact?.category ?: defaultCategory) }
    var address by remember(initialContact) { mutableStateOf(initialContact?.addressLandmark.orEmpty()) }
    var phone by remember(initialContact) { mutableStateOf(initialContact?.phoneNumber.orEmpty()) }
    var sourceChecked by remember(initialContact) { mutableStateOf(initialContact?.sourceChecked.orEmpty()) }
    var isVerified by remember(initialContact) { mutableStateOf(initialContact?.isVerified ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialContact == null) "Add local emergency contact" else "Edit contact details",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChipPill(
                        label = "Hospital",
                        selected = category == "HOSPITAL",
                        onClick = { category = "HOSPITAL" }
                    )
                    FilterChipPill(
                        label = "Barangay / Campus",
                        selected = category == "BARANGAY_CAMPUS",
                        onClick = { category = "BARANGAY_CAMPUS" }
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Facility or unit name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_dialog_name_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address and landmark") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_dialog_address_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Official phone number") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_dialog_phone_input")
                )
                OutlinedTextField(
                    value = sourceChecked,
                    onValueChange = { sourceChecked = it },
                    label = { Text("Source verified (e.g., LGU / Hospital page)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isVerified = !isVerified }
                ) {
                    Checkbox(
                        checked = isVerified,
                        onCheckedChange = { isVerified = it }
                    )
                    Text(
                        text = "I verified this number against an official source",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        LocalContactEntity(
                            id = initialContact?.id ?: 0,
                            name = name.trim(),
                            category = category,
                            addressLandmark = address.trim(),
                            phoneNumber = phone.trim(),
                            sourceChecked = sourceChecked.trim(),
                            isVerified = isVerified
                        )
                    )
                },
                modifier = Modifier.testTag("contact_dialog_save_button")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete contact",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
