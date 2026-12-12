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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.recessedWell

data class HabitMilestone(
    val id: String,
    val icon: String,
    val title: String,
    val targetDays: Int,
    val description: String
)

@Composable
fun CompactStatsCard(
    appFont: FontFamily,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    cardBgColor: Color = Color(0xFF161616),
    borderColor: Color = Color(0xFF262626),
    borderStroke: BorderStroke = BorderStroke(0.5.dp, borderColor),
    textColor: Color = Color.White,
    secondaryTextColor: Color = Color.Gray
) {
    val palette = LocalEtchaPalette.current
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontFamily = appFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = secondaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = value,
                fontFamily = appFont,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = subtitle,
                fontFamily = appFont,
                color = secondaryTextColor,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FilterSelector(
    selected: String,
    onSelect: (String) -> Unit,
    appFont: FontFamily,
    primaryColor: Color,
    secondaryTextColor: Color,
    borderColor: Color,
    isLight: Boolean = false,
    accentTextColor: Color = ThemeStyles.accentOnSurface(
        primaryColor,
        if (isLight) Color(0xFFF5F3EC) else Color(0xFF16181F),
        fallbackInk = if (isLight) Color(0xFF141414) else Color.White
    )
) {
    val palette = LocalEtchaPalette.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .recessedWell(RoundedCornerShape(11.dp), isLight = isLight)
            .clip(RoundedCornerShape(11.dp))
            .background(palette.subtleGlassSurface)
            .border(0.6.dp, borderColor, RoundedCornerShape(11.dp))
            .padding(3.dp)
    ) {
        listOf("all" to "All time", "year" to "This year").forEach { (id, label) ->
            val isSelected = selected == id
            Box(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) primaryColor else Color.Transparent)
                    .clickable { onSelect(id) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontFamily = appFont,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) palette.onPrimary else secondaryTextColor
                )
            }
        }
    }
}
