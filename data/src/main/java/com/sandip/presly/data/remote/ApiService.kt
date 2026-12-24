/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * ApiService.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */
package com.sandip.presly.data.remote

import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import java.io.File
import javax.inject.Inject

class ApiService @Inject constructor(
    private val client: HttpClient,
    @Base private val baseUrl: String,
    @Games private val gamesBaseUrl: String,
    @Github private val githubBaseUrl: String,
) {
    suspend fun getImage(url: String) = requestResult {
        client.get {
            url("$baseUrl/image")
            parameter("url", url)
        }
    }

    suspend fun uploadImage(file: File) = requestResult {
        client.post {
            url("$baseUrl/upload")
            setBody(MultiPartFormDataContent(
                formData {
                    append("\"temp\"", file.readBytes(), Headers.build {
                        append(HttpHeaders.ContentType, "image/*")
                        append(HttpHeaders.ContentDisposition, "filename=\"${file.name}\"")
                    })
                }
            ))
        }
    }

    suspend fun getGames() = requestResult {
        client.get {
            url("$gamesBaseUrl/games")
        }
    }

    suspend fun getUser(userid: String) = requestResult {
        client.get {
            url("$baseUrl/user/$userid")
        }
    }

    /** Asks Discord itself who the signed-in account is. Used when the Kizzy profile service has no usable answer. */
    suspend fun getCurrentDiscordUser(token: String) = requestResult {
        client.get {
            url("${com.sandip.presly.data.BuildConfig.DISCORD_API_BASE_URL}/users/@me")
            header(HttpHeaders.Authorization, token)
        }
    }

    suspend fun getContributors() = requestResult {
        client.get {
            url("$baseUrl/contributors")
        }
    }

    suspend fun checkForUpdate() = requestResult {
        client.get {
            url("$githubBaseUrl/repos/Sandipeyy/presly/releases/latest")
        }
    }
}

private suspend inline fun <T> requestResult(crossinline request: suspend () -> T): Result<T> =
    try {
        Result.success(request())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        Result.failure(error)
    }
