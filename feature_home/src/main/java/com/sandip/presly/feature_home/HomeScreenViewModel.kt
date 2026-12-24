/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * AboutScreenViewModel.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_home

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandip.presly.domain.model.Resource
import com.sandip.presly.domain.model.release.Release
import com.sandip.presly.domain.use_case.check_for_update.CheckForUpdateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

@HiltViewModel
class HomeScreenViewModel @Inject constructor(
    private val checkForUpdateUseCase: CheckForUpdateUseCase
): ViewModel() {
    private val _aboutScreenState: MutableStateFlow<HomeScreenState> = MutableStateFlow(
        HomeScreenState.Loading
    )
    val aboutScreenState: StateFlow<HomeScreenState> = _aboutScreenState
    private var updateCheckJob: Job? = null

    fun getLatestUpdate() {
        updateCheckJob?.cancel()
        updateCheckJob = checkForUpdateUseCase().onEach { result ->
            when(result){
                is Resource.Success -> {
                    _aboutScreenState.value =
                        HomeScreenState.LoadingCompleted(result.data ?: Release())
                }
                is Resource.Error -> {
                    _aboutScreenState.value =
                        HomeScreenState.Error(result.message ?: "An unexpected error occurred")
                }
                is Resource.Loading -> {
                    _aboutScreenState.value = HomeScreenState.Loading
                }
            }
        }.launchIn(viewModelScope)
    }
    fun setReleaseFromPrefs(release: Release){
        _aboutScreenState.value = HomeScreenState.LoadingCompleted(release)
    }
}

@Stable
sealed interface HomeScreenState {
    @Stable
    object Loading: HomeScreenState
    @Stable
    class Error(val error: String?): HomeScreenState
    @Stable
    class LoadingCompleted(val release: Release): HomeScreenState
}