package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.liquidCardBlur
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.PlayfairFontFamily

@Composable
fun VaultLockScreen(
    errorMessage: String?,
    onSubmitPin: (String) -> Unit
) {
    val glass = LocalLiquidGlass.current
    var pinInput by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            elevated = true,
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .then(
                            if (glass.isDark) {
                                Modifier
                                    .clip(CircleShape)
                                    .background(glass.accentCyan.copy(alpha = 0.16f))
                                    .border(1.dp, glass.accentCyan.copy(alpha = 0.5f), CircleShape)
                            } else {
                                Modifier
                                    .liquidCardBlur(
                                        shape = CircleShape,
                                        tintColor = glass.accentCyan.copy(alpha = 0.14f)
                                    )
                                    .border(
                                        1.1.dp,
                                        Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.94f),
                                                glass.accentCyan.copy(alpha = 0.55f)
                                            )
                                        ),
                                        CircleShape
                                    )
                                    .drawBehind {
                                        drawLine(
                                            brush = Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.90f),
                                                    Color.Transparent
                                                )
                                            ),
                                            start = Offset(size.width * 0.22f, 2.dp.toPx()),
                                            end = Offset(size.width * 0.78f, 2.dp.toPx()),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Vault Locked",
                        tint = glass.accentCyan,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "EagleMira Noti-Vault",
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.textPrimary
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = glass.textSecondary
                                )
                            ) {
                                append("Powered by ")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = PlayfairFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (glass.isDark) glass.accentCyan else glass.textPrimary
                                )
                            ) {
                                append("Mi.Ra")
                            }
                        }
                    )
                    Text(
                        text = "Enter your 4–6 digit Vault PIN to unlock",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(6) { idx ->
                        val filled = idx < pinInput.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) glass.accentCyan else glass.innerSheen
                                )
                                .border(
                                    1.dp,
                                    if (filled) glass.accentCyan else glass.glassBorderHighlight,
                                    CircleShape
                                )
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.statusDanger
                    )
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "DEL")
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                LiquidGlassCard(
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    onClick = {
                                        when (key) {
                                            "CLR" -> pinInput = ""
                                            "DEL" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                            else -> if (pinInput.length < 6) {
                                                pinInput += key
                                                if (pinInput.length >= 4) {
                                                    // Allow 4-6 digits: user can tap Unlock or auto-check at 6
                                                    if (pinInput.length == 6) {
                                                        onSubmitPin(pinInput)
                                                        pinInput = ""
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(66.dp)
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (key) {
                                            "DEL" -> Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Backspace",
                                                tint = glass.textSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            "CLR" -> Text(
                                                text = "CLR",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = glass.textSecondary
                                            )
                                            else -> Text(
                                                text = key,
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = glass.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (pinInput.length >= 4) {
                    Spacer(modifier = Modifier.height(2.dp))
                    if (glass.isDark) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(glass.accentCyan)
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onSubmitPin(pinInput)
                                    pinInput = ""
                                }
                                .padding(horizontal = 28.dp, vertical = 12.dp)
                                .testTag("unlock_vault_button")
                        ) {
                            Text(
                                text = "Unlock Vault",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF040914)
                            )
                        }
                    } else {
                        LiquidGlassButton(
                            onClick = {
                                onSubmitPin(pinInput)
                                pinInput = ""
                            },
                            accentColor = glass.accentCyan,
                            modifier = Modifier.testTag("unlock_vault_button")
                        ) {
                            Text(
                                text = "Unlock Vault",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
