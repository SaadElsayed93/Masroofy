package com.saad.masroofy.core.designsystem

import androidx.compose.ui.graphics.Color
import com.saad.masroofy.domain.model.ProviderType

object ProviderBranding {
    fun accentColor(providerName: String): Color {
        return when (runCatching { ProviderType.valueOf(providerName) }.getOrNull()) {
            ProviderType.VODAFONE -> Color(0xFFE60000)
            ProviderType.ETISALAT -> Color(0xFF65A30D)
            ProviderType.ORANGE -> Color(0xFFEA580C)
            ProviderType.WE_PAY -> Color(0xFF7C3AED)
            ProviderType.QNB -> Color(0xFF6B21A8)
            ProviderType.CIB -> Color(0xFF0369A1)
            ProviderType.NBE -> Color(0xFF047857)
            ProviderType.BANQUE_MISR -> Color(0xFF9F1239)
            ProviderType.ALEXBANK -> Color(0xFF0284C7)
            ProviderType.INSTAPAY -> Color(0xFF4F46E5)
            ProviderType.TELDA -> Color(0xFF0F172A)
            else -> Emerald600
        }
    }
}
