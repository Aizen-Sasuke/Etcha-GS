package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.HabitViewModel
import com.example.ui.ThemeData
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.rememberIsSystemReducedMotion

@Composable
fun OnboardingModal(
    viewModel: HabitViewModel,
    onDismiss: () -> Unit
) {
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val customHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val ambientMotionEnabled by viewModel.ambientMotionEnabled.collectAsStateWithLifecycle()

    val palette = remember(selectedTheme, customHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customHex, customBgHex)
    }
    val systemReducedMotion = rememberIsSystemReducedMotion()
    val reducedMotion = LocalReducedMotion.current || systemReducedMotion || !ambientMotionEnabled

    val cardBgColor = palette.modalSurface
    val borderColor = palette.border
    val primaryColor = palette.primary
    val onPrimaryColor = palette.onPrimary
    val accentTextColor = palette.accentOnSurface
    val appFont = ThemeStyles.getSelectedFontFamily(selectedFont)
    val textColor = palette.textPrimary
    val secondaryTextColor = palette.textSecondary

    var currentStep by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    Dialog(
        onDismissRequest = {
            viewModel.setHasSeenOnboarding(true)
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(
            LocalEtchaPalette provides palette,
            LocalReducedMotion provides reducedMotion
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassCard(
                    palette = palette,
                    tier = LiquidGlassTier.MODAL,
                    overrideFill = cardBgColor,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .wrapContentHeight()
                        .testTag("onboarding_dialog")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(totalSteps) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(if (idx == currentStep) 20.dp else 8.dp, 8.dp)
                                            .clip(CircleShape)
                                            .background(if (idx == currentStep) primaryColor else borderColor)
                                    )
                                }
                            }

                            TextButton(
                                onClick = {
                                    viewModel.setHasSeenOnboarding(true)
                                    onDismiss()
                                }
                            ) {
                                Text(
                                    text = "Skip",
                                    fontFamily = appFont,
                                    fontSize = 13.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = currentStep,
                            transitionSpec = {
                                if (reducedMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                }
                            },
                            label = "onboarding_step"
                        ) { step ->
                            when (step) {
                                0 -> OnboardingStepView(
                                    icon = "✨",
                                    title = "Welcome to Habit Tracker",
                                    subtitle = "Your distraction-free, privacy-first companion to build lasting routines and master your discipline.",
                                    bulletPoints = listOf(
                                        "💪 Positive Habits" to "Track daily streaks & build consistency",
                                        "🛡️ Sobriety & Vice Avoidance" to "Log clean days and discreet slips",
                                        "📊 Flexible Goals" to "Daily, weekdays, and multi-count targets"
                                    ),
                                    appFont = appFont,
                                    textColor = textColor,
                                    secondaryTextColor = secondaryTextColor,
                                    primaryColor = primaryColor,
                                    accentTextColor = accentTextColor
                                )
                                1 -> OnboardingStepView(
                                    icon = "🌱",
                                    title = "Habit Strength Score",
                                    subtitle = "Never feel demoralized by a single missed day. Our smart health algorithm measures long-term momentum.",
                                    bulletPoints = listOf(
                                        "📈 Exponential Smoothing" to "Consistency stays high even if you miss once",
                                        "💎 Tier Progression" to "Level up from 🌱 Starting to 💎 Mastered",
                                        "🧊 Streak Freeze" to "Protect streaks on sick, rest, or travel days"
                                    ),
                                    appFont = appFont,
                                    textColor = textColor,
                                    secondaryTextColor = secondaryTextColor,
                                    primaryColor = primaryColor,
                                    accentTextColor = accentTextColor
                                )
                                2 -> OnboardingStepView(
                                    icon = "✍️",
                                    title = "Routines & Daily Journal",
                                    subtitle = "Organize habits by time of day and capture your daily reflections and emotional context.",
                                    bulletPoints = listOf(
                                        "🌅 Routine Filtering" to "Filter habits: Morning, Afternoon, Evening",
                                        "🦉 Night Owl Cutoff" to "Midnight to 4 AM rollover offset",
                                        "📝 Daily Reflections" to "Jot down wins, notes, and mood tags"
                                    ),
                                    appFont = appFont,
                                    textColor = textColor,
                                    secondaryTextColor = secondaryTextColor,
                                    primaryColor = primaryColor,
                                    accentTextColor = accentTextColor
                                )
                                else -> OnboardingStepView(
                                    icon = "🎨",
                                    title = "Personalized & 100% Offline",
                                    subtitle = "Tailor every visual aspect. Your data is stored strictly on your device in local SQLite with full export capabilities.",
                                    bulletPoints = listOf(
                                        "🎭 Curated Themes" to "${ThemeData.ALL_THEMES.size} crafted themes & Liquid Glass depth",
                                        "⚡ Home Screen Widget" to "Check in with 1 tap directly from launcher",
                                        "🔒 Total Privacy" to "Zero accounts, zero trackers, offline backup"
                                    ),
                                    appFont = appFont,
                                    textColor = textColor,
                                    secondaryTextColor = secondaryTextColor,
                                    primaryColor = primaryColor,
                                    accentTextColor = accentTextColor
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (currentStep > 0) {
                                OutlinedButton(
                                    onClick = { currentStep-- },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, borderColor)
                                ) {
                                    Text(text = "Back", fontFamily = appFont, fontSize = 14.sp, color = textColor)
                                }
                            }

                            Button(
                                onClick = {
                                    if (currentStep < totalSteps - 1) {
                                        currentStep++
                                    } else {
                                        viewModel.setHasSeenOnboarding(true)
                                        onDismiss()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = onPrimaryColor),
                                modifier = Modifier.weight(if (currentStep > 0) 1.5f else 1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (currentStep == totalSteps - 1) "Get Started 🚀" else "Next →",
                                    fontFamily = appFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onPrimaryColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepView(
    icon: String,
    title: String,
    subtitle: String,
    bulletPoints: List<Pair<String, String>>,
    appFont: FontFamily,
    textColor: Color,
    secondaryTextColor: Color,
    primaryColor: Color,
    accentTextColor: Color
) {
    val palette = LocalEtchaPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(primaryColor.copy(alpha = 0.15f))
                .border(1.dp, primaryColor.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = icon, fontSize = 32.sp)
        }

        Text(
            text = title,
            fontFamily = appFont,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center
        )

        Text(
            text = subtitle,
            fontFamily = appFont,
            fontSize = 12.sp,
            color = secondaryTextColor,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp
        )

        LiquidGlassCard(
            palette = palette,
            tier = LiquidGlassTier.SUBTLE,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bulletPoints.forEach { (heading, desc) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(text = "•", color = accentTextColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Column {
                            Text(text = heading, fontFamily = appFont, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                            Text(text = desc, fontFamily = appFont, fontSize = 11.sp, color = secondaryTextColor)
                        }
                    }
                }
            }
        }
    }
}
