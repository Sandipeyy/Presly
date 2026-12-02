package com.sandip.presly.data.remote

import com.sandip.presly.domain.model.user.User
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The part of Discord's `GET /users/@me` answer that Presly shows on the profile screen. */
@Serializable
data class DiscordMe(
    @SerialName("id") val id: String? = null,
    @SerialName("username") val username: String? = null,
    @SerialName("global_name") val globalName: String? = null,
    @SerialName("discriminator") val discriminator: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("banner") val banner: String? = null,
    @SerialName("accent_color") val accentColor: Int? = null,
    @SerialName("public_flags") val publicFlags: Int? = null,
    @SerialName("premium_type") val premiumType: Int? = null,
    @SerialName("bio") val bio: String? = null,
    @SerialName("verified") val verified: Boolean? = null,
) {
    fun toUser() = User(
        bio = bio ?: "",
        nitro = (premiumType ?: 0) in 1..3,
        accentColor = accentColor,
        avatar = avatar,
        banner = banner,
        discriminator = discriminator,
        id = id,
        publicFlags = publicFlags,
        username = username,
        verified = verified ?: false,
        globalName = globalName,
    )
}
