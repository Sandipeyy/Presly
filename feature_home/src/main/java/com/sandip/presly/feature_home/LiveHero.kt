package com.sandip.presly.feature_home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sandip.presly.domain.model.user.User
import com.sandip.presly.feature_home.feature.HomeFeature
import com.sandip.presly.resources.R
import com.sandip.presly.ui.components.DiscordGreen

/** Small uppercase group heading on Home, like "ACCOUNT SETTINGS" in Discord. */
@Composable
internal fun SectionLabel(text: String) {
    com.sandip.presly.ui.components.GroupLabel(text)
}

/**
 * A profile card in Discord's style: coloured banner, round avatar with an online dot, your name, and an activity box that
 * says what is being shown on your profile right now.
 */
@Composable
internal fun PresenceCard(user: User?, features: List<HomeFeature>) {
    val cs = MaterialTheme.colorScheme
    val active = features.filter { it.isChecked && it.showSwitch }
    val live = active.isNotEmpty()
    val dot by animateColorAsState(if (live) DiscordGreen else cs.outline, label = "statusDot")
    val name = user?.globalName ?: user?.username ?: ""

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(cs.surfaceContainer)
            .animateContentSize()
    ) {
        Box(Modifier.fillMaxWidth().height(108.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Brush.horizontalGradient(listOf(cs.primary, cs.primaryContainer)))
            )
            Box(Modifier.padding(start = 16.dp, top = 28.dp).size(80.dp)) {
                if (user != null) {
                    AsyncImage(
                        model = user.getAvatarImage(),
                        placeholder = painterResource(R.drawable.error_avatar),
                        error = painterResource(R.drawable.error_avatar),
                        contentDescription = user.username,
                        modifier = Modifier
                            .size(80.dp)
                            .border(6.dp, cs.surfaceContainer, CircleShape)
                            .clip(CircleShape)
                    )
                } else {
                    androidx.compose.foundation.Image(
                        painter = painterResource(R.drawable.error_avatar),
                        contentDescription = null,
                        modifier = Modifier
                            .size(80.dp)
                            .border(6.dp, cs.surfaceContainer, CircleShape)
                            .clip(CircleShape)
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(26.dp)
                        .background(cs.surfaceContainer, CircleShape)
                        .padding(4.dp)
                        .background(dot, CircleShape)
                )
            }
        }
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(
                    text = name.ifBlank { stringResource(R.string.welcome) },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                )
                if (user != null) {
                    Text(
                        text = user.username ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(cs.surfaceContainerHigh)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_activity),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant,
                )
                AnimatedContent(
                    targetState = if (live) active.joinToString(", ") { it.title } else "",
                    label = "activity",
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                ) { current ->
                    Text(
                        text = if (current.isNotEmpty()) stringResource(R.string.home_activity_live, current)
                        else stringResource(R.string.home_activity_idle),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (current.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (current.isNotEmpty()) cs.onSurface else cs.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
