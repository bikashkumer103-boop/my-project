package com.stonic.airemote.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.stonic.airemote.model.AgentWorkflow
import com.stonic.airemote.model.AssistantLanguage
import com.stonic.airemote.model.AssistantSettings
import com.stonic.airemote.model.CharacterConfig
import com.stonic.airemote.model.NoteItem
import com.stonic.airemote.model.SessionEntry
import com.stonic.airemote.model.TodoItem
import com.stonic.airemote.model.WorkflowIcon
import com.stonic.airemote.ui.theme.StonicColors

@Composable
fun HudModalContainer(
    title: String,
    accent: Color = StonicColors.CyanGlow,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0A1619),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = accent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = StonicColors.TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = StonicColors.CardBorder)
                Spacer(modifier = Modifier.height(12.dp))
                content()
            }
        }
    }
}

@Composable
private fun hudFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = StonicColors.CyanGlow,
    unfocusedBorderColor = StonicColors.CardBorder,
    focusedTextColor = StonicColors.TextPrimary,
    unfocusedTextColor = StonicColors.TextPrimary,
    focusedLabelColor = StonicColors.CyanGlow,
    unfocusedLabelColor = StonicColors.TextSecondary,
    cursorColor = StonicColors.CyanGlow
)

@Composable
fun CharacterModal(
    config: CharacterConfig,
    onSave: (CharacterConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(config.name) }
    var callLabel by remember { mutableStateOf(config.callButtonLabel) }
    var prompt by remember { mutableStateOf(config.personaPrompt) }
    var language by remember { mutableStateOf(config.language) }
    var rate by remember { mutableFloatStateOf(config.speechRate) }
    var pitch by remember { mutableFloatStateOf(config.pitch) }

    HudModalContainer(
        title = "CHARACTER",
        accent = StonicColors.CoralRed,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Assistant Name") },
                singleLine = true,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = callLabel,
                onValueChange = { callLabel = it },
                label = { Text("Call Button Label") },
                singleLine = true,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Voice Language", color = StonicColors.TextSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistantLanguage.entries.forEach { lang ->
                    val selected = language == lang
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { language = lang },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) StonicColors.CoralRed.copy(alpha = 0.2f) else StonicColors.InnerCardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) StonicColors.CoralRed else StonicColors.CardBorder
                        )
                    ) {
                        Text(
                            text = when (lang) {
                                AssistantLanguage.AUTO -> "Auto"
                                AssistantLanguage.BENGALI -> "বাংলা"
                                AssistantLanguage.ENGLISH -> "English"
                            },
                            color = StonicColors.TextPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                        )
                    }
                }
            }
            Text("Speech Speed: ${"%.1f".format(rate)}x", color = StonicColors.TextSecondary, fontSize = 12.sp)
            Slider(
                value = rate,
                onValueChange = { rate = it },
                valueRange = 0.7f..1.5f,
                colors = SliderDefaults.colors(
                    thumbColor = StonicColors.CoralRed,
                    activeTrackColor = StonicColors.CoralRed
                )
            )
            Text("Voice Pitch: ${"%.1f".format(pitch)}x", color = StonicColors.TextSecondary, fontSize = 12.sp)
            Slider(
                value = pitch,
                onValueChange = { pitch = it },
                valueRange = 0.7f..1.4f,
                colors = SliderDefaults.colors(
                    thumbColor = StonicColors.CoralRed,
                    activeTrackColor = StonicColors.CoralRed
                )
            )
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Persona Prompt") },
                minLines = 3,
                maxLines = 4,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSave(
                        CharacterConfig(
                            name = name.ifBlank { "Stonic AI" },
                            callButtonLabel = callLabel.ifBlank { "CALL BABE" },
                            personaPrompt = prompt,
                            language = language,
                            speechRate = rate,
                            pitch = pitch
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StonicColors.CoralRed),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Character", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SettingsModal(
    settings: AssistantSettings,
    onSave: (AssistantSettings) -> Unit,
    onTestPc: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var apiKey by remember { mutableStateOf(settings.geminiApiKey) }
    var model by remember { mutableStateOf(settings.geminiModel) }
    var bgEnabled by remember { mutableStateOf(settings.backgroundServiceEnabled) }
    var continuous by remember { mutableStateOf(settings.continuousHandsFree) }
    var autoBoot by remember { mutableStateOf(settings.autoStartOnBoot) }
    var pcUrl by remember { mutableStateOf(settings.pcHostUrl) }
    var pcName by remember { mutableStateOf(settings.pcDisplayName) }

    HudModalContainer(
        title = "SETTINGS",
        accent = StonicColors.SilverSlate,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("Gemini API Key (Optional for Full AI)") },
                singleLine = true,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Gemini Model") },
                singleLine = true,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            SettingSwitchRow("Background Voice Service", bgEnabled) { bgEnabled = it }
            SettingSwitchRow("Continuous Hands-Free Loop", continuous) { continuous = it }
            SettingSwitchRow("Auto-Start on Phone Boot", autoBoot) { autoBoot = it }

            HorizontalDivider(color = StonicColors.CardBorder)

            OutlinedTextField(
                value = pcName,
                onValueChange = { pcName = it },
                label = { Text("PC Label") },
                singleLine = true,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pcUrl,
                onValueChange = { pcUrl = it },
                label = { Text("PC Bridge URL (e.g. http://192.168.1.5:8765)") },
                singleLine = true,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { onTestPc(pcUrl) },
                border = BorderStroke(1.dp, StonicColors.CyanGlow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ping PC Bridge", color = StonicColors.CyanGlow)
            }
            Button(
                onClick = {
                    onSave(
                        AssistantSettings(
                            geminiApiKey = apiKey.trim(),
                            geminiModel = model.trim().ifEmpty { "gemini-2.5-flash" },
                            backgroundServiceEnabled = bgEnabled,
                            continuousHandsFree = continuous,
                            autoStartOnBoot = autoBoot,
                            pcHostUrl = pcUrl.trim(),
                            pcDisplayName = pcName.trim().ifEmpty { "Stonic – Windows" }
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StonicColors.CyanGlow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Settings", color = Color(0xFF041417), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = StonicColors.TextPrimary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF041417),
                checkedTrackColor = StonicColors.CyanGlow
            )
        )
    }
}

@Composable
fun SessionsModal(
    sessions: List<SessionEntry>,
    onSendTextCommand: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    HudModalContainer(
        title = "SESSIONS & COMMANDS",
        accent = StonicColors.CyanGlow,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Type command (বাংলা / English)...", fontSize = 13.sp) },
                    singleLine = true,
                    colors = hudFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendTextCommand(input.trim())
                            input = ""
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .background(StonicColors.CyanGlow, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = Color(0xFF041417)
                    )
                }
            }

            if (sessions.isEmpty()) {
                Text(
                    text = "No sessions yet. Tap CALL BABE or type a command above.",
                    color = StonicColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sessions, key = { it.id }) { entry ->
                        Surface(
                            color = StonicColors.InnerCardSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StonicColors.CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "You: ${entry.userText}",
                                    color = StonicColors.CyanGlow,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = entry.assistantReply,
                                    color = StonicColors.TextPrimary,
                                    fontSize = 13.sp
                                )
                                if (entry.actionSummary.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = entry.actionSummary,
                                        color = StonicColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
                TextButton(onClick = onClear, modifier = Modifier.align(Alignment.End)) {
                    Text("Clear History", color = StonicColors.CoralRed, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun TodoModal(
    todos: List<TodoItem>,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newTask by remember { mutableStateOf("") }

    HudModalContainer(title = "TO-DO LIST", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newTask,
                    onValueChange = { newTask = it },
                    placeholder = { Text("Add a new task...", fontSize = 13.sp) },
                    singleLine = true,
                    colors = hudFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        if (newTask.isNotBlank()) {
                            onAdd(newTask)
                            newTask = ""
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .background(StonicColors.CyanGlow, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add To-Do",
                        tint = Color(0xFF041417)
                    )
                }
            }

            if (todos.isEmpty()) {
                Text(
                    text = "Nothing for today. Add one above or say \"Add todo buy milk\".",
                    color = StonicColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(todos, key = { it.id }) { item ->
                        Surface(
                            color = StonicColors.InnerCardSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StonicColors.CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(item.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (item.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (item.isDone) StonicColors.OnlineGreen else StonicColors.CyanGlow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.title,
                                    color = if (item.isDone) StonicColors.TextSecondary else StonicColors.TextPrimary,
                                    textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDelete(item.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = StonicColors.CoralRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotesModal(
    notes: List<NoteItem>,
    onAdd: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    HudModalContainer(title = "NOTES", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Write an idea...") },
                minLines = 2,
                maxLines = 4,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (body.isNotBlank() || title.isNotBlank()) {
                        onAdd(title.ifBlank { "Idea" }, body.ifBlank { title })
                        title = ""
                        body = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = StonicColors.CyanGlow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Note", color = Color(0xFF041417), fontWeight = FontWeight.Bold)
            }

            if (notes.isNotEmpty()) {
                HorizontalDivider(color = StonicColors.CardBorder)
                LazyColumn(
                    modifier = Modifier.heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        Surface(
                            color = StonicColors.InnerCardSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StonicColors.CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title,
                                        color = StonicColors.CyanGlow,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (note.content.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = note.content,
                                            color = StonicColors.TextPrimary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                IconButton(onClick = { onDelete(note.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = StonicColors.CoralRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkflowModal(
    workflow: AgentWorkflow?,
    onSave: (AgentWorkflow) -> Unit,
    onRun: (AgentWorkflow) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(workflow?.title ?: "") }
    var subtitle by remember { mutableStateOf(workflow?.subtitle ?: "Voice Workflow") }
    var command by remember { mutableStateOf(workflow?.promptCommand ?: "") }

    HudModalContainer(title = "AI WORKFLOW", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Workflow Name") },
                singleLine = true,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Subtitle") },
                singleLine = true,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                label = { Text("Voice/AI Command to Execute") },
                minLines = 2,
                colors = hudFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val updated = (workflow ?: AgentWorkflow(
                            title = title,
                            subtitle = subtitle,
                            icon = WorkflowIcon.CUSTOM
                        )).copy(
                            title = title.ifBlank { "Custom Agent" },
                            subtitle = subtitle.ifBlank { "Ready" },
                            promptCommand = command,
                            isConfigured = command.isNotBlank()
                        )
                        onSave(updated)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StonicColors.CyanGlow),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save", color = Color(0xFF041417), fontWeight = FontWeight.Bold)
                }
                if (workflow != null && command.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            onRun(workflow.copy(promptCommand = command))
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, StonicColors.OnlineGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = StonicColors.OnlineGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run", color = StonicColors.OnlineGreen)
                    }
                }
            }
            if (workflow != null) {
                TextButton(
                    onClick = {
                        onDelete(workflow.id)
                        onDismiss()
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Delete Workflow", color = StonicColors.CoralRed, fontSize = 12.sp)
                }
            }
        }
    }
}
