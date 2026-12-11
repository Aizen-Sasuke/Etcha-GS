package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HabitEntry
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val TIMELINE_MOOD_CAPTURE_REGEX = Regex("\\[MOOD:([^\\]]+)\\]")
private val TIMELINE_MOOD_STRIP_REGEX = Regex("\\[MOOD:[^\\]]+\\]")

@Composable
fun EnhancedTimelineCard(
    appFont: FontFamily,
    entry: HabitEntry,
    habitTitle: String,
    habitIcon: String,
    primaryColor: Color,
    cardBgColor: Color,
    accentTextColor: Color = ThemeStyles.accentOnSurface(primaryColor, cardBgColor),
    borderColor: Color,
    borderStroke: BorderStroke = BorderStroke(0.5.dp, borderColor),
    textColor: Color,
    secondaryTextColor: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenJournal: () -> Unit
) {
    val palette = LocalEtchaPalette.current
    val formattedDate = remember(entry.dateString) {
        try {
            val date = LocalDate.parse(entry.dateString)
            val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US)
            val month = date.month.getDisplayName(TextStyle.SHORT, Locale.US)
            "$dayOfWeek, $month ${date.dayOfMonth}, ${date.year}"
        } catch (_: Exception) {
            entry.dateString
        }
    }

    val moodTag = remember(entry.notes) {
        val notes = entry.notes ?: ""
        TIMELINE_MOOD_CAPTURE_REGEX.find(notes)?.groupValues?.get(1)
    }

    val cleanNotes = remember(entry.notes) {
        val notes = entry.notes ?: ""
        notes.replace(TIMELINE_MOOD_STRIP_REGEX, "").trim()
    }

    val safeAccentText = remember(primaryColor, cardBgColor, textColor, accentTextColor) {
        ThemeStyles.accentOnSurface(primaryColor, cardBgColor.copy(alpha = 1f), fallbackInk = textColor)
    }

    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = DesignTokens.CardShape,
        contentPadding = PaddingValues(DesignTokens.CardPadding),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = 0.16f))
                            .border(0.6.dp, primaryColor.copy(alpha = 0.42f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = habitIcon, fontSize = 14.sp)
                    }
                    Column {
                        Text(
                            text = formattedDate,
                            fontFamily = appFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (habitTitle.isNotBlank()) {
                            Text(
                                text = habitTitle,
                                fontFamily = appFont,
                                fontSize = 11.sp,
                                color = secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (moodTag != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(primaryColor.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(text = moodTag, fontSize = 11.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(primaryColor.copy(alpha = 0.18f))
                            .border(0.6.dp, primaryColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "+${entry.count}",
                            fontFamily = appFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = safeAccentText
                        )
                    }

                    IconButton(onClick = onEdit, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Log",
                            tint = secondaryTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Log",
                            tint = secondaryTextColor.copy(alpha = 0.78f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (cleanNotes.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(primaryColor.copy(alpha = 0.07f))
                        .border(0.6.dp, primaryColor.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                        .clickable { onOpenJournal() }
                        .padding(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(text = "“", fontSize = 14.sp, color = safeAccentText, fontWeight = FontWeight.Bold)
                        Text(
                            text = cleanNotes,
                            fontFamily = appFont,
                            fontSize = 12.sp,
                            color = textColor,
                            lineHeight = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
