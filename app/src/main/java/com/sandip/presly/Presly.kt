/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * Kizzy.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly

import android.annotation.SuppressLint
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.viewModels
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.accompanist.navigation.animation.AnimatedNavHost
import com.google.accompanist.navigation.animation.rememberAnimatedNavController
import com.sandip.presly.domain.model.toVersion
import com.sandip.presly.domain.model.release.Release
import com.sandip.presly.feature_about.about.About
import com.sandip.presly.feature_about.about.Credits
import com.sandip.presly.feature_about.about.CreditsScreenViewModel
import com.sandip.presly.feature_apps_rpc.AppsRPC
import com.sandip.presly.feature_apps_rpc.AppsScreenViewModel
import com.sandip.presly.feature_console_rpc.GamesScreen
import com.sandip.presly.feature_console_rpc.GamesViewModel
import com.sandip.presly.feature_custom_rpc.CustomRPC
import com.sandip.presly.feature_custom_rpc.CustomScreenViewModel
import com.sandip.presly.feature_home.Home
import com.sandip.presly.feature_home.HomeScreenViewModel
import com.sandip.presly.feature_home.feature.homeFeaturesProvider
import com.sandip.presly.feature_logs.LogScreen
import com.sandip.presly.feature_logs.LogsViewModel
import com.sandip.presly.feature_media_rpc.MediaRPC
import com.sandip.presly.feature_media_rpc.MediaScreenViewModel
import com.sandip.presly.feature_profile.ui.login.LoginScreen
import com.sandip.presly.feature_profile.ui.user.UserScreen
import com.sandip.presly.feature_profile.ui.user.UserViewModel
import com.sandip.presly.feature_rpc_base.AppUtils
import com.sandip.presly.feature_rpc_base.services.AppDetectionService
import com.sandip.presly.feature_rpc_base.services.CustomRpcService
import com.sandip.presly.feature_rpc_base.services.ExperimentalRpc
import com.sandip.presly.feature_rpc_base.services.MediaRpcService
import com.sandip.presly.feature_settings.language.Language
import com.sandip.presly.feature_settings.rpc_settings.RpcSettings
import com.sandip.presly.feature_settings.style.Appearance
import com.sandip.presly.feature_settings.style.DarkThemePreferences
import com.sandip.presly.feature_startup.StartUp
import com.sandip.presly.navigation.Routes
import com.sandip.presly.navigation.animatedComposable
import com.sandip.presly.preference.Prefs
import com.sandip.presly.feature_experimental_rpc.ExperimentalRpcScreen
import com.sandip.presly.feature_experimental_rpc.ExperimentalRpcViewmodel
import com.sandip.presly.feature_experimental_rpc.apps.ExperimentalRpcAppsScreen

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalAnimationApi::class)
@Composable
internal fun ComponentActivity.Presly(
    usageAccessStatus: MutableState<Boolean>,
    notificationListenerAccess: MutableState<Boolean>,
) {
    Scaffold()
    {
        val navController = rememberAnimatedNavController()
        AnimatedNavHost(
            navController = navController,
            startDestination = if (Prefs[Prefs.IS_FIRST_LAUNCHED, true]) Routes.SETUP else Routes.HOME
        ) {
            animatedComposable(Routes.SETUP) {
                StartUp(
                    usageAccessStatus = usageAccessStatus,
                    mediaControlStatus = notificationListenerAccess,
                    navigateToLanguages = {
                        navController.navigate(Routes.LANGUAGES) {
                            launchSingleTop = true
                        }
                    },
                    navigateToHome = {
                        Prefs[Prefs.IS_FIRST_LAUNCHED] = false
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.SETUP) { inclusive = true }
                        }
                    },
                    navigateToLogin = {
                        navController.navigate(Routes.PROFILE)
                    })
            }
            animatedComposable(Routes.HOME) {
                val release = Prefs.getSavedLatestRelease()
                val user = Prefs.getUser()
                val viewModel by viewModels<HomeScreenViewModel>()
                val state = viewModel.aboutScreenState.collectAsState().value
                val pendingNotificationRelease = remember { mutableStateOf<Release?>(null) }
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    Prefs[Prefs.UPDATE_NOTIFICATION_PERMISSION_REQUESTED] = true
                    if (granted) {
                        pendingNotificationRelease.value?.let { update ->
                            postUpdateNotification(this@Presly, update)
                        }
                    }
                    pendingNotificationRelease.value = null
                }

                LaunchedEffect(Unit) {
                    viewModel.getLatestUpdate()
                }

                LaunchedEffect(state) {
                    val latest = (state as? com.sandip.presly.feature_home.HomeScreenState.LoadingCompleted)?.release
                    if (latest != null &&
                        latest.toVersion().whetherNeedUpdate(BuildConfig.VERSION_NAME.toVersion())
                    ) {
                        val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(
                                this@Presly,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED

                        if (canPost) {
                            postUpdateNotification(this@Presly, latest)
                        } else if (!Prefs[Prefs.UPDATE_NOTIFICATION_PERMISSION_REQUESTED, false]) {
                            // Ask once; repeatedly prompting on every app launch is disruptive.
                            Prefs[Prefs.UPDATE_NOTIFICATION_PERMISSION_REQUESTED] = true
                            pendingNotificationRelease.value = latest
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                val latestRelease = (state as? com.sandip.presly.feature_home.HomeScreenState.LoadingCompleted)
                    ?.release ?: release
                val showBadge = latestRelease
                    ?.toVersion()
                    ?.whetherNeedUpdate(BuildConfig.VERSION_NAME.toVersion())
                    ?: false
                Home(
                    state = state,
                    checkForUpdates = {
                        if (latestRelease != null && latestRelease.toVersion() > BuildConfig.VERSION_NAME.toVersion()) {
                            viewModel.setReleaseFromPrefs(latestRelease)
                        } else {
                            viewModel.getLatestUpdate()
                        }
                    },
                    showBadge = showBadge,
                    features = homeFeaturesProvider(
                        navigateTo = { navController.navigate(it) },
                        hasUsageAccess = usageAccessStatus,
                        hasNotificationAccess = notificationListenerAccess,
                        userVerified = user?.verified == true
                    ),
                    user = user,
                    navigateToProfile = {
                        navController.navigate(Routes.PROFILE)
                    },
                    navigateToStyleAndAppearance = {
                        navController.navigate(Routes.STYLE_AND_APPEARANCE)
                    },
                    navigateToLanguages = {
                        navController.navigate(Routes.LANGUAGES)
                    },
                    navigateToAbout = {
                        navController.navigate(Routes.ABOUT)
                    },
                    navigateToRpcSettings = {
                        navController.navigate(Routes.RPC_SETTINGS)
                    },
                    navigateToLogsScreen = {
                        navController.navigate(Routes.LOGS_SCREEN)
                    }
                )
            }
            animatedComposable(Routes.APPS_DETECTION) {
                val viewModel by viewModels<AppsScreenViewModel>()
                AppsRPC(
                    onBackPressed = { navController.popBackStack() },
                    hasUsageAccess = usageAccessStatus.value,
                    state = viewModel.state.collectAsState().value,
                    updateAppEnabled = viewModel::updateAppEnabled,
                )
            }
            animatedComposable(Routes.CUSTOM_RPC) {
                val viewModel by viewModels<CustomScreenViewModel>()
                CustomRPC(
                    onBackPressed = { navController.popBackStack() },
                    state = viewModel.uiState.collectAsState().value,
                    onEvent = viewModel::onEvent
                )
            }
            animatedComposable(Routes.MEDIA_RPC) {
                val viewModel by viewModels<MediaScreenViewModel>()
                MediaRPC(
                    onBackPressed = { navController.popBackStack() },
                    state = viewModel.state.collectAsState().value,
                    hasNotificationAccess = notificationListenerAccess.value,
                    updateMediaAppEnabled = viewModel::updateMediaAppEnabled
                )
            }
            animatedComposable(Routes.PROFILE) {
                var loggedIn by remember {
                    mutableStateOf(Prefs[Prefs.TOKEN, ""].isNotEmpty())
                }
                if (loggedIn) {
                    val viewModel by viewModels<UserViewModel>()
                    UserScreen(
                        state = viewModel.state.value,
                        onBackPressed = navController::popBackStack,
                        onLoggedOut = {
                            stopService(Intent(this@Presly, AppDetectionService::class.java))
                            stopService(Intent(this@Presly, MediaRpcService::class.java))
                            stopService(Intent(this@Presly, CustomRpcService::class.java))
                            stopService(Intent(this@Presly, ExperimentalRpc::class.java))
                            val restartIntent =
                                packageManager.getLaunchIntentForPackage(packageName)
                            if (restartIntent != null) {
                                restartIntent.addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                )
                                startActivity(restartIntent)
                                finish()
                            } else {
                                loggedIn = false
                            }
                        }
                    )
                } else {
                    LoginScreen(
                        onBackPressed = navController::popBackStack,
                        onCompleted = {
                            loggedIn = true
                        },
                    )
                }
            }
            animatedComposable(Routes.CONSOLE_RPC) {
                val viewModel by viewModels<GamesViewModel>()
                GamesScreen(
                    onBackPressed = { navController.popBackStack() },
                    onEvent = { viewModel.onUiEvent(it) },
                    isSearchBarVisible = viewModel.isSearchBarVisible.value,
                    state = viewModel.state.value,
                    serviceEnabled = AppUtils.customRpcRunning()
                )
            }
            animatedComposable(Routes.LANGUAGES) {
                Language(
                    onBackPressed = { navController.popBackStack() },
                    updateLocaleLanguage = MainActivity::setLanguage
                )
            }
            animatedComposable(Routes.STYLE_AND_APPEARANCE) {
                Appearance(onBackPressed = {
                    navController.popBackStack()
                }) {
                    navController.navigate(Routes.DARK_THEME)
                }
            }
            animatedComposable(Routes.DARK_THEME) {
                DarkThemePreferences {
                    navController.popBackStack()
                }
            }
            animatedComposable(Routes.RPC_SETTINGS) {
                RpcSettings { navController.popBackStack() }
            }
            animatedComposable(Routes.LOGS_SCREEN) {
                val viewModel by viewModels<LogsViewModel>()
                LogScreen(viewModel)
            }
            animatedComposable(Routes.ABOUT) {
                About(
                    onBackPressed = {
                        navController.popBackStack()
                    },
                    navigateToCredits = {
                        navController.navigate(Routes.CREDITS)
                    }
                )
            }
            animatedComposable(Routes.CREDITS) {
                val viewModel by viewModels<CreditsScreenViewModel>()
                Credits(
                    state = viewModel.creditScreenState.collectAsState().value,
                    onBackPressed = {
                        navController.popBackStack()
                    }
                )
            }

            val experimentalRpcViewModel by lazy {
                viewModels<ExperimentalRpcViewmodel>()
            }

            animatedComposable(Routes.EXPERIMENTAL_RPC) {
                ExperimentalRpcScreen(
                    state = experimentalRpcViewModel.value.uiState.collectAsState().value,
                    onEvent = experimentalRpcViewModel.value::onEvent,
                    onBackPressed = { navController.popBackStack() },
                    hasUsageAccess = usageAccessStatus.value,
                    hasNotificationAccess = notificationListenerAccess.value,
                    navigateToAppSelection = {
                        navController.navigate(Routes.EXPERIMENTAL_RPC_APPS)
                    },
                )
            }

            animatedComposable(Routes.EXPERIMENTAL_RPC_APPS) {
                ExperimentalRpcAppsScreen(
                    onBackPressed = { navController.popBackStack() },
                    state = experimentalRpcViewModel.value.uiState.collectAsState().value,
                    onEvent = experimentalRpcViewModel.value::onEvent,
                )
            }
        }
    }
}

