/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * ProfileCard.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_profile.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sandip.presly.domain.model.rpc.RpcConfig
import com.sandip.presly.domain.model.user.User
import com.sandip.presly.resources.R
import com.sandip.presly.ui.components.DiscordGreen
import com.sandip.presly.ui.theme.DISCORD_LIGHT_DARK
import com.sandip.presly.ui.theme.DiscordBlurple
import kotlinx.coroutines.delay

const val NITRO_ICON = "https://cdn.discordapp.com/badge-icons/2ba85e8026a8614b640c2837bcdfe21b.png"
const val USER_BANNER = "https://discord.com/assets/97ac61a0b98fd6f01b4de370c9ccdb56.png"

@Composable
fun ProfileCard(
    user: User?,
    borderColors: List<Color> = listOf(DiscordBlurple, Color(0xFF3C45A5)),
    backgroundColors: List<Color> = listOf(Color(0xFF2B2D31), Color(0xFF232428)),
    padding: Dp = 20.dp,
    type: String = stringResource(id = R.string.user_profile_rpc_name),
    rpcConfig: RpcConfig? = null,
    showTs: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    var elapsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(elapsed) {
        if (elapsed == 90) elapsed = 0
        else {
            delay(1000)
            elapsed++
        }
    }

    Card(
        modifier = Modifier
            .padding(padding)
            .fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, cs.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainer)
    ) {
        if (user != null) {
            Box {
                AsyncImage(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(Brush.horizontalGradient(borderColors)),
                    model = user.getBannerImage() ?: USER_BANNER,
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.broken_image),
                    contentDescription = "User Banner"
                )

                Box(
                    modifier = Modifier
                        .padding(start = 16.dp, top = 68.dp, bottom = 6.dp)
                        .size(92.dp)
                ) {
                    AsyncImage(
                        model = user.getAvatarImage(),
                        placeholder = painterResource(id = R.drawable.error_avatar),
                        error = painterResource(id = R.drawable.error_avatar),
                        contentDescription = user.username,
                        modifier = Modifier
                            .size(92.dp)
                            .border(6.dp, cs.surfaceContainer, CircleShape)
                            .clip(CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                            .background(cs.surfaceContainer, CircleShape)
                            .padding(4.dp)
                            .background(DiscordGreen, CircleShape)
                    )
                }

                if (user.nitro == true || !user.badges.isNullOrEmpty()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cs.surfaceContainerLowest)
                            .border(1.dp, cs.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (user.nitro == true) {
                            AsyncImage(
                                model = NITRO_ICON,
                                placeholder = painterResource(R.drawable.broken_image),
                                modifier = Modifier.size(32.dp).padding(4.dp),
                                contentDescription = "Nitro Icon"
                            )
                        }
                        user.badges?.forEach { badge ->
                            AsyncImage(
                                model = badge.icon,
                                placeholder = painterResource(R.drawable.broken_image),
                                modifier = Modifier.size(32.dp).padding(4.dp),
                                contentDescription = badge.name
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(cs.surfaceContainerLowest)
                    .padding(vertical = 12.dp)
            ) {
                ProfileText(
                    text = user.globalName ?: user.username,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
                ProfileText(
                    text = (user.username ?: "") + if (!user.discriminator.isNullOrEmpty() && user.discriminator != "0") "#${user.discriminator}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    bold = false,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    color = cs.outlineVariant.copy(alpha = 0.6f)
                )
                if (!user.bio.isNullOrEmpty()) {
                    ProfileText(
                        text = stringResource(id = R.string.user_profile_bio).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                    ProfileText(
                        text = user.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        bold = false,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                    )
                }
                ProfileText(
                    text = type.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
                ActivityRow(
                    rpcConfig = rpcConfig,
                    showTs = showTs,
                    special = user.special
                )
            }
        }
    }
}

@Composable
fun ProfileText(
    text: String?,
    style: TextStyle,
    bold: Boolean = true,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
) {
    if (!text.isNullOrEmpty()) {
        Text(
            text = text,
            style = if (!bold) style else style.copy(fontWeight = FontWeight.Bold),
            modifier = modifier,
            color = color
        )
    }
}

@Composable
fun ProfileButton(label: String?, link: String?) {
    val uriHandler = LocalUriHandler.current
    val cs = MaterialTheme.colorScheme
    if (!label.isNullOrEmpty()) {
        ElevatedButton(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            onClick = { if (!link.isNullOrEmpty()) uriHandler.openUri(link) },
            colors = ButtonDefaults.elevatedButtonColors(
                containerColor = cs.surfaceContainerHigh,
                contentColor = cs.onSurface
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Preview
@Composable
fun PreviewProfileCard() {
    val user = User(
        accentColor = null,
        avatar = null,
        avatarDecoration = null,
        badges = null,
        banner = null,
        bannerColor = null,
        discriminator = null,
        id = null,
        publicFlags = null,
        username = "yizzK",
        special = null,
        verified = false
    )
    ProfileCard(user = user)
}
