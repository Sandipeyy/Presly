/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * Features.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_home.feature

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sandip.presly.ui.components.DiscordSwitch
import com.sandip.presly.ui.components.DiscordGreen

/**
 * The list of modes on Home, laid out like a Discord settings group: one rounded card, rows split by thin dividers.
 * Tapping a row opens that mode's screen; the switch starts or stops it. A row that is on gets a green icon.
 */
@Composable
fun Features(
    homeItems: List<HomeFeature> = emptyList(), onValueUpdate: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(cs.surfaceContainer)
    ) {
        homeItems.forEachIndexed { index, item ->
            FeatureRow(item) {
                item.onCheckedChange(!item.isChecked)
                onValueUpdate(index)
            }
            if (index != homeItems.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 72.dp),
                    color = cs.outlineVariant.copy(alpha = 0.6f),
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(item: HomeFeature, onToggle: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val on = item.isChecked
    val badge by animateColorAsState(if (on) cs.secondaryContainer else cs.surfaceContainerHigh, label = "badge")
    val badgeIcon by animateColorAsState(if (on) DiscordGreen else cs.onSurfaceVariant, label = "badgeIcon")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { item.route?.let { item.onClick(it) } }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badge),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = item.icon),
                contentDescription = null,
                tint = badgeIcon,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
            )
            if (item.tooltipText.isNotBlank()) {
                Text(
                    text = item.tooltipText,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (item.showSwitch) {
            Spacer(Modifier.width(12.dp))
            DiscordSwitch(checked = on, onCheckedChange = { onToggle() })
        }
    }
}
