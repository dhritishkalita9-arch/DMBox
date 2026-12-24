package com.dmonly.app

import android.Manifest
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dmonly.app.data.ThemeMode
import com.dmonly.app.engine.AppUpdater
import com.dmonly.app.engine.TestScenario
import com.dmonly.app.service.SystemHealthChecker
import com.dmonly.app.ui.components.BottomDock
import com.dmonly.app.ui.components.DmOnlyTab
import com.dmonly.app.ui.components.rememberHapticController
import com.dmonly.app.ui.screens.DashboardScreen
import com.dmonly.app.ui.screens.DigestScreen
import com.dmonly.app.ui.screens.OnboardingScreen
import com.dmonly.app.ui.screens.RulesScreen
import com.dmonly.app.ui.theme.DmOnlyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val container = (application as DmOnlyApp).container
        val initialMode = container.rulesPreferences.themeMode.value
        val systemDarkNow =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val initialDark = when (initialMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> systemDarkNow
        }
        applySystemBars(initialDark)
        super.onCreate(savedInstanceState)

        setContent {
            val themeMode by container.rulesPreferences.themeMode.collectAsStateWithLifecycle()
            val hapticsEnabled by container.rulesPreferences.hapticsEnabled.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            LaunchedEffect(useDark) {
                applySystemBars(useDark)
            }

            DmOnlyTheme(darkTheme = useDark, hapticsEnabled = hapticsEnabled) {
                DmBoxRoot(
                    container = container,
                    themeMode = themeMode,
                    hapticsEnabled = hapticsEnabled
                )
            }
        }
    }

    private fun applySystemBars(dark: Boolean) {
        val barStyle = if (dark) {
            SystemBarStyle.dark(Color.parseColor("#090B10"))
        } else {
            SystemBarStyle.light(
                Color.parseColor("#F4F6FA"),
                Color.parseColor("#F4F6FA")
            )
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }
}

