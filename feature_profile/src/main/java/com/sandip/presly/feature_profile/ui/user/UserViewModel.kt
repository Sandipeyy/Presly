/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * UserViewModel.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_profile.ui.user

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandip.presly.domain.model.Resource
import com.sandip.presly.domain.model.user.User
import com.sandip.presly.domain.use_case.get_user.GetUserUseCase
import com.sandip.presly.preference.Prefs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

@HiltViewModel
class UserViewModel @Inject constructor(
    private val getUserUseCase: GetUserUseCase
): ViewModel() {

    private val _state: MutableState<UserState> = mutableStateOf(UserState.Loading)
    val state: State<UserState> = _state

    init {
        getUser()
    }
    /** What was saved the last time the profile loaded, or an empty user. */
    private fun savedUser(): User =
        runCatching { Json.decodeFromString<User>(Prefs[Prefs.USER_DATA, "{}"]) }.getOrDefault(User())

    /**
     * A Discord token starts with the account's user ID, base64 encoded. If the ID was never saved (for example sign-in was cut
     * short) it can be recovered from the token without asking any server.
     */
    private fun userIdFromToken(token: String): String = runCatching {
        val flags = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        String(Base64.decode(token.substringBefore('.'), flags)).trim()
    }.getOrDefault("").takeIf { id -> id.isNotEmpty() && id.all { it.isDigit() } } ?: ""

    private fun getUser() {
        var userId = Prefs[Prefs.USER_ID, ""]
        if (userId.isBlank()) {
            userId = userIdFromToken(Prefs[Prefs.TOKEN, ""])
            if (userId.isNotBlank()) Prefs[Prefs.USER_ID] = userId
        }
        if (userId.isBlank()) {
            // Not signed in yet: there is nothing to look up, so do not call the server with an empty ID.
            _state.value = UserState.Error(
                error = "You are not signed in yet. Sign in with Discord to see your profile.",
                user = savedUser()
            )
            return
        }
        getUserUseCase(userId).onEach { result ->
            when(result){
                is Resource.Success -> {
                    _state.value = UserState.LoadingCompleted(
                        user = result.data?.copy(
                            bio = Prefs[Prefs.USER_BIO],
                            nitro = Prefs[Prefs.USER_NITRO]
                        )
                    )
                    Prefs[Prefs.USER_DATA] = Json.encodeToString(result.data)
                }
                is Resource.Error -> {
                    _state.value = UserState.Error(
                        error = result.message ?: "An unexpected error occurred",
                        user = savedUser()
                    )
                }
                is Resource.Loading -> {
                    _state.value = UserState.Loading
                }
            }
        }.launchIn(viewModelScope)
    }
}