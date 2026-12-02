package com.sandip.presly.feature_apps_rpc

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sandip.presly.domain.status.GatewayState
import com.sandip.presly.domain.status.RpcStatus

private val Ok = Color(0xFF23A559)
private val Bad = Color(0xFFF23F42)

/** Shows each link of the chain live, so a presence that does not appear can be traced to the step that is not working. */
@Composable
internal fun DetectionStatusCard(hasUsageAccess: Boolean, serviceEnabled: Boolean) {
    val cs = MaterialTheme.colorScheme
    val gateway by RpcStatus.gateway.collectAsState()
    val note by RpcStatus.gatewayNote.collectAsState()
    val foreground by RpcStatus.foreground.collectAsState()
    val running by RpcStatus.detectionRunning.collectAsState()

    val discordText = when (gateway) {
        GatewayState.IDLE -> "Waiting for an enabled app to open"
        GatewayState.CONNECTING -> "Connecting..."
        GatewayState.CONNECTED -> "Connected"
        GatewayState.RECONNECTING -> "Reconnecting"
        GatewayState.REJECTED -> "Rejected"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(MaterialTheme.shapes.large)
            .background(cs.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "STATUS",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = cs.onSurfaceVariant,
        )
        StatusLine(
            label = "Usage access",
            value = if (hasUsageAccess) "Granted" else "Not granted. Tap the card above.",
            color = if (hasUsageAccess) Ok else Bad,
        )
        StatusLine(
            label = "Detection",
            value = when {
                running -> "Running"
                serviceEnabled -> "Starting..."
                else -> "Off. Switch it on below."
            },
            color = if (running) Ok else cs.outline,
        )
        StatusLine(
            label = "App in front",
            value = foreground ?: "None seen yet",
            color = if (foreground != null) Ok else cs.outline,
        )
        StatusLine(
            label = "Discord",
            value = discordText,
            note = note,
            color = when (gateway) {
                GatewayState.CONNECTED -> Ok
                GatewayState.REJECTED -> Bad
                else -> cs.outline
            },
        )
    }
}

@Composable
private fun StatusLine(label: String, value: String, color: Color, note: String = "") {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            if (note.isNotBlank()) {
                Text(text = note, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}
