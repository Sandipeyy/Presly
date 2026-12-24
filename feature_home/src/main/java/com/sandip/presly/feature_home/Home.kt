/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * Home.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_home

import android.content.ComponentName
import android.app.StatusBarManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.sandip.presly.domain.model.toVersion
import com.sandip.presly.domain.model.user.User
import com.sandip.presly.feature_home.feature.Features
import com.sandip.presly.feature_home.feature.HomeFeature
import com.sandip.presly.feature_home.feature.ToolTipContent
import com.sandip.presly.feature_rpc_base.services.PreslyTileService
import com.sandip.presly.feature_settings.SettingsDrawer
import com.sandip.presly.resources.R
import com.sandip.presly.ui.components.ChipSection
import com.sandip.presly.ui.components.UpdateDialog
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Home(
    state: HomeScreenState,
    checkForUpdates: () -> Unit,
    showBadge: Boolean,
    features: List<HomeFeature>,
    user: User?,
    navigateToProfile: () -> Unit,
    navigateToStyleAndAppearance: () -> Unit,
    navigateToLanguages: () -> Unit,
    navigateToAbout: () -> Unit,
    navigateToRpcSettings: () -> Unit,
    navigateToLogsScreen: () -> Unit,
) {
    val ctx = LocalContext.current
    var homeItems by remember {
        mutableStateOf(features)
    }
    var showUpdateDialog by remember {
        mutableStateOf(false)
    }
    var showTileInstructions by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        val latest = (state as? HomeScreenState.LoadingCompleted)?.release
        if (latest != null &&
            latest.toVersion().whetherNeedUpdate(BuildConfig.VERSION_NAME.toVersion())
        ) {
            showUpdateDialog = true
        }
    }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    OnLifecycleEvent { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
            homeItems = features
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                SettingsDrawer(
                    user = user,
                    navigateToHome = { scope.launch { drawerState.close() } },
                    showPreslyQuickieRequestItem = !PreslyTileService.tileAdded.value,
                    onRequestAddTile = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val manager = ctx.getSystemService(StatusBarManager::class.java)
                            if (manager != null) {
                                manager.requestAddTileService(
                                    ComponentName(ctx, PreslyTileService::class.java),
                                    ctx.getString(R.string.qs_tile_label),
                                    android.graphics.drawable.Icon.createWithResource(
                                        ctx,
                                        R.drawable.ic_tile_play
                                    ),
                                    ContextCompat.getMainExecutor(ctx)
                                ) { result ->
                                    val message = when (result) {
                                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                                            "Presly tile added. Find it in Quick Settings."
                                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                                            "Presly is already in your Quick Settings."
                                        else -> "Tile was not added. You can try again from the drawer."
                                    }
                                    Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
                                }
                            } else {
                                Toast.makeText(ctx, "Quick Settings tile requests are unavailable on this device.", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            showTileInstructions = true
                        }
                    },
                    navigateToProfile = navigateToProfile,
                    navigateToStyleAndAppearance = navigateToStyleAndAppearance,
                    navigateToLanguages = navigateToLanguages,
                    navigateToAbout = navigateToAbout,
                    navigateToRpcSettings = navigateToRpcSettings,
                    navigateToLogsScreen = navigateToLogsScreen
                )
            }
        }) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.presly_mark),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Presly",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                        ) {
                            Icon(
                                Icons.Outlined.Menu, Icons.Outlined.Menu.name,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { checkForUpdates() }
                        ) {
                            BadgedBox(
                                badge = {
                                    if (showBadge) {
                                        Badge(
                                            modifier = Modifier
                                                .offset(8.dp, (-14).dp)
                                                .size(8.dp)
                                                .clip(CircleShape),
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError,
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Update,
                                    contentDescription = if (showBadge) {
                                        "Update available"
                                    } else {
                                        "Check for updates"
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = { navigateToProfile() }) {
                            if (user != null) {
                                AsyncImage(
                                    model = user.getAvatarImage(),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .border(
                                            2.dp,
                                            MaterialTheme.colorScheme.secondary,
                                            CircleShape,
                                        )
                                        .clip(CircleShape),
                                    placeholder = painterResource(R.drawable.error_avatar),
                                    contentDescription = user.username
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = "Profile",
                                )
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier.padding(paddingValues),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    PresenceCard(user = user, features = homeItems)
                }
                item {
                    SectionLabel(stringResource(id = R.string.home_modes))
                }
                item {
                    Features(homeItems) {
                        homeItems = homeItems.mapIndexed { j, item ->
                            if (it == j) {
                                item.copy(isChecked = !item.isChecked)
                            } else {
                                if (item.isChecked) {
                                    item.copy(isChecked = false)
                                } else {
                                    item
                                }
                            }
                        }
                    }
                }
                item {
                    SectionLabel(stringResource(id = R.string.home_links))
                    ChipSection()
                }
            }
            when (state) {
                is HomeScreenState.LoadingCompleted -> {
                    if (showUpdateDialog) {
                        if (state.release.toVersion()
                                .whetherNeedUpdate(BuildConfig.VERSION_NAME.toVersion())
                        ) {
                            with(state.release) {
                                UpdateDialog(
                                    newVersionPublishDate = publishedAt ?: "",
                                    newVersionSize = assets?.getOrNull(0)?.size ?: 0,
                                    newVersionLog = body ?: "",
                                    releaseUrl = htmlUrl ?: url ?: "https://github.com/Sandipeyy/Presly/releases/latest",
                                    onDismissRequest = {
                                        showUpdateDialog = false
                                    },
                                )
                            }
                        } else {
                            Toast.makeText(
                                ctx,
                                ctx.getString(R.string.update_no_updates_available),
                                Toast.LENGTH_SHORT
                            ).show()
                            showUpdateDialog = false
                        }
                    }
                }

                else -> {}
            }
        }
    }

    if (showTileInstructions) {
        AlertDialog(
            onDismissRequest = { showTileInstructions = false },
            title = { Text("Add Presly to Quick Settings") },
            text = {
                Text(
                    "On Android 12, tiles must be added manually:\n\n" +
                        "1. Swipe down from the top twice to open Quick Settings.\n" +
                        "2. Tap the pencil or Edit button.\n" +
                        "3. Find Presly in the available tiles.\n" +
                        "4. Drag it into your active tiles and tap Done.\n\n" +
                        "Then open Quick Settings and tap Presly to choose an RPC."
                )
            },
            confirmButton = {
                TextButton(onClick = { showTileInstructions = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
fun OnLifecycleEvent(onEvent: (owner: LifecycleOwner, event: Lifecycle.Event) -> Unit) {
    val eventHandler = rememberUpdatedState(onEvent)
    val lifecycleOwner = rememberUpdatedState(LocalLifecycleOwner.current)

    DisposableEffect(lifecycleOwner.value) {
        val lifecycle = lifecycleOwner.value.lifecycle
        val observer = LifecycleEventObserver { owner, event ->
            eventHandler.value(owner, event)
        }

        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
        }
    }
}

@Preview
@Composable
fun HomeScreenPreview() {
    Home(
        state = HomeScreenState.Loading,
        checkForUpdates = {},
        showBadge = true,
        features = fakeFeatures,
        user = fakeUser,
        navigateToProfile = { },
        navigateToStyleAndAppearance = { },
        navigateToLanguages = { },
        navigateToAbout = { },
        navigateToRpcSettings = { }) {

    }
}

val fakeFeatures = listOf(
    HomeFeature(
        title = "App Detection",
        icon = R.drawable.ic_apps,
        shape = RoundedCornerShape(20.dp, 44.dp, 20.dp, 44.dp),
        tooltipText = ToolTipContent.APP_DETECTION_DOCS
    ), HomeFeature(
        title = "Media RPC",
        icon = R.drawable.ic_media_rpc,
        shape = RoundedCornerShape(44.dp, 20.dp, 44.dp, 20.dp),
        tooltipText = ToolTipContent.MEDIA_RPC_DOCS
    ), HomeFeature(
        title = "Custom RPC",
        icon = R.drawable.ic_rpc_placeholder,
        shape = RoundedCornerShape(44.dp, 20.dp, 44.dp, 20.dp),
        tooltipText = ToolTipContent.CUSTOM_RPC_DOCS
    ), HomeFeature(
        title = "Console RPC",
        icon = R.drawable.ic_console_games,
        shape = RoundedCornerShape(20.dp, 44.dp, 20.dp, 44.dp),
        tooltipText = ToolTipContent.CONSOLE_RPC_DOCS
    ),
    HomeFeature(
        title = "Experimental RPC",
        icon = R.drawable.ic_dev_rpc,
        shape = RoundedCornerShape(20.dp, 44.dp, 20.dp, 44.dp),
        tooltipText = ToolTipContent.EXPERIMENTAL_RPC_DOCS
    ),
    HomeFeature(
        title = "Coming Soon",
        icon = R.drawable.ic_info,
        shape = RoundedCornerShape(20.dp, 44.dp, 20.dp, 44.dp),
        showSwitch = false
    )
)

val fakeUser = User(
    accentColor = null,
    avatar = null,
    avatarDecoration = null,
    badges = null,
    banner = null,
    bannerColor = null,
    discriminator = "3050",
    id = null,
    publicFlags = null,
    username = "yzziK",
    special = null,
    verified = false,
    nitro = true,
    bio = "Hello 👋"
)