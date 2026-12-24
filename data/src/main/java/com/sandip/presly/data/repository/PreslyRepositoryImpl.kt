/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * KizzyRepositoryImpl.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.data.repository

import com.sandip.presly.data.remote.ApiService
import com.sandip.presly.data.remote.DiscordMe
import com.sandip.presly.data.remote.GamesResponse
import com.sandip.presly.data.remote.ImgurApiService
import com.sandip.presly.data.remote.toGame
import com.sandip.presly.data.rpc.Constants
import com.sandip.presly.data.utils.toAttachmentAsset
import com.sandip.presly.data.utils.toExternalAsset
import com.sandip.presly.data.utils.toImageURL
import com.sandip.presly.domain.model.Contributor
import com.sandip.presly.domain.model.Game
import com.sandip.presly.domain.model.release.Release
import com.sandip.presly.domain.model.user.User
import com.sandip.presly.domain.repository.PreslyRepository
import com.sandip.presly.preference.Prefs
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import java.io.File
import javax.inject.Inject

class PreslyRepositoryImpl @Inject constructor(
    private val api: ApiService,
    private val imgurApi: ImgurApiService,
) : PreslyRepository {

    override suspend fun getImage(url: String): String? {
        return if (Prefs[Prefs.USE_IMGUR, false]) {
            imgurApi.getImage(url, Prefs[Prefs.TOKEN]).getOrNull()?.toExternalAsset()
        } else {
            api.getImage(url).getOrNull()?.toAttachmentAsset()
        }
    }

    override suspend fun uploadImage(file: File): String? {
        return if (Prefs[Prefs.USE_IMGUR, false]) {
            imgurApi.uploadImage(file, Prefs[Prefs.IMGUR_CLIENT_ID, Constants.IMGUR_CLIENT_ID])
                .getOrNull()?.toImageURL()?.let { this.getImage(it) }
        } else {
            api.uploadImage(file).getOrNull()?.toAttachmentAsset()
        }
    }

    override suspend fun getGames(): List<Game> {
        val response = api.getGames().getOrThrow()
        if (!response.status.isSuccess()) {
            throw IllegalStateException(
                "Game catalogue request failed (HTTP ${response.status.value})."
            )
        }
        return response.body<List<GamesResponse>>().map { it.toGame() }
    }

    override suspend fun getUser(userid: String): User {
        val response = api.getUser(userid).getOrNull()
        if (response != null && response.status.isSuccess()) {
            runCatching { return response.body<User>() }
        }
        // The Kizzy profile service gave no usable answer (down, or an unknown user): ask Discord directly with this account's token.
        val token = Prefs[Prefs.TOKEN, ""]
        if (token.isNotBlank()) {
            val me = api.getCurrentDiscordUser(token).getOrNull()
            if (me != null && me.status.isSuccess()) {
                runCatching { return me.body<DiscordMe>().toUser() }
            }
        }
        throw IllegalStateException(
            "Could not load your profile (the profile service answered ${response?.status?.value ?: "nothing"}). Showing what was saved."
        )
    }

    override suspend fun getContributors(): List<Contributor> {
        return api.getContributors().getOrNull()?.body() ?: emptyList()
    }

    override suspend fun checkForUpdate(): Release {
        return api.checkForUpdate().getOrNull()?.releaseBody()
            ?: Prefs.getSavedLatestRelease()
            ?: Release()
    }
}

suspend fun HttpResponse.releaseBody(): Release {
    return if (status.isSuccess()) {
        body<Release>().also(Prefs::saveLatestRelease)
    } else {
        Prefs.getSavedLatestRelease() ?: Release()
    }
}