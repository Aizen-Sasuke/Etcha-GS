package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.toColorInt
import com.example.ui.ResolvedThemePalette
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.recessedWell
import java.util.Locale

@Composable
fun GlobalReminderTimeDialog(
    initialTime: String,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var hourIn by remember(initialTime) { mutableIntStateOf(initialTime.substringBefore(":").toIntOrNull() ?: 20) }
    var minIn by remember(initialTime) { mutableIntStateOf(initialTime.substringAfter(":").toIntOrNull() ?: 0) }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            palette = palette,
            tier = LiquidGlassTier.MODAL,
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Set Reminder Time",
                    fontFamily = appFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "Hour (0-23)", fontSize = 10.sp, color = palette.textSecondary, fontFamily = appFont)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { hourIn = (hourIn - 1 + 24) % 24 }) {
                                Icon(Icons.Default.KeyboardArrowDown, "Dec Hour", tint = palette.textSecondary)
                            }
                            Text(
                                text = String.format(Locale.US, "%02d", hourIn),
                                fontSize = 28.sp,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontFamily = appFont
                            )
                            IconButton(onClick = { hourIn = (hourIn + 1) % 24 }) {
                                Icon(Icons.Default.KeyboardArrowUp, "Inc Hour", tint = palette.textSecondary)
                            }
                        }
                    }

                    Text(
                        text = ":",
                        color = palette.textPrimary,
                        fontFamily = appFont,
                        fontSize = 28.sp,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "Minute (0-59)", fontSize = 10.sp, color = palette.textSecondary, fontFamily = appFont)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { minIn = (minIn - 5 + 60) % 60 }) {
                                Icon(Icons.Default.KeyboardArrowDown, "Dec Min", tint = palette.textSecondary)
                            }
                            Text(
                                text = String.format(Locale.US, "%02d", minIn),
                                fontSize = 28.sp,
                                color = palette.textPrimary,
                                fontFamily = appFont,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { minIn = (minIn + 5) % 60 }) {
                                Icon(Icons.Default.KeyboardArrowUp, "Inc Min", tint = palette.textSecondary)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                    ) {
                        Text(text = "Cancel", color = palette.textSecondary, fontFamily = appFont, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            val formatted = String.format(Locale.US, "%02d:%02d", hourIn, minIn)
                            onSave(formatted)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                    ) {
                        Text(text = "Save", fontWeight = FontWeight.Bold, fontFamily = appFont, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomColorPicker(
    appFont: FontFamily,
    initialHex: String?,
    textColor: Color = Color.White,
    secondaryTextColor: Color = Color.Gray,
    borderColor: Color = Color.DarkGray,
    isLightSurface: Boolean = !ThemeStyles.isLightColor(textColor),
    onColorChanged: (String) -> Unit
) {
    var hue by remember { mutableFloatStateOf(260f) }
    var value by remember { mutableFloatStateOf(1f) }
    var hexInput by remember { mutableStateOf(initialHex ?: "#A855F7") }

    LaunchedEffect(initialHex) {
        if (!initialHex.isNullOrBlank()) {
            try {
                val color = initialHex.toColorInt()
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(color, hsv)
                hue = hsv[0]
                value = hsv[2]
                hexInput = initialHex
            } catch (_: Exception) {
            }
        }
    }

    val currentColor = Color.hsv(hue, 1f, value)

    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        var canvasWidth by remember { mutableFloatStateOf(1f) }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .recessedWell(RoundedCornerShape(8.dp), isLight = isLightSurface)
                .clip(RoundedCornerShape(8.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val x = offset.x.coerceIn(0f, canvasWidth)
                        hue = (x / canvasWidth) * 360f
                        val hex = String.format(Locale.US, "#%06X", (0xFFFFFF and Color.hsv(hue, 1f, value).toArgb()))
                        hexInput = hex
                        onColorChanged(hex)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        val x = change.position.x.coerceIn(0f, canvasWidth)
                        hue = (x / canvasWidth) * 360f
                        val hex = String.format(Locale.US, "#%06X", (0xFFFFFF and Color.hsv(hue, 1f, value).toArgb()))
                        hexInput = hex
                        onColorChanged(hex)
                    }
                }
        ) {
            canvasWidth = size.width
            val step = size.width / 360f
            for (i in 0..360) {
                drawRect(
                    color = Color.hsv(i.toFloat(), 1f, 1f),
                    topLeft = Offset(i * step, 0f),
                    size = Size(step * 2, size.height)
                )
            }
            val selectorX = (hue / 360f) * size.width
            drawLine(
                color = if (ThemeStyles.isLightColor(Color.hsv(hue, 1f, 1f))) Color.Black else Color.White,
                start = Offset(selectorX, 0f),
                end = Offset(selectorX, size.height),
                strokeWidth = 6f
            )
        }

        Spacer(Modifier.height(14.dp))

        Text("Brightness", color = secondaryTextColor, fontSize = 12.sp, fontFamily = appFont)
        Slider(
            value = value,
            onValueChange = {
                value = it
                val hex = String.format(Locale.US, "#%06X", (0xFFFFFF and Color.hsv(hue, 1f, value).toArgb()))
                hexInput = hex
                onColorChanged(hex)
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = currentColor,
                activeTrackColor = currentColor,
                inactiveTrackColor = borderColor.copy(alpha = 0.4f)
            )
        )

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(currentColor)
                    .border(2.dp, borderColor, CircleShape)
            )
            OutlinedTextField(
                value = hexInput,
                onValueChange = {
                    hexInput = it
                    if (it.length == 7 && it.startsWith("#")) {
                        try {
                            val c = it.uppercase().toColorInt()
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(c, hsv)
                            hue = hsv[0]
                            value = hsv[2]
                            onColorChanged(it.uppercase())
                        } catch (_: Exception) {
                        }
                    }
                },
                label = { Text("Hex Color", fontFamily = appFont, fontSize = 11.sp, color = secondaryTextColor) },
                textStyle = TextStyle(color = textColor, fontFamily = appFont),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = currentColor,
                    unfocusedBorderColor = borderColor,
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor,
                    cursorColor = currentColor
                ),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
