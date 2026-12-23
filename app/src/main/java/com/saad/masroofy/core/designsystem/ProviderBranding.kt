package com.saad.masroofy.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saad.masroofy.domain.model.ProviderType

object ProviderBranding {
    fun accentColor(providerName: String?): Color {
        return when (runCatching { ProviderType.valueOf(providerName.orEmpty()) }.getOrNull()) {
            ProviderType.VODAFONE -> Color(0xFFE60000)
            ProviderType.ETISALAT -> Color(0xFF65A30D)
            ProviderType.ORANGE -> Color(0xFFEA580C)
            ProviderType.WE_PAY -> Color(0xFF7C3AED)
            ProviderType.QNB -> Color(0xFF6B21A8)
            ProviderType.CIB -> Color(0xFF0369A1)
            ProviderType.NBE -> Color(0xFF047857)
            ProviderType.BANQUE_MISR -> Color(0xFF9F1239)
            ProviderType.ALEXBANK -> Color(0xFF0284C7)
            ProviderType.AAIB -> Color(0xFF1D4ED8)
            ProviderType.HSBC -> Color(0xFFDC2626)
            ProviderType.FABMISR -> Color(0xFF1E3A8A)
            ProviderType.ADIB -> Color(0xFF0F766E)
            ProviderType.INSTAPAY -> Color(0xFF4F46E5)
            ProviderType.TELDA -> Color(0xFF0F172A)
            else -> Emerald600
        }
    }

    fun shortLogoText(providerName: String?): String {
        return when (runCatching { ProviderType.valueOf(providerName.orEmpty()) }.getOrNull()) {
            ProviderType.VODAFONE -> "VF"
            ProviderType.ETISALAT -> "e&"
            ProviderType.ORANGE -> "O"
            ProviderType.WE_PAY -> "WE"
            ProviderType.QNB -> "QNB"
            ProviderType.CIB -> "CIB"
            ProviderType.NBE -> "NBE"
            ProviderType.BANQUE_MISR -> "BM"
            ProviderType.ALEXBANK -> "ALX"
            ProviderType.AAIB -> "AAIB"
            ProviderType.HSBC -> "HSBC"
            ProviderType.FABMISR -> "FAB"
            ProviderType.ADIB -> "ADIB"
            ProviderType.INSTAPAY -> "IPN"
            ProviderType.TELDA -> "T"
            else -> "م"
        }
    }
}

/**
 * Compact, crisp, zero-bloat brand logo badge for Egyptian banks & mobile wallets.
 */
@Composable
fun ProviderLogoBadge(
    providerName: String?,
    size: Dp = 36.dp
) {
    val bg = ProviderBranding.accentColor(providerName)
    val label = ProviderBranding.shortLogoText(providerName)
    val fontSize = when {
        label.length >= 4 -> 9.sp
        label.length == 3 -> 10.sp
        else -> 13.sp
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}
