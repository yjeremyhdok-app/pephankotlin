package com.yjorimhdok.pephan.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yjorimhdok.pephan.components.icons.IcoCaPheLogo
import com.yjorimhdok.pephan.components.icons.IcoTieuLogo
import com.yjorimhdok.pephan.hooks.useT
import com.yjorimhdok.pephan.theme.CN

/**
 * Port 1:1 từ: artifacts/pephan/src/components/JobTypeBadge.tsx
 */
@Composable
fun JobTypeBadge(
    jobType: String?,
    modifier: Modifier = Modifier,
) {
    val t = useT()

    if (jobType == "hai_ca_phe") {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(999.dp))
                .background(CN.well)
                .padding(horizontal = 10.dp, vertical = 4.dp), // px-2.5 py-1
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp), // gap-1.5
        ) {
            IcoCaPheLogo(size = 14.dp, tint = CN.ink) // w-3.5 h-3.5 shrink-0
            Text(
                text = t("job_hai_ca_phe"),
                color = CN.ink,
                fontSize = 11.5.sp,
                lineHeight = 11.5.sp, // leading-none
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
            )
        }
        return
    }

    if (jobType == "hai_tieu") {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(999.dp))
                .background(CN.ink)
                .padding(horizontal = 10.dp, vertical = 4.dp), // px-2.5 py-1
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp), // gap-1.5
        ) {
            IcoTieuLogo(size = 14.dp, tint = CN.inkInverse) // w-3.5 h-3.5 shrink-0
            Text(
                text = t("job_hai_tieu"),
                color = CN.inkInverse,
                fontSize = 11.5.sp,
                lineHeight = 11.5.sp, // leading-none
                fontWeight = FontWeight.Bold,
                fontFamily = CN.fontRounded,
            )
        }
    }
}
