package com.stonic.airemote.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stonic.airemote.data.StonicRepository
import com.stonic.airemote.model.AgentWorkflow
import com.stonic.airemote.ui.components.CallAssistantButton
import com.stonic.airemote.ui.components.HolographicCompanion
import com.stonic.airemote.ui.components.HudGridBackground
import com.stonic.airemote.ui.components.HudTabColumn
import com.stonic.airemote.ui.components.PcStatusWidget
import com.stonic.airemote.ui.components.WorkflowMiniCard
import com.stonic.airemote.ui.theme.StonicColors
import kotlinx.coroutines.launch

private enum class ActiveModal {
    NONE,
    CHARACTER,
    SETTINGS,
    SESSIONS,
    TODO,
    NOTES,
    WORKFLOW
}

@Composable
fun DashboardScreen(
    repository: StonicRepository,
    onCallButtonClick: () -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onSubmitTextCommand: (String) -> Unit,
    onPingPc: (String) -> Unit,
    onRequestPermissions: () -> Unit
) {
    val todos by repository.todos.collectAsState()
    val notes by repository.notes.collectAsState()
    val workflows by repository.workflows.collectAsState()
    val character by repository.character.collectAsState()
    val settings by repository.settings.collectAsState()
    val sessions by repository.sessions.collectAsState()
    val pcStatus by repository.pcStatus.collectAsState()
    val voicePhase by repository.voicePhase.collectAsState()
    val liveTranscript by repository.liveTranscript.collectAsState()
    val isCallActive by repository.isCallActive.collectAsState()
    val serviceRunning by repository.serviceRunning.collectAsState()

    var activeModal by remember { mutableStateOf(ActiveModal.NONE) }
    var editingWorkflow by remember { mutableStateOf<AgentWorkflow?>(null) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF081417),
                drawerContentColor = StonicColors.TextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "STONIC AI REMOTE",
                        color = StonicColors.CyanGlow,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = if (serviceRunning) "Background Service: ACTIVE" else "Background Service: PAUSED",
                        color = if (serviceRunning) StonicColors.OnlineGreen else StonicColors.OfflineAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(
                        onClick = { onToggleBackgroundService(!serviceRunning) },
                        border = BorderStroke(1.dp, StonicColors.CyanGlow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = StonicColors.CyanGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (serviceRunning) "Pause Background Service" else "Start Background Service",
                            color = StonicColors.CyanGlow
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestPermissions,
                        border = BorderStroke(1.dp, StonicColors.CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Phone / Mic / Contacts Permissions", color = StonicColors.TextPrimary, fontSize = 12.sp)
                    }

                    HorizontalDivider(color = StonicColors.CardBorder)

                    Text(
                        text = "Voice Commands (বাংলা / Banglish / EN)",
                        color = StonicColors.CyanGlow,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val examples = listOf(
                        "• \"Call Mom\" / \"মা কে কল দাও\"",
                        "• \"Play Arijit Singh\" / \"গান চালাও\"",
                        "• \"WhatsApp Rahim hello\" / \"রহিমকে মেসেজ দাও\"",
                        "• \"Add todo buy milk\" / \"টুডু যোগ করো বাজার\"",
                        "• \"Note: project idea\" / \"নোট লেখো...\"",
                        "• \"Open YouTube\" / \"ইউটিউব খোলো\"",
                        "• \"Set alarm 6:30 am\" / \"Flashlight on\"",
                        "• \"PC pause\" / \"PC lock\""
                    )
                    examples.forEach { line ->
                        Text(text = line, color = StonicColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            HudGridBackground()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { scope.launch { drawerState.open() } },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Menu",
                            tint = StonicColors.TextPrimary
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SmartToy,
                            contentDescription = null,
                            tint = StonicColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "STONIC AI REMOTE",
                            color = StonicColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { onToggleBackgroundService(!serviceRunning) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(
                                    color = if (serviceRunning) StonicColors.OnlineGreen else StonicColors.OfflineAmber,
                                    shape = CircleShape
                                )
                        )
                    }
                }

                // Top Row: AI Agents & Workflows + PC Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Left Card: AI AGENTS & WORKFLOWS
                    Surface(
                        modifier = Modifier.weight(1.06f),
                        color = StonicColors.CardSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, StonicColors.CardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AI AGENTS &\nWORKFLOWS",
                                    color = StonicColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        editingWorkflow = null
                                        activeModal = ActiveModal.WORKFLOW
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add Workflow",
                                        tint = StonicColors.CyanGlow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            workflows.take(2).forEach { wf ->
                                WorkflowMiniCard(
                                    workflow = wf,
                                    onClick = {
                                        if (wf.isConfigured && wf.promptCommand.isNotBlank()) {
                                            onSubmitTextCommand(wf.promptCommand)
                                        } else {
                                            editingWorkflow = wf
                                            activeModal = ActiveModal.WORKFLOW
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Right Widget: Your PC is online
                    PcStatusWidget(
                        pcStatus = pcStatus,
                        onClick = { onPingPc(settings.pcHostUrl) },
                        modifier = Modifier.weight(0.94f)
                    )
                }

                // Middle Hero Row: Circuit HUD Tabs + Holographic Companion & CALL BABE button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudTabColumn(
                        onCharacterClick = { activeModal = ActiveModal.CHARACTER },
                        onSettingsClick = { activeModal = ActiveModal.SETTINGS },
                        onSessionsClick = { activeModal = ActiveModal.SESSIONS },
                        modifier = Modifier.weight(0.49f)
                    )

                    Box(
                        modifier = Modifier
                            .weight(0.51f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        HolographicCompanion(
                            voicePhase = voicePhase,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 20.dp)
                        )
                        CallAssistantButton(
                            label = character.callButtonLabel,
                            voicePhase = voicePhase,
                            isCallActive = isCallActive,
                            onClick = onCallButtonClick,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp)
                        )
                    }
                }

                // Live Transcript Pill (when speaking/listening or last reply)
                if (liveTranscript.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { activeModal = ActiveModal.SESSIONS },
                        color = Color(0xCC0D1E22),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StonicColors.CyanGlow.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = liveTranscript,
                            color = StonicColors.TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Bottom Row: TO-DO LIST & NOTES Cards
                val pendingTodos = todos.count { !it.isDone }
                val progressFraction = if (todos.isEmpty()) 0f else {
                    todos.count { it.isDone }.toFloat() / todos.size.toFloat()
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // TO-DO LIST Card
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(210.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { activeModal = ActiveModal.TODO },
                        color = StonicColors.CardSurface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, StonicColors.CardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "TO-DO LIST",
                                color = StonicColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = pendingTodos.toString(),
                                    color = StonicColors.TextPrimary,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "left",
                                    color = StonicColors.TextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open To-Do",
                                    tint = StonicColors.TextSecondary,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(Color(0xFF1B2E33), RoundedCornerShape(2.dp))
                            ) {
                                if (progressFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progressFraction)
                                            .height(3.dp)
                                            .background(StonicColors.CyanGlow, RoundedCornerShape(2.dp))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            if (todos.isEmpty()) {
                                Text(
                                    text = "Nothing for today",
                                    color = StonicColors.OfflineAmber,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap to add a to-do",
                                    color = StonicColors.TextSecondary,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                todos.take(2).forEach { task ->
                                    Text(
                                        text = "• ${task.title}",
                                        color = StonicColors.TextPrimary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(0.6f))
                        }
                    }

                    // NOTES Card
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(210.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { activeModal = ActiveModal.NOTES },
                        color = StonicColors.CardSurface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, StonicColors.CardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "NOTES",
                                color = StonicColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = notes.size.toString(),
                                    color = StonicColors.TextPrimary,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "notes",
                                    color = StonicColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { activeModal = ActiveModal.NOTES },
                                    color = Color(0xFF0F2D33),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, StonicColors.CyanGlow)
                                ) {
                                    Text(
                                        text = "+ New",
                                        color = StonicColors.CyanGlow,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            if (notes.isEmpty()) {
                                Text(
                                    text = "Your notebook",
                                    color = StonicColors.OfflineAmber,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap New to write an idea",
                                    color = StonicColors.TextSecondary,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                val latest = notes.first()
                                Text(
                                    text = latest.title,
                                    color = StonicColors.CyanGlow,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = latest.content,
                                    color = StonicColors.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.weight(0.6f))
                        }
                    }
                }
            }
        }
    }

    when (activeModal) {
        ActiveModal.CHARACTER -> CharacterModal(
            config = character,
            onSave = { repository.updateCharacter(it) },
            onDismiss = { activeModal = ActiveModal.NONE }
        )
        ActiveModal.SETTINGS -> SettingsModal(
            settings = settings,
            onSave = {
                repository.updateSettings(it)
                onToggleBackgroundService(it.backgroundServiceEnabled)
            },
            onTestPc = onPingPc,
            onDismiss = { activeModal = ActiveModal.NONE }
        )
        ActiveModal.SESSIONS -> SessionsModal(
            sessions = sessions,
            onSendTextCommand = onSubmitTextCommand,
            onClear = { repository.clearSessions() },
            onDismiss = { activeModal = ActiveModal.NONE }
        )
        ActiveModal.TODO -> TodoModal(
            todos = todos,
            onAdd = { repository.addTodo(it) },
            onToggle = { repository.toggleTodo(it) },
            onDelete = { repository.deleteTodo(it) },
            onDismiss = { activeModal = ActiveModal.NONE }
        )
        ActiveModal.NOTES -> NotesModal(
            notes = notes,
            onAdd = { t, c -> repository.addNote(t, c) },
            onDelete = { repository.deleteNote(it) },
            onDismiss = { activeModal = ActiveModal.NONE }
        )
        ActiveModal.WORKFLOW -> WorkflowModal(
            workflow = editingWorkflow,
            onSave = { repository.upsertWorkflow(it) },
            onRun = { wf -> onSubmitTextCommand(wf.promptCommand) },
            onDelete = { repository.deleteWorkflow(it) },
            onDismiss = { activeModal = ActiveModal.NONE }
        )
        ActiveModal.NONE -> Unit
    }
}
