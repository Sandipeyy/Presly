/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * CustomRpc.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_custom_rpc

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sandip.presly.feature_profile.ui.component.ProfileCard
import com.sandip.presly.data.rpc.Constants
import com.sandip.presly.data.rpc.Constants.MAX_ALLOWED_CHARACTER_LENGTH
import com.sandip.presly.data.utils.uriToFile
import com.sandip.presly.domain.model.user.User
import com.sandip.presly.feature_custom_rpc.components.BottomSheet
import com.sandip.presly.feature_custom_rpc.components.DateTimePickerDialog
import com.sandip.presly.feature_custom_rpc.components.ImagePicker
import com.sandip.presly.feature_custom_rpc.components.sheet.DeleteConfigDialog
import com.sandip.presly.feature_custom_rpc.components.sheet.LoadConfig
import com.sandip.presly.feature_custom_rpc.components.sheet.PreviewDialog
import com.sandip.presly.feature_custom_rpc.components.sheet.RequestStoragePermissionDialog
import com.sandip.presly.feature_custom_rpc.components.sheet.SaveConfigDialog
import com.sandip.presly.feature_custom_rpc.components.sheet.ShareConfig
import com.sandip.presly.feature_custom_rpc.components.sheet.dataToString
import com.sandip.presly.feature_rpc_base.AppUtils
import com.sandip.presly.feature_rpc_base.services.AppDetectionService
import com.sandip.presly.feature_rpc_base.services.CustomRpcService
import com.sandip.presly.feature_rpc_base.services.ExperimentalRpc
import com.sandip.presly.feature_rpc_base.services.MediaRpcService
import com.sandip.presly.preference.Prefs
import com.sandip.presly.resources.R
import com.sandip.presly.ui.components.BackButton
import com.sandip.presly.ui.components.RpcField
import com.sandip.presly.ui.components.SwitchBar
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import coil.compose.AsyncImage
import java.net.URI

@Composable
fun CustomRPC(
    state: UiState = UiState(),
    onBackPressed: () -> Unit,
    onEvent: (UiEvent) -> Unit = {},
) {
    val snackBarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    CustomRpcScreen(
        onBackPressed = onBackPressed,
        onEvent = onEvent,
        snackBarHostState = snackBarHostState,
        state = state
    )
    if (state.showBottomSheet) {
        BottomSheet(onEvent = onEvent, onDismiss = {
            onEvent(UiEvent.TriggerBottomSheet)
        })
    }
    if (state.showLoadDialog) {
        LoadConfig(
            onDismiss = {
                onEvent(UiEvent.SheetEvent.TriggerLoadDialog)
            },
            onConfigSelected = {
                onEvent(UiEvent.SetFieldsFromConfig(it))
            }
        )
    }
    if (state.showShareDialog) {
        ShareConfig(
            onDismiss = {
                onEvent(UiEvent.SheetEvent.TriggerShareDialog)
            }
        )
    }
    if (state.showStoragePermissionRequestDialog) {
        RequestStoragePermissionDialog(
            onDismiss = { onEvent(UiEvent.SheetEvent.TriggerStoragePermissionRequest) }
        )
    }
    if (state.showSaveDialog) {
        SaveConfigDialog(
            rpc = state.rpcConfig,
            onDismiss = { onEvent(UiEvent.SheetEvent.TriggerSaveDialog) },
            onSaved = {
                scope.launch {
                    snackBarHostState.showSnackbar(it)
                }
            }
        )
    }
    if (state.showDeleteDialog) {
        DeleteConfigDialog(
            onDismiss = {
                onEvent(UiEvent.SheetEvent.TriggerDeleteDialog)
            },
            onFilesDeleted = {
                scope.launch {
                    snackBarHostState.showSnackbar(it)
                }
            }
        )
    }
    if (state.showPreviewDialog) {
        val json = Prefs[Prefs.USER_DATA, "{}"]
        val user = Json.decodeFromString<User>(json)
        PreviewDialog(
            user = user,
            rpc = state.rpcConfig,
            onDismiss = {
                onEvent(UiEvent.SheetEvent.TriggerPreviewDialog)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRpcScreen(
    snackBarHostState: SnackbarHostState,
    state: UiState,
    onBackPressed: () -> Unit,
    onEvent: (UiEvent) -> Unit,

    ) {
    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
            rememberTopAppBarState(),
            canScroll = { true })

    Scaffold(
        snackbarHost = { SnackbarHost(snackBarHostState) },
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.main_customRpc),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                },
                navigationIcon = { BackButton { onBackPressed() } },
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = { onEvent(UiEvent.TriggerBottomSheet) }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "menu"
                        )
                    }
                })
        }) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            RpcTextFieldsColumn(
                snackBarHostState = snackBarHostState,
                uiState = state,
                onEvent = onEvent
            )
        }
    }
}

