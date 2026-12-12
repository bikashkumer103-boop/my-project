package com.stonic.airemote.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stonic.airemote.model.AgentWorkflow
import com.stonic.airemote.model.PcStatus
import com.stonic.airemote.model.VoicePhase
import com.stonic.airemote.model.WorkflowIcon
import com.stonic.airemote.ui.theme.StonicColors

@Composable
fun HudGridBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = StonicColors.Background)

        // Ambient radial teal glow behind the center-right avatar region
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x331B6B73),
                    Color(0x110D3B40),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.72f, size.height * 0.45f),
                radius = size.width * 0.75f
            ),
            radius = size.width * 0.75f,
            center = Offset(size.width * 0.72f, size.height * 0.45f)
        )

        val cell = 34.dp.toPx()
        var x = 0f
        while (x <= size.width) {
            drawLine(
                color = StonicColors.GridLine.copy(alpha = 0.55f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += cell
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(
                color = StonicColors.GridLine.copy(alpha = 0.55f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += cell
        }
    }
}

@Composable
fun PcStatusWidget(
    pcStatus: PcStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (pcStatus.isOnline) StonicColors.CyanGlow else StonicColors.OfflineAmber
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.85f),
                            accent.copy(alpha = 0.25f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .border(
                        width = 1.dp,
                        color = accent.copy(alpha = 0.35f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box {
                    Icon(
                        imageVector = Icons.Rounded.Computer,
                        contentDescription = "PC Status",
                        tint = accent,
                        modifier = Modifier.size(38.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .align(Alignment.TopEnd)
                            .background(
                                color = if (pcStatus.isOnline) StonicColors.CyanGlow else StonicColors.OfflineAmber,
                                shape = CircleShape
                            )
                            .border(1.5.dp, StonicColors.Background, CircleShape)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = pcStatus.hostName,
            color = StonicColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = pcStatus.osLabel,
            color = StonicColors.TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WorkflowMiniCard(
    workflow: AgentWorkflow,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = StonicColors.InnerCardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StonicColors.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(Color(0xFF1C2E33), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF2D4950), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                when (workflow.icon) {
                    WorkflowIcon.MARKET -> Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                        contentDescription = null,
                        tint = StonicColors.CyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    WorkflowIcon.LETTER_P -> Text(
                        text = "P",
                        color = StonicColors.TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    WorkflowIcon.MUSIC -> Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = StonicColors.CyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    WorkflowIcon.CALL -> Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = StonicColors.OnlineGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    WorkflowIcon.PC_REMOTE -> Icon(
                        imageVector = Icons.Rounded.Computer,
                        contentDescription = null,
                        tint = StonicColors.CyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    WorkflowIcon.CUSTOM -> Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = null,
                        tint = StonicColors.CyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workflow.title,
                    color = StonicColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = workflow.subtitle,
                    color = StonicColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val HudTabShape = GenericShape { size, _ ->
    val cut = 14f
    moveTo(0f, cut)
    lineTo(cut, 0f)
    lineTo(size.width - cut, 0f)
    lineTo(size.width, size.height * 0.48f)
    lineTo(size.width - cut, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
fun CircuitHudTab(
    title: String,
    icon: ImageVector,
    accent: Color,
    connectorStyle: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(0.68f)
                .height(42.dp)
                .clip(HudTabShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.24f),
                            Color(0xAA0F1E22)
                        )
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.65f), HudTabShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(accent.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                    .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = StonicColors.TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .background(accent, CircleShape)
            )
        }

        // Circuit trace line extending toward the holographic companion
        Canvas(
            modifier = Modifier
                .weight(0.32f)
                .height(42.dp)
        ) {
            val midY = size.height / 2f
            val path = Path().apply {
                moveTo(0f, midY)
                when (connectorStyle) {
                    0 -> {
                        lineTo(size.width * 0.42f, midY)
                        lineTo(size.width * 0.68f, size.height * 0.85f)
                        lineTo(size.width * 0.92f, size.height * 0.85f)
                    }
                    1 -> {
                        lineTo(size.width * 0.92f, midY)
                    }
                    else -> {
                        lineTo(size.width * 0.42f, midY)
                        lineTo(size.width * 0.68f, size.height * 0.15f)
                        lineTo(size.width * 0.92f, size.height * 0.15f)
                    }
                }
            }
            drawPath(
                path = path,
                color = accent.copy(alpha = 0.85f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )
            val endY = when (connectorStyle) {
                0 -> size.height * 0.85f
                1 -> midY
                else -> size.height * 0.15f
            }
            drawCircle(
                color = accent.copy(alpha = 0.35f),
                radius = 9f,
                center = Offset(size.width * 0.92f, endY)
            )
            drawCircle(
                color = accent,
                radius = 4.5f,
                center = Offset(size.width * 0.92f, endY)
            )
        }
    }
}

@Composable
fun HolographicCompanion(
    voicePhase: VoicePhase,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "holo")
    val duration = when (voicePhase) {
        VoicePhase.IDLE -> 2600
        VoicePhase.LISTENING -> 900
        VoicePhase.THINKING -> 650
        VoicePhase.SPEAKING -> 750
    }
    val pulse by transition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val auraColor = when (voicePhase) {
        VoicePhase.IDLE -> StonicColors.CyanGlow
        VoicePhase.LISTENING -> StonicColors.OnlineGreen
        VoicePhase.THINKING -> Color(0xFF7CE8FF)
        VoicePhase.SPEAKING -> StonicColors.CyanGlow
    }

    Canvas(modifier = modifier) {
        val cx = size.width * 0.52f
        val cy = size.height * 0.50f

        // Outer holographic aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    auraColor.copy(alpha = 0.42f * (pulse / 1.15f)),
                    auraColor.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.62f * pulse
            ),
            radius = size.minDimension * 0.62f * pulse,
            center = Offset(cx, cy)
        )

        // Flowing holographic companion hair & shoulder silhouette
        val silhouettePath = Path().apply {
            // Shoulders base
            moveTo(size.width * 0.14f, size.height * 0.88f)
            cubicTo(
                size.width * 0.22f, size.height * 0.66f,
                size.width * 0.32f, size.height * 0.60f,
                size.width * 0.34f, size.height * 0.48f
            )
            // Flowing hair left
            cubicTo(
                size.width * 0.24f, size.height * 0.36f,
                size.width * 0.28f, size.height * 0.15f,
                size.width * 0.52f, size.height * 0.14f
            )
            // Crown & face profile right
            cubicTo(
                size.width * 0.72f, size.height * 0.14f,
                size.width * 0.80f, size.height * 0.32f,
                size.width * 0.74f, size.height * 0.48f
            )
            // Neck & right shoulder
            cubicTo(
                size.width * 0.72f, size.height * 0.60f,
                size.width * 0.84f, size.height * 0.70f,
                size.width * 0.90f, size.height * 0.88f
            )
            cubicTo(
                size.width * 0.62f, size.height * 0.96f,
                size.width * 0.34f, size.height * 0.96f,
                size.width * 0.14f, size.height * 0.88f
            )
            close()
        }

        drawPath(
            path = silhouettePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFE0FCFF).copy(alpha = 0.92f),
                    auraColor.copy(alpha = 0.75f),
                    Color(0xFF0A4954).copy(alpha = 0.45f)
                )
            )
        )

        // Bright energy rim highlight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.9f), Color.Transparent),
                center = Offset(size.width * 0.60f, size.height * 0.38f),
                radius = size.minDimension * 0.22f
            ),
            radius = size.minDimension * 0.22f,
            center = Offset(size.width * 0.60f, size.height * 0.38f)
        )

        // Subtle scanlines over hologram
        var lineY = size.height * 0.18f
        while (lineY < size.height * 0.88f) {
            drawLine(
                color = Color(0x26050C0E),
                start = Offset(size.width * 0.15f, lineY),
                end = Offset(size.width * 0.88f, lineY),
                strokeWidth = 1.5f
            )
            lineY += 5.dp.toPx()
        }
    }
}

@Composable
fun CallAssistantButton(
    label: String,
    voicePhase: VoicePhase,
    isCallActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = when {
        voicePhase == VoicePhase.LISTENING -> StonicColors.OnlineGreen
        isCallActive -> StonicColors.CoralRed
        else -> StonicColors.CyanGlow
    }
    val displayText = when {
        voicePhase == VoicePhase.LISTENING -> "LISTENING..."
        voicePhase == VoicePhase.THINKING -> "THINKING..."
        voicePhase == VoicePhase.SPEAKING -> "SPEAKING..."
        isCallActive -> "END CALL"
        else -> label.uppercase()
    }

    val icon = when {
        voicePhase != VoicePhase.IDLE -> Icons.Rounded.GraphicEq
        isCallActive -> Icons.Rounded.PhoneDisabled
        else -> Icons.Rounded.Call
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        color = Color(0xFF081418),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.5.dp, activeColor),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = displayText,
                tint = activeColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = displayText,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun HudTabColumn(
    onCharacterClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSessionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CircuitHudTab(
            title = "CHARACTER",
            icon = Icons.Rounded.Person,
            accent = StonicColors.CoralRed,
            connectorStyle = 0,
            onClick = onCharacterClick
        )
        CircuitHudTab(
            title = "SETTINGS",
            icon = Icons.Rounded.Settings,
            accent = StonicColors.SilverSlate,
            connectorStyle = 1,
            onClick = onSettingsClick
        )
        CircuitHudTab(
            title = "SESSIONS",
            icon = Icons.Rounded.Search,
            accent = StonicColors.CyanGlow,
            connectorStyle = 2,
            onClick = onSessionsClick
        )
    }
}
