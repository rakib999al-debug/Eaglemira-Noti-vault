package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.EagleArtworkStyle
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.PlayfairFontFamily

@Composable
fun BrandHeader(
    modifier: Modifier = Modifier,
    subtitleTag: String? = null,
    emblemSize: Dp = 44.dp,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val glass = LocalLiquidGlass.current
    val emblemShape = remember { RoundedCornerShape(14.dp) }
    val emblemBorderBrush = remember(glass.glassBorderHighlight, glass.accentGold, glass.accentCyan) {
        Brush.linearGradient(
            listOf(
                glass.glassBorderHighlight,
                glass.accentCyan.copy(alpha = 0.65f),
                glass.accentGold.copy(alpha = 0.65f)
            )
        )
    }

    val poweredByAnnotated = remember(glass.textSecondary, glass.accentCyan, glass.accentGold, glass.textPrimary) {
        buildAnnotatedString {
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
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = if (glass.isDark) glass.accentCyan else glass.textPrimary
                )
            ) {
                append("Mi.Ra")
            }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(emblemSize)
                    .clip(emblemShape)
                    .border(1.1.dp, emblemBorderBrush, emblemShape),
                contentAlignment = Alignment.Center
            ) {
                val resId = if (glass.eagleArtworkStyle == EagleArtworkStyle.CREST_MINIMAL) {
                    R.drawable.ic_eagle_crest_vector
                } else {
                    R.drawable.ic_launcher_art
                }
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = poweredByAnnotated,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitleTag.isNullOrBlank()) {
                    Text(
                        text = subtitleTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (trailingContent != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailingContent
            )
        }
    }
}