@Composable
private fun RpcTextFieldsColumn(
    onEvent: (UiEvent) -> Unit,
    uiState: UiState,
    snackBarHostState: SnackbarHostState,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var isCustomRpcEnabled by remember {
        mutableStateOf(AppUtils.customRpcRunning())
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SwitchBar(
                title = stringResource(id = R.string.enable_customRpc),
                isChecked = isCustomRpcEnabled
            ) {
                isCustomRpcEnabled = !isCustomRpcEnabled
                when (isCustomRpcEnabled) {
                    true -> {
                        context.stopService(Intent(context, AppDetectionService::class.java))
                        context.stopService(Intent(context, MediaRpcService::class.java))
                        context.stopService(Intent(context, ExperimentalRpc::class.java))
                        val intent = Intent(context, CustomRpcService::class.java)
                        val string = uiState.rpcConfig.dataToString()
                        intent.putExtra("RPC", string)
                        Prefs[Prefs.LAST_RUN_CUSTOM_RPC] = string
                        context.startService(intent)
                    }

                    false -> context.stopService(Intent(context, CustomRpcService::class.java))
                }
            }

            item {
                Text(
                    text = "Live preview",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp)
                )
                val previewType = when (uiState.rpcConfig.type.toIntOrNull() ?: 0) {
                    1 -> context.getString(R.string.activity_streaming_title, uiState.rpcConfig.name)
                    2 -> context.getString(R.string.activity_listening_title, uiState.rpcConfig.name)
                    3 -> context.getString(R.string.activity_watching_title, uiState.rpcConfig.name)
                    4 -> ""
                    5 -> context.getString(R.string.activity_competiting_title, uiState.rpcConfig.name)
                    else -> context.getString(R.string.activity_playing_title)
                }
                ProfileCard(
                    user = Prefs.getUser(),
                    padding = 16.dp,
                    rpcConfig = uiState.rpcConfig,
                    type = previewType,
                    showTs = uiState.rpcConfig.timestampsStart.isNotBlank() ||
                        uiState.rpcConfig.timestampsStop.isNotBlank()
                )
            }

            item {
                Text(
                    text = "Activity details",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 4.dp)
                )
            }
        }
        with(uiState.rpcConfig) {
            item {
                RpcField(
                    value = name, label = R.string.activity_name
                ) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(name = it)))
                }
            }

            item {
                RpcField(
                    value = details, label = R.string.activity_details
                ) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(details = it)))
                }
            }

            item {
                RpcField(
                    value = state, label = R.string.activity_state
                ) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(state = it)))
                }
            }

            item {
                Row {
                    RpcField(
                        value = partyCurrentSize,
                        label = R.string.party_current,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError =
                            partyCurrentSize.isNotEmpty() && (
                                    partyCurrentSize.toIntOrNull() == null ||
                                            0 >= partyCurrentSize.toInt() ||
                                            (partyMaxSize.toIntOrNull() != null && partyCurrentSize.toInt() > partyMaxSize.toInt())
                                    ),
                        errorMessage =
                            if (partyCurrentSize.isNotEmpty()) {
                                if (partyCurrentSize.toIntOrNull() == null) {
                                    stringResource(R.string.party_invalid_number)
                                } else if (0 >= partyCurrentSize.toInt()) {
                                    stringResource(R.string.party_less_than_zero)
                                } else if (partyMaxSize.toIntOrNull() != null && partyCurrentSize.toInt() > partyMaxSize.toInt()) {
                                    stringResource(R.string.party_greater_than_max)
                                } else {
                                    ""
                                }
                            } else {
                                ""
                            }

                    ) {
                        onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(partyCurrentSize = it)))
                    }
                }
            }

            item {
                AnimatedVisibility(visible = partyCurrentSize.isNotBlank()) {
                    RpcField(
                        value = partyMaxSize,
                        label = R.string.party_max,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError =
                            partyMaxSize.isNotEmpty() && (
                                    partyMaxSize.toIntOrNull() == null ||
                                            0 >= partyMaxSize.toInt() ||
                                            (partyCurrentSize.toIntOrNull() != null && partyCurrentSize.toInt() > partyMaxSize.toInt())
                                    ),
                        errorMessage =
                            if (partyMaxSize.isNotEmpty()) {
                                if (partyMaxSize.toIntOrNull() == null) {
                                    stringResource(R.string.party_invalid_number)
                                } else if (0 >= partyMaxSize.toInt()) {
                                    stringResource(R.string.party_less_than_zero)
                                } else if (partyCurrentSize.toIntOrNull() != null && partyCurrentSize.toInt() > partyMaxSize.toInt()) {
                                    stringResource(R.string.party_greater_than_max)
                                } else {
                                    ""
                                }
                            } else if (partyCurrentSize.isNotEmpty() && partyMaxSize.isBlank()) {
                                stringResource(R.string.party_max_cannot_be_empty)
                            } else {
                                ""
                            }
                    ) {
                        onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(partyMaxSize = it)))
                    }
                }
            }

            item {
                Text(
                    text = "Timing",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 4.dp)
                )
            }

            item {
                RpcField(
                    value = timestampsStart,
                    label = R.string.activity_start_timestamps,
                    isError = timestampsStart.isNotBlank() &&
                        (timestampsStart.toLongOrNull()?.let { it <= 0L } ?: true),
                    errorMessage = "Enter a valid positive timestamp",

                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.EditCalendar,
                            contentDescription = null,
                            modifier = Modifier.clickable {
                                onEvent(UiEvent.TriggerStartTimeStampsDialog)
                            })
                    },
                    content = {
                        if (uiState.showStartTimeStampsPickerDialog) {
                            DateTimePickerDialog(
                                selectedDate = timestampsStart.toLongOrNull(),
                                onDismiss = { onEvent(UiEvent.TriggerStartTimeStampsDialog) }
                            ) {
                                onEvent(
                                    UiEvent.SetFieldsFromConfig(
                                        uiState.rpcConfig.copy(
                                            timestampsStart = it.toString()
                                        )
                                    )
                                )
                            }
                        }
                    }) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(timestampsStart = it)))
                }
            }

            item {
                RpcField(
                    value = timestampsStop,
                    label = R.string.activity_stop_timestamps,
                    isError = timestampsStop.isNotBlank() &&
                        ((timestampsStop.toLongOrNull()?.let { it <= 0L } ?: true) ||
                            (timestampsStart.toLongOrNull() != null &&
                                timestampsStop.toLongOrNull()?.let { it <= timestampsStart.toLong() } == true)),
                    errorMessage = if (timestampsStop.toLongOrNull() != null &&
                        timestampsStart.toLongOrNull() != null &&
                        timestampsStop.toLong() <= timestampsStart.toLong()
                    ) "End time must be after start time" else "Enter a valid positive timestamp",

                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.EditCalendar,
                            contentDescription = null,
                            modifier = Modifier.clickable {
                                onEvent(UiEvent.TriggerStopTimeStampsDialog)
                            })
                    },
                    content = {
                        if (uiState.showStopTimeStampsPickerDialog) {
                            DateTimePickerDialog(
                                selectedDate = timestampsStop.toLongOrNull(),
                                onDismiss = { onEvent(UiEvent.TriggerStopTimeStampsDialog) }
                            ) {
                                onEvent(
                                    UiEvent.SetFieldsFromConfig(
                                        uiState.rpcConfig.copy(
                                            timestampsStop = it.toString()
                                        )
                                    )
                                )
                            }
                        }
                    }) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(timestampsStop = it)))
                }
            }

            item {
                Text(
                    text = "Activity options",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 4.dp)
                )
            }

            val iconStatus = if (uiState.activityTypeIsExpanded)
                Icons.Default.KeyboardArrowUp
            else
                Icons.Default.KeyboardArrowDown

            item {
                RpcField(
                    value = platform,
                    label = R.string.activity_platform,
                    trailingIcon = {
                        Icon(
                            imageVector = iconStatus,
                            contentDescription = null,
                            modifier = Modifier.clickable {
                                onEvent(UiEvent.TriggerPlatformDropDownMenu)
                            })
                    },
                    content = {
                        DropdownMenu(
                            expanded = uiState.platformIsExpanded, onDismissRequest = {
                                onEvent(UiEvent.TriggerPlatformDropDownMenu)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Constants.ACTIVITY_PLATFORMS.forEach { (label, value) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(text = label)
                                    },
                                    onClick = {
                                        onEvent(
                                            UiEvent.SetFieldsFromConfig(
                                                uiState.rpcConfig.copy(
                                                    platform = value
                                                )
                                            )
                                        )
                                        onEvent(UiEvent.TriggerPlatformDropDownMenu)
                                    },
                                )
                            }
                        }
                    }
                ) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(platform = it)))
                }
            }

            item {
                RpcField(
                    value = status,
                    label = R.string.activity_status_online_idle_dnd,
                    trailingIcon = {
                        Icon(
                            imageVector = iconStatus,
                            contentDescription = null,
                            modifier = Modifier.clickable {
                                onEvent(UiEvent.TriggerStatusDropDownMenu)
                            })
                    },
                    content = {
                        DropdownMenu(
                            expanded = uiState.statusIsExpanded, onDismissRequest = {
                                onEvent(UiEvent.TriggerStatusDropDownMenu)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Constants.ACTIVITY_STATUS.forEach { (resId, value) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(text = stringResource(resId))
                                    },
                                    onClick = {
                                        onEvent(
                                            UiEvent.SetFieldsFromConfig(
                                                uiState.rpcConfig.copy(
                                                    status = value
                                                )
                                            )
                                        )
                                        onEvent(UiEvent.TriggerStatusDropDownMenu)
                                    },
                                )
                            }
                        }
                    }
                ) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(status = it)))
                }
            }

            item {
                Text(
                    text = "Buttons",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 4.dp)
                )
            }

            item {
                RpcField(
                    value = button1, label = R.string.activity_button1_text,
                    isError = button1.length >= MAX_ALLOWED_CHARACTER_LENGTH,
                    errorMessage = stringResource(R.string.activity_button_max_character)
                ) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(button1 = it)))
                }
            }
            item {
                AnimatedVisibility(visible = button1.isNotBlank()) {
                    RpcField(
                        value = button1link,
                        label = R.string.activity_button1_url,
                        isError = button1link.isNotBlank() && !isValidHttpUrl(button1link),
                        errorMessage = "Enter a complete HTTP or HTTPS URL"
                    ) {
                        onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(button1link = it)))
                    }
                }
            }

            item {
                RpcField(
                    value = button2, label = R.string.activity_button2_text,
                    isError = button2.length >= MAX_ALLOWED_CHARACTER_LENGTH,
                    errorMessage = stringResource(R.string.activity_button_max_character)
                ) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(button2 = it)))
                }
            }

            item {
                AnimatedVisibility(visible = button2.isNotBlank()) {
                    RpcField(
                        value = button2link,
                        label = R.string.activity_button2_url,
                        isError = button2link.isNotBlank() && !isValidHttpUrl(button2link),
                        errorMessage = "Enter a complete HTTP or HTTPS URL"
                    ) {
                        onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(button2link = it)))
                    }
                }
            }
            item {
                Text(
                    text = "Artwork",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 4.dp)
                )
            }

            item {
                var openPickerDialog by remember {
                    mutableStateOf(false)
                }
                var showProgress by remember {
                    mutableStateOf(false)
                }
                RpcField(
                    value = largeImg,
                    label = R.string.activity_large_image,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "openGallery",
                            modifier = Modifier.clickable {
                                openPickerDialog = true
                            })
                    },
                    content = {
                        ImagePicker(
                            visible = openPickerDialog,
                            onDismiss = { openPickerDialog = false },
                            showProgress = showProgress
                        ) { uri ->
                            showProgress = true
                            onEvent(UiEvent.UploadImage(context.uriToFile(uri)) { result ->
                                showProgress = false
                                openPickerDialog = false
                                onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(largeImg = result)))
                            })
                        }
                    }) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(largeImg = it)))
                }
            }
            item {
                AnimatedVisibility(visible = isValidHttpUrl(largeImg)) {
                    AsyncImage(
                        model = largeImg,
                        contentDescription = "Large activity artwork preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .height(140.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }
            }
            item {
                AnimatedVisibility(visible = largeImg.isNotBlank()) {
                    RpcField(
                        value = largeText,
                        label = R.string.activity_large_text
                    ) {
                        onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(largeText = it)))
                    }
                }
            }
            item {
                var openPickerDialog by remember {
                    mutableStateOf(false)
                }
                var showProgress by remember {
                    mutableStateOf(false)
                }
                RpcField(
                    value = smallImg,
                    label = R.string.activity_small_image,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "openGallery",
                            modifier = Modifier.clickable {
                                openPickerDialog = true
                            })
                    },
                    content = {
                        ImagePicker(
                            visible = openPickerDialog,
                            onDismiss = { openPickerDialog = false },
                            showProgress = showProgress
                        ) { uri ->
                            showProgress = true
                            onEvent(UiEvent.UploadImage(context.uriToFile(uri)) { result ->
                                showProgress = false
                                openPickerDialog = false
                                onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(smallImg = result)))
                            })
                        }
                    }) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(smallImg = it)))
                }
            }
            item {
                AnimatedVisibility(visible = isValidHttpUrl(smallImg)) {
                    AsyncImage(
                        model = smallImg,
                        contentDescription = "Small activity artwork preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .height(100.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }
            }
            item {
                AnimatedVisibility(visible = smallImg.isNotBlank()) {
                    RpcField(
                        value = smallText,
                        label = R.string.activity_small_text
                    ) {
                        onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(smallText = it)))
                    }
                }
            }
            item {
                Text(
                    text = "Activity type",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 4.dp)
                )
            }

            val icon = if (uiState.activityTypeIsExpanded)
                Icons.Default.KeyboardArrowUp
            else
                Icons.Default.KeyboardArrowDown

            item {
                RpcField(
                    value = type,
                    label = R.string.activity_type,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.clickable {
                                onEvent(UiEvent.TriggerActivityTypeDropDownMenu)
                            })
                    }) {
                    onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(type = it)))
                }

                DropdownMenu(
                    expanded = uiState.activityTypeIsExpanded, onDismissRequest = {
                        onEvent(UiEvent.TriggerActivityTypeDropDownMenu)
                    }, modifier = Modifier.fillMaxWidth()
                ) {
                    Constants.ACTIVITY_TYPE.forEach { (label, value) ->
                        DropdownMenuItem(
                            text = {
                                Text(text = label)
                            },
                            onClick = {
                                onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(type = value.toString())))
                                onEvent(UiEvent.TriggerActivityTypeDropDownMenu)
                            },
                        )
                    }
                }
            }
            item {
                AnimatedVisibility(visible = type == "1") {
                    val streamUrlInfoText = stringResource(id = R.string.stream_url_info)
                    RpcField(
                        value = url,
                        label = R.string.stream_url,
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        snackBarHostState.showSnackbar(
                                            message = streamUrlInfoText
                                        )
                                    }
                                })
                        }
                    ) {
                        onEvent(UiEvent.SetFieldsFromConfig(uiState.rpcConfig.copy(url = it)))
                    }
                }
                Spacer(modifier = Modifier.size(100.dp))
            }
        }
    }
}


private fun isValidHttpUrl(value: String): Boolean {
    return runCatching {
        val uri = URI(value.trim())
        (uri.scheme.equals("http", ignoreCase = true) ||
            uri.scheme.equals("https", ignoreCase = true)) &&
            !uri.host.isNullOrBlank()
    }.getOrDefault(false)
}

@Preview
@Composable
fun CustomRpcPreview() {
    CustomRPC(onBackPressed = {})
}