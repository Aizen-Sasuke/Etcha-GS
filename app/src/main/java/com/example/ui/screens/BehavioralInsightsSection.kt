package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.CorrelationInsightsSnapshot
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.recessedWell

@Composable
fun BehavioralInsightsSection(
    insights: CorrelationInsightsSnapshot,
    appFont: FontFamily,
    primaryColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    cardStroke: BorderStroke,
    textColor: Color,
    secondaryTextColor: Color,
    isLight: Boolean,
    isGlass: Boolean,
    onAdjustReminder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEtchaPalette.current
    val primaryAccent = remember(primaryColor, palette) {
        ThemeStyles.accentOnSurface(primaryColor, palette.modalSurface, fallbackInk = textColor)
    }
    val dangerColor = palette.danger
    val positiveColor = palette.positive

    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("behavioral_insights_section")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = 0.14f))
                            .border(0.5.dp, primaryColor.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🧠", fontSize = 18.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Behavioral Insights",
                            fontFamily = appFont,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Text(
                            text = "90-day correlation & weekday drop-off patterns",
                            fontFamily = appFont,
                            fontSize = 11.5.sp,
                            color = secondaryTextColor
                        )
                    }
                }
            }

            if (!insights.hasEnoughData) {
                val progress = (insights.loggedDaysCount.toFloat() / insights.requiredDaysCount.coerceAtLeast(1).toFloat())
                    .coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Log ${insights.requiredDaysCount} distinct days to unlock habit pairings",
                            fontFamily = appFont,
                            fontSize = 12.sp,
                            color = secondaryTextColor,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${insights.loggedDaysCount}/${insights.requiredDaysCount}d",
                            fontFamily = appFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .recessedWell(RoundedCornerShape(4.dp), isLight = isLight)
                            .clip(RoundedCornerShape(4.dp)),
                        color = primaryColor,
                        trackColor = borderColor.copy(alpha = 0.32f)
                    )
                }
            } else {
                insights.weekdayDropOff?.let { drop ->
                    LiquidGlassCard(
                        palette = palette,
                        tier = LiquidGlassTier.SUBTLE,
                        shape = RoundedCornerShape(14.dp),
                        overrideFill = primaryColor.copy(alpha = 0.10f),
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📉 ${drop.weakestDayName} Drop-Off",
                                    fontFamily = appFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(dangerColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "-${drop.dropPercentPoints}% vs avg",
                                        fontFamily = appFont,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = dangerColor
                                    )
                                }
                            }
                            Text(
                                text = "${drop.trackerIcon} ${drop.trackerTitle} drops to ${drop.weakestDayRatePercent}% on ${drop.weakestDayName}s (weekly avg ${drop.weeklyAverageRatePercent}%).",
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                color = secondaryTextColor
                            )
                            OutlinedButton(
                                onClick = { onAdjustReminder(drop.trackerId) },
                                border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("insights_adjust_reminder_button")
                            ) {
                                Text(
                                    text = "⏰ Adjust Reminder",
                                    fontFamily = appFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryAccent
                                )
                            }
                        }
                    }
                }

                if (insights.topPairings.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Cross-Habit Pairings",
                            fontFamily = appFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = secondaryTextColor
                        )
                        insights.topPairings.forEach { pairing ->
                            val liftPrefix = if (pairing.liftPercentPoints > 0) "+" else ""
                            val badgeColor = if (pairing.isPositive) positiveColor else dangerColor
                            LiquidGlassCard(
                                palette = palette,
                                tier = LiquidGlassTier.SUBTLE,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${pairing.sourceIcon} ${pairing.sourceTitle} → ${pairing.targetIcon} ${pairing.targetTitle}",
                                            fontFamily = appFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${pairing.withRatePercent}% on days completed vs ${pairing.withoutRatePercent}% otherwise",
                                            fontFamily = appFont,
                                            fontSize = 11.sp,
                                            color = secondaryTextColor
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(badgeColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${liftPrefix}${pairing.liftPercentPoints}%",
                                            fontFamily = appFont,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (insights.weekdayDropOff == null) {
                    Text(
                        text = "Consistent routine across all weekdays — no major drop-offs detected yet.",
                        fontFamily = appFont,
                        fontSize = 12.sp,
                        color = secondaryTextColor
                    )
                }
            }
        }
    }
}
