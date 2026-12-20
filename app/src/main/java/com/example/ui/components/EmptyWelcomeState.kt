package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.AppLanguage
import com.example.data.model.GeminiModelOption
import com.example.data.model.PersonasAndPrompts
import com.example.data.model.StarterPrompt
import com.example.data.model.VoiceGender
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.ToolTeal
import com.example.ui.theme.luxuryGlassInteractive
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun EmptyWelcomeState(
    activeModel: GeminiModelOption,
    deepThinkingEnabled: Boolean,
    isGreetingPlaying: Boolean,
    voiceGender: VoiceGender,
    onSelectVoiceGender: (VoiceGender) -> Unit,
    selectedLanguage: AppLanguage,
    replyInSelectedLanguage: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleReplyInSelectedLanguage: (Boolean) -> Unit,
    onTapEmblemGreeting: (String) -> Unit,
    onSpeakAction: () -> Unit,
    onSnapClarifyAction: () -> Unit,
    onScanAnyAppAction: () -> Unit,
    onDayCalendarAction: () -> Unit,
    onMapsAction: () -> Unit,
    onSelectPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val dateTimeText = remember(nowMillis) {
        SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()).format(Date(nowMillis))
    }
    val hourOfDay = remember(nowMillis) {
        Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    }
    val greeting = remember(hourOfDay, selectedLanguage) {
        selectedLanguage.heroGreeting(hourOfDay)
    }
    val headline = remember(hourOfDay, selectedLanguage) {
        selectedLanguage.heroHeadline(hourOfDay)
    }
    val statusLine = remember(activeModel, deepThinkingEnabled, selectedLanguage) {
        val thinkTag = if (deepThinkingEnabled) "Deep Thinking" else "Fast"
        "${activeModel.displayName} • Cloud Memory • $thinkTag • ${selectedLanguage.label}"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Live date/time pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.surfaceGlass)
                    .border(1.dp, colors.borderStrong, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = dateTimeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Brand Emblem Hero (No user/character avatar)
            BrandEmblemHero(
                isGreetingPlaying = isGreetingPlaying,
                onTapGreeting = {
                    onTapEmblemGreeting(selectedLanguage.spokenHeroGreeting(hourOfDay))
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Gold-ringed Male/Female persona switcher paired with compact glassmorphic Language Selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VoicePersonaSwitcher(
                    selected = voiceGender,
                    onSelect = onSelectVoiceGender,
                    compact = true
                )
                LanguageSelectorPill(
                    selectedLanguage = selectedLanguage,
                    replyInSelectedLanguage = replyInSelectedLanguage,
                    onSelectLanguage = onSelectLanguage,
                    onToggleReplyInSelectedLanguage = onToggleReplyInSelectedLanguage,
                    compact = false
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "AFTABIAN JARVIS • FIRST-CLASS AI",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.goldText,
                    fontWeight = FontWeight.SemiBold
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            CompositionLocalProvider(
                LocalLayoutDirection provides if (selectedLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Compact status line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.success)
                )
                Text(
                    text = statusLine,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.textMuted
                    ),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 5 Luminous Color-Coded Quick Action Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item("qa_speak") {
                    HeroActionChip(
                        label = "Speak",
                        icon = Icons.Outlined.GraphicEq,
                        tint = Color(0xFFA855F7),
                        onClick = onSpeakAction,
                        testTag = "hero_action_speak"
                    )
                }
                item("qa_snap") {
                    HeroActionChip(
                        label = "Snap & Clarify",
                        icon = Icons.Outlined.CameraAlt,
                        tint = Color(0xFF22D3EE),
                        onClick = onSnapClarifyAction,
                        testTag = "hero_action_snap"
                    )
                }
                item("qa_scan") {
                    HeroActionChip(
                        label = "Scan Any App",
                        icon = Icons.Outlined.DocumentScanner,
                        tint = Color(0xFF10B981),
                        onClick = onScanAnyAppAction,
                        testTag = "hero_action_scan"
                    )
                }
                item("qa_calendar") {
                    HeroActionChip(
                        label = "Day Calendar",
                        icon = Icons.Outlined.CalendarMonth,
                        tint = Color(0xFF818CF8),
                        onClick = onDayCalendarAction,
                        testTag = "hero_action_calendar"
                    )
                }
                item("qa_maps") {
                    HeroActionChip(
                        label = "Maps",
                        icon = Icons.Outlined.Map,
                        tint = colors.gold,
                        onClick = onMapsAction,
                        testTag = "hero_action_maps"
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Gradient-edged frosted starter prompt cards matching screenshot
            val prompts = PersonasAndPrompts.starterPrompts
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth >= 420.dp
                if (twoColumns) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StarterPromptCard(
                                prompt = prompts[0],
                                onClick = { onSelectPrompt(prompts[0].prompt) },
                                modifier = Modifier.weight(1f)
                            )
                            StarterPromptCard(
                                prompt = prompts[1],
                                onClick = { onSelectPrompt(prompts[1].prompt) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StarterPromptCard(
                                prompt = prompts[2],
                                onClick = { onSelectPrompt(prompts[2].prompt) },
                                modifier = Modifier.weight(1f)
                            )
                            StarterPromptCard(
                                prompt = prompts[3],
                                onClick = { onSelectPrompt(prompts[3].prompt) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        prompts.forEach { starter ->
                            StarterPromptCard(
                                prompt = starter,
                                onClick = { onSelectPrompt(starter.prompt) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroActionChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = PrismThemeTokens.colors
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .height(42.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = tint.copy(alpha = 0.55f),
                spotColor = tint.copy(alpha = 0.6f)
            )
            .luxuryGlassInteractive(
                shape = shape,
                baseColor = if (colors.isDark) tint.copy(alpha = 0.14f) else colors.surfaceGlass,
                baseBorderColor = tint.copy(alpha = 0.85f),
                hoverBorderColor = Color.White,
                glowTint = tint,
                onClick = onClick
            )
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
private fun StarterPromptCard(
    prompt: StarterPrompt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val icon: ImageVector = when (prompt.id) {
        "code" -> Icons.Outlined.Code
        "brainstorm" -> Icons.Outlined.Lightbulb
        "summarize" -> Icons.Outlined.Summarize
        else -> Icons.Outlined.AutoStories
    }
    val borderBrush = when (prompt.id) {
        "code" -> Brush.linearGradient(
            listOf(Color(0xFFFB923C), colors.gold, Color(0xFFA8762E))
        )
        "brainstorm" -> Brush.linearGradient(
            listOf(Color(0xFFA855F7), Color(0xFF818CF8), colors.gold)
        )
        "summarize" -> Brush.linearGradient(
            listOf(Color(0xFF22D3EE), Color(0xFF818CF8), Color(0xFFA855F7))
        )
        else -> Brush.linearGradient(
            listOf(ToolTeal, colors.gold, Color(0xFFA78BFA))
        )
    }
    val tintBrush = when (prompt.id) {
        "code" -> Brush.linearGradient(
            listOf(Color(0x30FB923C), Color(0x1EE4B56F), Color(0x18150A2E))
        )
        "brainstorm" -> Brush.linearGradient(
            listOf(Color(0x307C3AED), Color(0x1A240852), Color(0x1EE4B56F))
        )
        "summarize" -> Brush.linearGradient(
            listOf(Color(0x2806B6D4), Color(0x1A1E103D), Color(0x1A6366F1))
        )
        else -> Brush.linearGradient(
            listOf(Color(0x262DD4BF), Color(0x1A150A2E), Color(0x1CE4B56F))
        )
    }
    val glowColor = when (prompt.id) {
        "code" -> Color(0xFFFB923C)
        "brainstorm" -> Color(0xFFA855F7)
        "summarize" -> Color(0xFF22D3EE)
        else -> ToolTeal
    }
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = glowColor.copy(alpha = 0.4f),
                spotColor = colors.gold.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(if (colors.isDark) tintBrush else SolidColor(colors.surfaceGlass))
            .border(width = 1.4.dp, brush = borderBrush, shape = shape)
            .luxuryGlassInteractive(
                shape = shape,
                baseColor = Color.Transparent,
                baseBorderColor = Color.Transparent,
                hoverBorderColor = colors.gold,
                glowTint = glowColor,
                onClick = onClick
            )
            .padding(16.dp)
            .testTag("starter_card_${prompt.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.goldSoft)
                        .border(1.dp, colors.goldBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = prompt.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.goldText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            Text(
                text = prompt.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = prompt.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary.copy(alpha = 0.85f)
                )
            )
        }
    }
}
