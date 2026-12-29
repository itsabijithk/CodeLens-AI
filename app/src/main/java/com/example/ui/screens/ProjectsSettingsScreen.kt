package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CodeLensPrompts
import com.example.data.Project
import com.example.data.UiState
import com.example.data.UsageRecord
import com.example.data.UserProfile
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DeleteAccountDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LanguageDropdownButton
import com.example.ui.components.ModeChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalEmerald

@Composable
fun ProjectsSettingsScreen(
    profileState: UiState<UserProfile?>,
    projectsState: UiState<List<Project>>,
    usageState: UiState<UsageRecord?>,
    onOpenProjectInStudio: (Project) -> Unit,
    onSaveProject: (existingId: String?, title: String, desc: String, lang: String, code: String, tagsRaw: String, onDone: () -> Unit) -> Unit,
    onDeleteProject: (String) -> Unit,
    onUpdateProfile: (displayName: String, preferredLanguage: String, skillLevel: String, themeMode: String) -> Unit,
    onSignOut: () -> Unit,
    isDeletingAccount: Boolean,
    deleteAccountError: String?,
    onClearDeleteAccountError: () -> Unit,
    onDeleteAccount: (onDismiss: () -> Unit) -> Unit
) {
    var section by remember { mutableStateOf("projects") }
    var showDialog by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<Project?>(null) }
    var pendingDeleteProject by remember { mutableStateOf<Project?>(null) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val usage = (usageState as? UiState.Success)?.data

    var displayName by remember { mutableStateOf("") }
    var preferredLang by remember { mutableStateOf("Kotlin") }
    var skillLevel by remember { mutableStateOf("intermediate") }
    var themeMode by remember { mutableStateOf("dark") }

    LaunchedEffect(profile?.userId, profile?.displayName, profile?.preferredLanguage, profile?.skillLevel, profile?.themeMode) {
        if (profile != null) {
            displayName = profile.displayName
            preferredLang = profile.preferredLanguage
            skillLevel = profile.skillLevel
            themeMode = profile.themeMode
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            title = if (section == "projects") "Projects" else "Profile & Sync",
            subtitle = "Real-time cloud workspace synced with Web"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip("Projects (${projects.size})", section == "projects", { section = "projects" }, "tab_projects")
            ModeChip("Profile & Settings", section == "settings", { section = "settings" }, "tab_settings")
        }

        if (section == "projects") {
            Button(
                onClick = {
                    editingProject = null
                    showDialog = true
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("new_project_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("New Project")
            }

            if (projects.isEmpty()) {
                EmptyStateCard(
                    title = "No saved projects",
                    hint = "Projects saved on Web or Android appear here automatically in real time."
                )
            } else {
                projects.forEach { proj ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(proj.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                StatusPill(proj.language, MaterialTheme.colorScheme.primary)
                            }
                            if (proj.description.isNotBlank()) {
                                Text(proj.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenProjectInStudio(proj) },
                                    modifier = Modifier.testTag("open_project_${proj.id}")
                                ) {
                                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open in Studio")
                                }
                                IconButton(
                                    onClick = {
                                        editingProject = proj
                                        showDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_project_${proj.id}")
                                ) {
                                    Icon(Icons.Outlined.Save, contentDescription = "Edit project")
                                }
                                IconButton(
                                    onClick = { pendingDeleteProject = proj },
                                    modifier = Modifier.testTag("delete_project_${proj.id}")
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete project", tint = SignalCoral)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatusPill("UID: ${profile?.userId?.take(12).orEmpty()}…", SignalEmerald)
                    Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LanguageDropdownButton(
                            label = "Lang",
                            selected = preferredLang,
                            options = CodeLensPrompts.SUPPORTED_LANGUAGES,
                            onSelect = { preferredLang = it },
                            testTag = "profile_lang_dropdown"
                        )
                        LanguageDropdownButton(
                            label = "Skill",
                            selected = skillLevel,
                            options = CodeLensPrompts.SKILL_LEVELS,
                            onSelect = { skillLevel = it },
                            testTag = "profile_skill_dropdown"
                        )
                    }

                    LanguageDropdownButton(
                        label = "Theme",
                        selected = themeMode,
                        options = CodeLensPrompts.THEME_MODES,
                        onSelect = { themeMode = it },
                        testTag = "profile_theme_dropdown"
                    )

                    Button(
                        onClick = { onUpdateProfile(displayName, preferredLang, skillLevel, themeMode) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button")
                    ) {
                        Text("Save & Sync Settings")
                    }
                }
            }

            // Daily usage breakdown
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Daily AI Usage (${usage?.dateKey ?: "Today"})", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Total: ${usage?.requestCount ?: 0} / ${profile?.dailyQuotaLimit ?: 50}  •  " +
                            "Analyses: ${usage?.analysisCount ?: 0}  •  Debug: ${usage?.debugCount ?: 0}  •  " +
                            "Flowcharts: ${usage?.flowchartCount ?: 0}  •  Tutor: ${usage?.tutorCount ?: 0}  •  " +
                            "Lens: ${usage?.screenshotCount ?: 0}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Manual ecosystem configuration notice
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Manual Console Setup Checklist", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "• Email/Password Auth: Enable in Firebase Console (prepared on Web client).\n" +
                            "• Firebase Storage: Enable manually and deploy /storage.rules if archiving screenshots.\n" +
                            "• Cloud Run & Play Internal Testing: Configured in /web and /INTEGRATION.md.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }

            // Danger Zone: Play-compliant in-app account deletion
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Account Deletion", style = MaterialTheme.typography.titleSmall, color = SignalCoral)
                    Text(
                        "Permanently delete your account, profile, projects, and synced AI history from CodeLens AI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            onClearDeleteAccountError()
                            showDeleteAccountDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_account_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCoral),
                        border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Account")
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showDialog) {
        ProjectEditorDialog(
            initial = editingProject,
            defaultLanguage = preferredLang,
            onDismiss = { showDialog = false },
            onSave = { title, desc, lang, code, tags ->
                onSaveProject(editingProject?.id, title, desc, lang, code, tags) {
                    showDialog = false
                }
            }
        )
    }

    pendingDeleteProject?.let { proj ->
        ConfirmDeleteDialog(
            title = "Delete \"${proj.title}\"?",
            message = "This permanently removes the project from both Android and Web.",
            onConfirm = {
                onDeleteProject(proj.id)
                pendingDeleteProject = null
            },
            onDismiss = { pendingDeleteProject = null }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            isBusy = isDeletingAccount,
            errorMessage = deleteAccountError,
            onConfirmDelete = {
                onDeleteAccount { showDeleteAccountDialog = false }
            },
            onDismiss = {
                onClearDeleteAccountError()
                showDeleteAccountDialog = false
            }
        )
    }
}

@Composable
private fun ProjectEditorDialog(
    initial: Project?,
    defaultLanguage: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var lang by remember { mutableStateOf(initial?.language ?: defaultLanguage) }
    var code by remember { mutableStateOf(initial?.codeSnippet.orEmpty()) }
    var tags by remember { mutableStateOf(initial?.tags?.joinToString(", ").orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Project" else "Edit Project") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth().testTag("project_title_input"))
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                LanguageDropdownButton("Language", lang, CodeLensPrompts.SUPPORTED_LANGUAGES, { lang = it }, "project_lang_dropdown")
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code snippet") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                )
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, desc, lang, code, tags) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_save_project_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
