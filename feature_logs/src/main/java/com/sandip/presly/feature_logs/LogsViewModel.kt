/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * LogsViewModel.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_logs

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.sandip.presly.domain.model.logs.LogEvent
import com.sandip.presly.feature_logs.LoggerProvider.logger
import com.sandip.presly.preference.Prefs

@Stable
class LogsViewModel: ViewModel() {
    val filterStrings = mutableStateOf("")
    var logs = logger.getLogs()
    var showCompat = mutableStateOf(Prefs[Prefs.SHOW_LOGS_IN_COMPACT_MODE,false])
    var autoScroll = mutableStateOf(Prefs[Prefs.LOGS_AUTO_SCROLL,false])
    val isSearchBarVisible = mutableStateOf(false)
    val selectedLevel = mutableStateOf<com.sandip.presly.domain.model.logs.LogLevel?>(null)


    fun filter(): List<LogEvent> {
        return try {
            val currentLogsSnapshot = logs.toList()
            currentLogsSnapshot
                .filter { selectedLevel.value == null || it.level == selectedLevel.value }
                .matches(filterStrings.value)
        } catch (_: ConcurrentModificationException){
            logs.toList()
        }
    }

    private fun List<LogEvent>.matches(filter: String) = filter {
        it.matches(filter)
    }

    private fun LogEvent.matches(filter: String): Boolean {
        return this.text.contains(filter,ignoreCase = true) || this.tag.contains(filter,ignoreCase = true)
    }
    fun clearLogs() = logger.clear()
}