private const val UPDATE_CHANNEL_ID = "presly_updates"

private fun postUpdateNotification(context: Context, release: Release) {
    val version = release.tagName?.takeIf { it.isNotBlank() } ?: return
    if (Prefs[Prefs.LAST_NOTIFIED_RELEASE, ""] == version) return

    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager.createNotificationChannel(
            NotificationChannel(
                UPDATE_CHANNEL_ID,
                "App updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications about new Presly releases"
            }
        )
    }

    val releaseUrl = release.htmlUrl
        ?: release.url
        ?: "https://github.com/Sandipeyy/Presly/releases/latest"
    val openRelease = Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl))
    val pendingIntent = PendingIntent.getActivity(
        context,
        version.hashCode(),
        openRelease,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("Presly $version is available")
        .setContentText(release.name ?: "A new version of Presly is ready to download.")
        .setStyle(
            NotificationCompat.BigTextStyle().bigText(
                release.body?.takeIf { it.isNotBlank() }
                    ?: "Open the release page to see what's new."
            )
        )
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()

    try {
        NotificationManagerCompat.from(context).notify(version.hashCode(), notification)
        Prefs[Prefs.LAST_NOTIFIED_RELEASE] = version
    } catch (_: SecurityException) {
        // The in-app update dialog remains available when notifications are blocked.
    }
}
