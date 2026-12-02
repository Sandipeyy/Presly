/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * MediaAppsState.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_media_rpc

import androidx.compose.runtime.Immutable
import com.sandip.presly.data.utils.AppsInfo

@Immutable
data class MediaAppsState(
    val apps: List<AppsInfo> = emptyList(),
    val enabledApps: Map<String, Boolean> = emptyMap(),
    val isLoading: Boolean = true,
)