@Composable
private fun DmBoxRoot(
    container: AppContainer,
    themeMode: ThemeMode,
    hapticsEnabled: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = rememberHapticController()

    val currentVersion = remember(context) { AppUpdater.getCurrentVersionName(context) }

    val firewallEnabled by container.rulesPreferences.firewallEnabled.collectAsStateWithLifecycle()
    val onboardingComplete by container.rulesPreferences.onboardingComplete.collectAsStateWithLifecycle()
    val igSilencedConfirmed by container.rulesPreferences.igSilencedConfirmed.collectAsStateWithLifecycle()
    val igObservedLoud by container.rulesPreferences.igChannelObservedLoud.collectAsStateWithLifecycle()
    val igObservedSilent by container.rulesPreferences.igChannelObservedSilent.collectAsStateWithLifecycle()
    val githubRepo by container.rulesPreferences.githubRepo.collectAsStateWithLifecycle()
    val rules by container.rulesPreferences.rules.collectAsStateWithLifecycle()

    val quarantineItems by container.quarantineRepository.quarantineItems.collectAsStateWithLifecycle()
    val todayStats by container.quarantineRepository.todayStats.collectAsStateWithLifecycle()
    val lastDismissed by container.quarantineRepository.lastDismissed.collectAsStateWithLifecycle()

    var showOnboarding by remember(onboardingComplete) { mutableStateOf(!onboardingComplete) }
    var selectedTab by remember { mutableStateOf(DmOnlyTab.DASHBOARD) }
    var testFeedback by remember { mutableStateOf<String?>(null) }
    var testShowInboxLink by remember { mutableStateOf(false) }
    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var updateFeedback by remember { mutableStateOf<String?>(null) }

    var healthState by remember {
        mutableStateOf(
            SystemHealthChecker.check(
                context = context,
                igSilencedConfirmed = igSilencedConfirmed,
                igChannelObservedLoud = igObservedLoud,
                igChannelObservedSilent = igObservedSilent
            )
        )
    }

    fun refreshHealth(celebrateIfNewlyReady: Boolean = false) {
        val previous = healthState
        val updated = SystemHealthChecker.check(
            context = context,
            igSilencedConfirmed = container.rulesPreferences.igSilencedConfirmed.value,
            igChannelObservedLoud = container.rulesPreferences.igChannelObservedLoud.value,
            igChannelObservedSilent = container.rulesPreferences.igChannelObservedSilent.value
        )
        healthState = updated
        if (celebrateIfNewlyReady && (
                (!previous.listenerGranted && updated.listenerGranted) ||
                    (!previous.batteryUnrestricted && updated.batteryUnrestricted)
                )
        ) {
            haptics.confirm()
        }
    }

    LaunchedEffect(igSilencedConfirmed, igObservedLoud, igObservedSilent) {
        refreshHealth(celebrateIfNewlyReady = false)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshHealth(celebrateIfNewlyReady = true)
                container.quarantineRepository.refreshAsync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) haptics.confirm() else haptics.reject()
        refreshHealth(celebrateIfNewlyReady = false)
    }

    val requestPostNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            SystemHealthChecker.openOwnNotificationSettings(context)
        }
    }

    val openListener: () -> Unit = {
        val opened = SystemHealthChecker.openNotificationListenerSettings(context)
        actionFeedback = if (opened) null else "Could not open Notification Access settings."
    }
    val openBattery: () -> Unit = {
        val opened = SystemHealthChecker.openBatteryOptimizationSettings(context)
        actionFeedback = if (opened) null else "Could not open Battery settings."
    }
    val openIgSettings: () -> Unit = {
        val opened = SystemHealthChecker.openInstagramNotificationSettings(context)
        actionFeedback = if (opened) null else "Instagram is not installed on this device."
    }
    val openInstagramApp: () -> Unit = {
        val opened = SystemHealthChecker.openInstagramApp(context)
        actionFeedback = if (opened) null else "Instagram is not installed on this device."
    }

    val saveGithubRepo: (String) -> Boolean = { raw ->
        val normalized = AppUpdater.normalizeRepoSlug(raw)
        if (normalized == null) {
            false
        } else {
            container.rulesPreferences.setGithubRepo(normalized)
            updateFeedback = null
            true
        }
    }

    val openReleases: (String) -> Unit = { raw ->
        val opened = AppUpdater.openReleasesPage(context, raw)
        if (opened) {
            updateFeedback = null
        } else {
            haptics.reject()
            updateFeedback = "Could not open GitHub Releases in browser."
        }
    }

    val colors = DmOnlyTheme.colors

    if (showOnboarding) {
        OnboardingScreen(
            health = healthState,
            feedbackMessage = actionFeedback,
            onOpenListenerSettings = openListener,
            onOpenBatterySettings = openBattery,
            onOpenIgNotificationSettings = openIgSettings,
            onToggleIgSilencedConfirmed = { container.rulesPreferences.setIgSilencedConfirmed(it) },
            onRequestPostNotifications = requestPostNotifications,
            onFinish = {
                container.rulesPreferences.setOnboardingComplete(true)
                showOnboarding = false
                actionFeedback = null
            }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    DmOnlyTab.DASHBOARD -> DashboardScreen(
                        firewallEnabled = firewallEnabled,
                        stats = todayStats,
                        health = healthState,
                        themeMode = themeMode,
                        hapticsEnabled = hapticsEnabled,
                        testFeedback = testFeedback,
                        testShowInboxLink = testShowInboxLink,
                        onToggleFirewall = { container.rulesPreferences.setFirewallEnabled(it) },
                        onToggleTheme = {
                            val next = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                            container.rulesPreferences.setThemeMode(next)
                        },
                        onToggleHaptics = {
                            val next = !hapticsEnabled
                            container.rulesPreferences.setHapticsEnabled(next)
                        },
                        onFixListener = openListener,
                        onFixBattery = openBattery,
                        onFixIgSilenced = {
                            if (!healthState.igInstalled) {
                                actionFeedback = "Instagram is not installed."
                                showOnboarding = true
                            } else {
                                openIgSettings()
                            }
                        },
                        onRequestPostNotifications = requestPostNotifications,
                        onOpenSetupGuide = { showOnboarding = true },
                        onSendTest = { scenario ->
                            val result = container.simulator.run(scenario)
                            testFeedback = result.summary
                            testShowInboxLink = result.quarantinedCount > 0
                            if (result.deliveredCount > 0 || result.quarantinedCount > 0) {
                                haptics.confirm()
                            } else {
                                haptics.reject()
                            }
                        },
                        onOpenInbox = { selectedTab = DmOnlyTab.DIGEST }
                    )

                    DmOnlyTab.RULES -> RulesScreen(
                        rules = rules,
                        hapticsEnabled = hapticsEnabled,
                        currentVersion = currentVersion,
                        githubRepo = githubRepo,
                        updateFeedback = updateFeedback,
                        onApplyPreset = { container.rulesPreferences.applyPreset(it) },
                        onToggleHaptics = { container.rulesPreferences.setHapticsEnabled(it) },
                        onSaveGithubRepo = saveGithubRepo,
                        onOpenReleases = openReleases,
                        onUpdateRules = { transform -> container.rulesPreferences.updateRules(transform) },
                        onAddVip = { container.rulesPreferences.addVip(it) },
                        onRemoveVip = { container.rulesPreferences.removeVip(it) },
                        onAddAllowKeyword = { container.rulesPreferences.addAllowKeyword(it) },
                        onRemoveAllowKeyword = { container.rulesPreferences.removeAllowKeyword(it) },
                        onAddQuarantineKeyword = { container.rulesPreferences.addQuarantineKeyword(it) },
                        onRemoveQuarantineKeyword = { container.rulesPreferences.removeQuarantineKeyword(it) }
                    )

                    DmOnlyTab.DIGEST -> DigestScreen(
                        items = quarantineItems,
                        lastDismissed = lastDismissed,
                        onDismissItem = { container.quarantineRepository.dismissItem(it) },
                        onUndoDismiss = { container.quarantineRepository.undoLastDismiss() },
                        onExpireUndo = { container.quarantineRepository.clearUndoBanner() },
                        onClearAll = { container.quarantineRepository.clearAll() },
                        onOpenInstagram = openInstagramApp,
                        onSendTestReel = {
                            container.simulator.run(TestScenario.REEL)
                            haptics.confirm()
                        },
                        feedbackMessage = actionFeedback
                    )
                }
            }

            BottomDock(
                selectedTab = selectedTab,
                quarantineCount = quarantineItems.size,
                onSelectTab = {
                    actionFeedback = null
                    updateFeedback = null
                    selectedTab = it
                }
            )
        }
    }
}
