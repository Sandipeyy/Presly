/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * LoginUiState.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_profile.ui.login

sealed interface LoginUiState {
    object InitialState: LoginUiState
    object OnLoginClicked: LoginUiState
    object OnLoginCompleted: LoginUiState
}