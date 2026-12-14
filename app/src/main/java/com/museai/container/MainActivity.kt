package com.museai.container

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.museai.container.ui.AccountFilter
import com.museai.container.ui.AccountStatus
import com.museai.container.ui.AccountSwitcherScreen
import com.museai.container.ui.AddAccountSheet
import com.museai.container.ui.CardSoundEffects
import com.museai.container.ui.DailyActivityPoint
import com.museai.container.ui.GroupRoomPage
import com.museai.container.ui.HomeTab
import com.museai.container.ui.HomeTelemetry
import com.museai.container.ui.MuseAccount
import com.museai.container.ui.MuseUsageQuota
import com.museai.container.ui.MuseVaultTheme
import com.museai.container.ui.musePalette
import com.museai.container.ui.WebViewWorkspaceScreen
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var accountRepository: AccountRepository
    private lateinit var telemetryCollector: TelemetryCollector
    private lateinit var backgroundWebViewHost: FrameLayout
    private lateinit var groupRoom: GroupRoom
    private val webViewManager = MuseWebViewManager()

    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingAvatarAccountId: String? = null

    private val avatarPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val targetId = pendingAvatarAccountId
        pendingAvatarAccountId = null
        if (targetId == null || uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                accountRepository.saveAvatarImage(targetId, uri)
            }
            if (savedPath != null) {
                updateAccountField(targetId) { it.copy(avatarPath = savedPath) }
                Toast.makeText(this@MainActivity, "Avatar diperbarui", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@MainActivity, "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private val updatePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (downloadedUpdate != null && packageManager.canRequestPackageInstalls()) {
            requestUpdateInstallation(offerPermission = false)
        } else if (downloadedUpdate != null) {
            inlineUpdateState = InlineUpdateState.PermissionNeeded
        }
    }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@registerForActivityResult

        val data = result.data
        val uris = parseFileChooserResult(result.resultCode, data)
        callback.onReceiveValue(uris)
    }

    private var accounts by mutableStateOf<List<MuseAccount>>(emptyList())
    private var selectedHomeTab by mutableStateOf(HomeTab.ACCOUNTS)
    private var selectedFilter by mutableStateOf(AccountFilter.ALL)
    private var activeAccountId by mutableStateOf<String?>(null)
    private var showAddSheet by mutableStateOf(false)
    private var telemetry by mutableStateOf(HomeTelemetry())
    private var dailyActivity by mutableStateOf<List<DailyActivityPoint>>(emptyList())
    private var cookieAccountIds by mutableStateOf<Set<String>>(emptySet())
    private var warmAccountIds by mutableStateOf<Set<String>>(emptySet())
    private var webViewRenderEpoch by mutableIntStateOf(0)
    private var sessionStartElapsedMs: Long = 0L
    private var lastHomeBackPressedMs: Long = 0L
    private lateinit var spaceWebViewBridge: SpaceWebViewBridge

    private var installedVersion by mutableStateOf(BuildConfig.VERSION_NAME)
    private var availableUpdate by mutableStateOf<AppUpdateInfo?>(null)
    private var showUpdateDialog by mutableStateOf(false)
    private var inlineUpdateState by mutableStateOf<InlineUpdateState>(InlineUpdateState.Idle)
    private var updateDownloadJob: Job? = null
    private var downloadedUpdate: File? = null
    private var downloadedVersionCode: Int? = null
    private var isCheckingUpdate by mutableStateOf(false)
    private var updateStatusMessage by mutableStateOf<String?>(null)
    private var darkModeEnabled by mutableStateOf(false)
    private var cardSoundEnabled by mutableStateOf(true)
    private var backgroundMonitorEnabled by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        val appPrefs = getSharedPreferences("muse_app_prefs", MODE_PRIVATE)
        darkModeEnabled = appPrefs.getBoolean("dark_mode", false)
        applyWindowTheme()
        super.onCreate(savedInstanceState)

        configureSystemBars(isHome = true)
        webViewManager.setDarkMode(darkModeEnabled)

        accountRepository = AccountRepository(this)
        telemetryCollector = TelemetryCollector(this)
        backgroundWebViewHost = object : FrameLayout(this) {
            override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean = false
        }.apply {
            isClickable = false
            isFocusable = false
            isFocusableInTouchMode = false
            descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
        }
        spaceWebViewBridge = SpaceWebViewBridge(this, ::prepareAccountWebViewForSpace)
        groupRoom = GroupRoom(
            scope = lifecycleScope,
            spaceClient = CloudflareSpaceClient(this),
            webBridge = spaceWebViewBridge
        )
        webViewManager.pinnedAccounts = { groupRoom.runningAccountIds + listOfNotNull(activeAccountId) }
        accounts = accountRepository.loadAccounts()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        installedVersion = GitHubUpdateManager.getInstalledVersionName(this)
        cardSoundEnabled = appPrefs.getBoolean("card_sound_enabled", true)
        backgroundMonitorEnabled = appPrefs.getBoolean("bg_monitor_enabled", true)
        CardSoundEffects.enabled = cardSoundEnabled
        MuseNotificationHelper.ensureChannels(this)
        requestNotificationPermissionIfNeeded()
        handleNotificationIntent(intent)
        checkForAppUpdate(manual = false)

        if (!webViewManager.isMultiProfileSupported) {
            Toast.makeText(
                this,
                "WebView perangkat tidak mendukung Multi-Profile terisolasi.",
                Toast.LENGTH_LONG
            ).show()
        }

        setContent {
            MuseVaultTheme(darkMode = darkModeEnabled) {
                val activeAccount = accounts.firstOrNull { it.id == activeAccountId }

                LaunchedEffect(groupRoom.runningAccountIds, activeAccountId, backgroundMonitorEnabled) {
                    if (!backgroundMonitorEnabled) {
                        webViewManager.pauseAllWebViews(groupRoom.runningAccountIds + listOfNotNull(activeAccountId))
                    }
                }

                LaunchedEffect(activeAccountId, selectedHomeTab) {
                    configureSystemBars(isHome = activeAccountId == null)
                    if (activeAccountId == null) {
                        val isTelemetryTab = selectedHomeTab == HomeTab.MONITOR
                        refreshTelemetry(probeNetwork = telemetry.museOnline == null, checkCookies = true)
                        if (selectedHomeTab == HomeTab.GROUP_ROOM) {
                            refreshGroupRoom()
                        }
                        if (isTelemetryTab) {
                            while (activeAccountId == null && selectedHomeTab == HomeTab.MONITOR) {
                                delay(5000L)
                                refreshTelemetry(probeNetwork = false, checkCookies = false)
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Keep active account views attached while the native group is visible.
                    AndroidView(
                        factory = { backgroundWebViewHost },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.01f)
                    )

                    if (activeAccount == null) {
                    BackHandler {
                        when {
                            showAddSheet -> showAddSheet = false
                            selectedHomeTab == HomeTab.GROUP_ROOM && groupRoom.replyingTo != null -> {
                                groupRoom.clearReplyTarget()
                            }
                            selectedHomeTab == HomeTab.GROUP_ROOM && groupRoom.activeMentionQuery() != null -> {
                                groupRoom.dismissMentionQuery()
                            }
                            selectedHomeTab != HomeTab.ACCOUNTS -> {
                                selectedHomeTab = HomeTab.ACCOUNTS
                            }
                            groupRoom.activeDispatchAccountIds.isNotEmpty() -> {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Berjalan di latar agar balasan Muse tetap masuk",
                                    Toast.LENGTH_SHORT
                                ).show()
                                moveTaskToBack(true)
                            }
                            else -> {
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastHomeBackPressedMs <= 2000L) {
                                    moveTaskToBack(true)
                                } else {
                                    lastHomeBackPressedMs = now
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Tekan kembali sekali lagi untuk keluar",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    }

                    AccountSwitcherScreen(
                        accounts = accounts,
                        groupRoomContent = {
                            GroupRoomPage(
                                room = groupRoom,
                                onAddAccount = { showAddSheet = true },
                                warmAccountIds = warmAccountIds,
                                onOpenAccount = ::openAccount,
                                onWakeAccount = ::warmGroupRoomAgent
                            )
                        },
                        selectedHomeTab = selectedHomeTab,
                        selectedFilter = selectedFilter,
                        telemetry = telemetry,
                        dailyActivity = dailyActivity,
                        warmAccountIds = warmAccountIds,
                        cookieAccountIds = cookieAccountIds,
                        onHomeTabSelected = { selectedHomeTab = it },
                        onFilterSelected = { selectedFilter = it },
                        onRefreshTelemetry = { refreshTelemetry(probeNetwork = true, checkCookies = true) },
                        onOpenAccount = { target -> openAccount(target) },
                        onAddAccountClick = { showAddSheet = true },
                        onRenameAccount = { target, newLabel -> renameAccount(target, newLabel) },
                        onPickAvatarPhoto = { target ->
                            pendingAvatarAccountId = target.id
                            avatarPickerLauncher.launch("image/*")
                        },
                        onUpdateAvatarStyle = { target, accentId, iconId, clearPhoto ->
                            if (clearPhoto) {
                                accountRepository.deleteAvatarImage(target.avatarPath)
                            }
                            updateAccountField(target.id) {
                                it.copy(
                                    accentId = accentId,
                                    avatarIconId = iconId,
                                    avatarPath = if (clearPhoto) null else it.avatarPath
                                )
                            }
                        },
                        onResetSession = { target -> resetAccountSession(target) },
                        onDeleteAccount = { target -> deleteAccount(target) },
                        onCloseWarmTab = { target -> closeWarmTab(target) },
                        onCloseAllWarmTabs = { closeAllWarmTabs() },
                        onSyncAccountQuota = { target ->
                            val synced = webViewManager.syncAccountUsageById(target.id)
                            if (!synced) {
                                openAccount(target)
                            }
                        },
                        installedVersion = installedVersion,
                        availableUpdate = availableUpdate,
                        showUpdateDialog = showUpdateDialog,
                        inlineUpdateState = inlineUpdateState,
                        isCheckingUpdate = isCheckingUpdate,
                        updateStatusMessage = updateStatusMessage,
                        darkModeEnabled = darkModeEnabled,
                        cardSoundEnabled = cardSoundEnabled,
                        backgroundMonitorEnabled = backgroundMonitorEnabled,
                        onCheckUpdateClick = { checkForAppUpdate(manual = true) },
                        onOpenUpdateDialog = { showUpdateDialog = true },
                        onDismissUpdateDialog = { showUpdateDialog = false },
                        onDownloadUpdate = ::startInlineUpdate,
                        onCancelUpdateDownload = { updateDownloadJob?.cancel() },
                        onToggleDarkMode = { enabled ->
                            darkModeEnabled = enabled
                            appPrefs.edit().putBoolean("dark_mode", enabled).apply()
                            applyWindowTheme()
                            configureSystemBars(isHome = activeAccountId == null)
                            webViewManager.setDarkMode(enabled)
                        },
                        onToggleCardSound = { enabled ->
                            cardSoundEnabled = enabled
                            CardSoundEffects.enabled = enabled
                            getSharedPreferences("muse_app_prefs", MODE_PRIVATE)
                                .edit().putBoolean("card_sound_enabled", enabled).apply()
                        },
                        onToggleBackgroundMonitor = { enabled ->
                            backgroundMonitorEnabled = enabled
                            getSharedPreferences("muse_app_prefs", MODE_PRIVATE)
                                .edit().putBoolean("bg_monitor_enabled", enabled).apply()
                            if (!enabled) {
                                webViewManager.pauseAllWebViews(groupRoom.runningAccountIds + listOfNotNull(activeAccountId))
                            } else {
                                webViewManager.resumeAllWarmWebViews()
                            }
                        }
                    )

                    if (showAddSheet) {
                        AddAccountSheet(
                            suggestedLabel = accountRepository.nextSuggestedLabel(accounts),
                            onDismiss = { showAddSheet = false },
                            onCreateAndOpen = { label, accentId, iconId ->
                                showAddSheet = false
                                createAndOpenAccount(label, accentId, iconId)
                            }
                        )
                    }
                } else {
                    WebViewWorkspaceScreen(
                        activeAccount = activeAccount,
                        allAccounts = accounts,
                        renderEpoch = webViewRenderEpoch,
                        webViewFactory = { context, account, onProgressChanged ->
                            webViewManager.setAccountEventCallbacks(
                                accountId = account.id,
                                onIdentityDetected = { name ->
                                    updateAccountField(account.id) { it.copy(detectedName = name) }
                                },
                                onSessionStatus = { vmState, vmName, expired ->
                                    updateAccountField(account.id) {
                                        it.copy(
                                            vmState = vmState ?: it.vmState,
                                            vmName = vmName ?: it.vmName,
                                            sessionExpired = expired
                                        )
                                    }
                                },
                                onIncomingMessage = { _ ->
                                    val isForegroundAccount = activeAccountId == account.id
                                    if (!isForegroundAccount && !groupRoom.isDispatchingAccount(account.id)) {
                                        // Show in-app message icon badge only (no OS status-bar notification)
                                        updateAccountField(account.id) { it.copy(unreadCount = it.unreadCount + 1) }
                                    }
                                },
                                onApprovalsUpdated = { count ->
                                    updateAccountField(account.id) { it.copy(pendingApprovalsCount = count) }
                                },
                                onScheduledTasksUpdated = { tasks ->
                                    updateAccountField(account.id) { it.copy(scheduledTasks = tasks) }
                                }
                            )
                            webViewManager.getOrCreateWebView(
                                context = context,
                                account = account,
                                onProgressChanged = onProgressChanged,
                                onUsageCaptured = { captured, isManual ->
                                    handleUsageCaptured(account.id, captured, showToast = isManual)
                                },
                                onUsageSyncFailed = {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Pastikan akun sudah login di muse.ai untuk sync kuota.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onRendererGone = {
                                    warmAccountIds = webViewManager.warmAccountIds
                                    if (activeAccountId == account.id) {
                                        webViewRenderEpoch++
                                    }
                                },
                                onShowFileChooser = ::launchFileChooser
                            ).also {
                                warmAccountIds = webViewManager.warmAccountIds
                            }
                        },
                        onBackToAccounts = { returnToHome() },
                        onSwitchAccount = { nextAccount -> openAccount(nextAccount) },
                        onSyncUsage = { webView ->
                            webViewManager.scanUsageNow(webView)
                        },
                        onWebAction = { testId ->
                            webViewManager.triggerWebAction(activeAccount.id, testId)
                        },
                        onWebViewDetached = { detachedAccountId ->
                            if (backgroundMonitorEnabled) {
                                webViewManager.attachToBackgroundHost(detachedAccountId, backgroundWebViewHost)
                            } else {
                                webViewManager.pauseAllWebViews(groupRoom.runningAccountIds + listOfNotNull(activeAccountId))
                            }
                        }
                    )
                }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val currentId = activeAccountId
        if (backgroundMonitorEnabled) webViewManager.resumeAllWarmWebViews()
        groupRoom.runningAccountIds.forEach(webViewManager::resumeActiveWebView)
        if (currentId != null) {
            if (sessionStartElapsedMs == 0L) {
                sessionStartElapsedMs = SystemClock.elapsedRealtime()
            }
            webViewManager.resumeActiveWebView(currentId)
        } else {
            refreshTelemetry(probeNetwork = false, checkCookies = true)
        }
    }

    override fun onPause() {
        flushActiveSessionDuration()
        webViewManager.flushAllCookies()
        // Keep active Muse Space dispatch WebViews running across brief minimizes
        webViewManager.pauseAllWebViews(exceptIds = groupRoom.runningAccountIds)
        super.onPause()
    }

    private fun refreshGroupRoom() {
        val cookies = webViewManager.accountsWithCookies(accounts.map { it.id })
        cookieAccountIds = cookies
        groupRoom.syncAccounts(accounts, cookies)
    }

    private fun warmGroupRoomAgent(account: MuseAccount) {
        val member = groupRoom.members.firstOrNull { it.account.id == account.id } ?: return
        if (!member.hasSavedCookie || !backgroundMonitorEnabled || groupRoom.activeDispatchAccountIds.isNotEmpty()) return
        lifecycleScope.launch {
            spaceWebViewBridge.warmAccount(member)
            warmAccountIds = webViewManager.warmAccountIds
        }
    }

    private fun prepareAccountWebViewForSpace(account: MuseAccount): android.webkit.WebView? {
        if (!webViewManager.isMultiProfileSupported || activeAccountId == account.id ||
            accounts.none { it.id == account.id }) return null
        webViewManager.setAccountEventCallbacks(
            accountId = account.id,
            onIdentityDetected = { name ->
                updateAccountField(account.id) { it.copy(detectedName = name) }
            },
            onSessionStatus = { vmState, vmName, expired ->
                updateAccountField(account.id) {
                    it.copy(
                        vmState = vmState ?: it.vmState,
                        vmName = vmName ?: it.vmName,
                        sessionExpired = expired
                    )
                }
            },
            onIncomingMessage = { _ ->
                if (activeAccountId != account.id && !groupRoom.isDispatchingAccount(account.id)) {
                    updateAccountField(account.id) { it.copy(unreadCount = it.unreadCount + 1) }
                }
            },
            onApprovalsUpdated = { count ->
                updateAccountField(account.id) { it.copy(pendingApprovalsCount = count) }
            },
            onScheduledTasksUpdated = { tasks ->
                updateAccountField(account.id) { it.copy(scheduledTasks = tasks) }
            }
        )

        val webView = webViewManager.getOrCreateWebView(
            context = this,
            account = account,
            onProgressChanged = {},
            onUsageCaptured = { captured, isManual ->
                handleUsageCaptured(account.id, captured, showToast = isManual)
            },
            onUsageSyncFailed = {},
            onRendererGone = {
                warmAccountIds = webViewManager.warmAccountIds
            },
            onShowFileChooser = ::launchFileChooser,
            forBackground = activeAccountId != account.id
        )
        warmAccountIds = webViewManager.warmAccountIds

        if (activeAccountId != account.id) {
            webViewManager.attachToBackgroundHost(account.id, backgroundWebViewHost)
        }
        webView.resumeTimers()
        webView.onResume()
        if (!MuseWebViewManager.isMuseUrl(webView.url)) {
            webView.loadUrl(MuseAccount.MUSE_BASE_URL)
        }
        return webView
    }

    private fun refreshTelemetry(probeNetwork: Boolean, checkCookies: Boolean = true) {
        lifecycleScope.launch {
            warmAccountIds = webViewManager.warmAccountIds
            val detectedCookies = if (checkCookies) {
                webViewManager.accountsWithCookies(accounts.map { it.id }).also {
                    cookieAccountIds = it
                }
            } else {
                cookieAccountIds
            }
            groupRoom.syncAccounts(accounts, detectedCookies)
            if (checkCookies) {
                dailyActivity = accountRepository.loadRecentDailyActivity()
            }

            val snapshot = withContext(Dispatchers.IO) {
                telemetryCollector.collectLocalSnapshot(
                    multiProfileSupported = webViewManager.isMultiProfileSupported,
                    warmWebViewCount = webViewManager.warmCount,
                    cookieProfileCount = detectedCookies.size,
                    previous = telemetry
                )
            }
            telemetry = if (probeNetwork) snapshot.copy(isProbing = true) else snapshot

            if (probeNetwork) {
                telemetry = telemetryCollector.probeMuseEndpoint(telemetry)
            }
        }
    }

    private fun applyWindowTheme() {
        setTheme(if (darkModeEnabled) R.style.Theme_MuseMulti_Dark else R.style.Theme_MuseMulti)
    }

    @Suppress("DEPRECATION")
    private fun configureSystemBars(isHome: Boolean) {
        val palette = musePalette(darkModeEnabled)
        val useDarkIcons = isHome && !darkModeEnabled
        window.statusBarColor = (if (isHome) palette.CanvasBg else palette.ObsidianBg).toArgb()
        window.navigationBarColor = (if (isHome) palette.NavBarBg else palette.ObsidianBg).toArgb()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = useDarkIcons
            isAppearanceLightNavigationBars = useDarkIcons
        }
    }

    private fun returnToHome() {
        val leavingId = activeAccountId
        flushActiveSessionDuration()
        webViewManager.flushAllCookies()
        if (leavingId != null) {
            updateAccountField(leavingId) { if (it.unreadCount > 0) it.copy(unreadCount = 0) else it }
        }
        // Keep warm WebViews running while inside the app so incoming messages trigger in-app badges
        activeAccountId = null
        refreshTelemetry(probeNetwork = true, checkCookies = true)
    }

    private fun flushActiveSessionDuration() {
        val currentId = activeAccountId ?: return
        if (sessionStartElapsedMs <= 0L) return

        val elapsedSeconds = ((SystemClock.elapsedRealtime() - sessionStartElapsedMs) / 1000L)
            .coerceAtLeast(0L)
        sessionStartElapsedMs = 0L
        if (elapsedSeconds == 0L) return

        val updated = accounts.map { item ->
            if (item.id == currentId) {
                item.copy(totalSessionSeconds = item.totalSessionSeconds + elapsedSeconds)
            } else {
                item
            }
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    private fun openAccount(account: MuseAccount) {
        if (groupRoom.isDispatchingAccount(account.id)) {
            Toast.makeText(this, "Akun ini sedang dipakai oleh grup.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!webViewManager.isMultiProfileSupported &&
            (accounts.size > 1 || accounts.firstOrNull()?.id != account.id)) {
            Toast.makeText(this, "Perbarui Android System WebView untuk memakai profil terisolasi.", Toast.LENGTH_LONG).show()
            return
        }
        if (activeAccountId != null && activeAccountId != account.id) {
            flushActiveSessionDuration()
        }

        val nowMs = System.currentTimeMillis()
        val updated = accounts.map { item ->
            if (item.id == account.id) {
                item.copy(
                    status = AccountStatus.ACTIVE,
                    lastOpenedText = accountRepository.formatOpenedTimestamp(),
                    openCount = item.openCount + 1,
                    lastOpenedEpochMs = nowMs,
                    unreadCount = 0
                )
            } else {
                item
            }
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
        accountRepository.recordDailyOpen()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        sessionStartElapsedMs = SystemClock.elapsedRealtime()
        activeAccountId = account.id
        webViewManager.setAccountBackgroundState(account.id, inBackground = false)
    }

    private fun createAndOpenAccount(label: String, accentId: String, avatarIconId: String) {
        if (!webViewManager.isMultiProfileSupported && accounts.isNotEmpty()) {
            Toast.makeText(this, "Perbarui Android System WebView untuk menambah akun terisolasi.", Toast.LENGTH_LONG).show()
            return
        }
        val nowMs = System.currentTimeMillis()
        val newAccount = MuseAccount(
            id = accountRepository.newProfileId(),
            label = label,
            status = AccountStatus.ACTIVE,
            accentId = accentId,
            avatarIconId = avatarIconId,
            lastOpenedText = accountRepository.formatOpenedTimestamp(),
            openCount = 1,
            lastOpenedEpochMs = nowMs
        )
        val updated = accounts + newAccount
        accounts = updated
        accountRepository.saveAccounts(updated)
        accountRepository.recordDailyOpen()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        sessionStartElapsedMs = SystemClock.elapsedRealtime()
        activeAccountId = newAccount.id
    }

    private fun renameAccount(account: MuseAccount, newLabel: String) {
        val updated = accounts.map { item ->
            if (item.id == account.id) item.copy(label = newLabel) else item
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    private fun resetAccountSession(account: MuseAccount) {
        groupRoom.invalidate(account.id)
        if (activeAccountId == account.id) {
            flushActiveSessionDuration()
            activeAccountId = null
        }
        webViewManager.clearSavedUrl(this, account.id)
        webViewManager.resetOrDeleteProfile(account.id)
        warmAccountIds = webViewManager.warmAccountIds
        val updated = accounts.map { item ->
            if (item.id == account.id) {
                item.copy(
                    status = AccountStatus.NEW,
                    lastOpenedText = "Sesi direset",
                    usageQuota = null
                )
            } else {
                item
            }
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
        refreshTelemetry(probeNetwork = false, checkCookies = true)
    }

    private fun handleUsageCaptured(
        accountId: String,
        captured: MuseUsageQuota,
        showToast: Boolean
    ) {
        val target = accounts.firstOrNull { it.id == accountId } ?: return
        val normalized = captured.copy(syncedAtText = accountRepository.formatSyncTimestamp())
        val previous = target.usageQuota
        val valuesChanged = previous == null ||
            previous.planName != normalized.planName ||
            previous.weeklyUsedPercent != normalized.weeklyUsedPercent ||
            previous.weeklyResetText != normalized.weeklyResetText ||
            previous.additionalUsedPercent != normalized.additionalUsedPercent ||
            previous.additionalLeftText != normalized.additionalLeftText ||
            previous.additionalPermanent != normalized.additionalPermanent

        val updated = accounts.map { item ->
            if (item.id == accountId) item.copy(usageQuota = normalized) else item
        }
        accounts = updated
        accountRepository.saveAccounts(updated)

        if (showToast) {
            val parts = buildList {
                normalized.weeklyUsedPercent?.let { add("Weekly $it%") }
                normalized.additionalUsedPercent?.let { add("Extra $it%") }
            }.joinToString(" • ")
            val suffix = if (parts.isNotEmpty()) ": $parts" else ""
            Toast.makeText(
                this,
                "Kuota ${target.label} tersimpan$suffix",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun deleteAccount(account: MuseAccount) {
        groupRoom.invalidate(account.id)
        if (activeAccountId == account.id) {
            sessionStartElapsedMs = 0L
            activeAccountId = null
        }
        accountRepository.deleteAvatarImage(account.avatarPath)
        webViewManager.clearSavedUrl(this, account.id)
        webViewManager.resetOrDeleteProfile(account.id)
        warmAccountIds = webViewManager.warmAccountIds
        val updated = accounts.filterNot { it.id == account.id }
        accounts = updated
        accountRepository.saveAccounts(updated)
        refreshTelemetry(probeNetwork = false, checkCookies = true)
    }

    private fun closeWarmTab(account: MuseAccount) {
        if (groupRoom.isDispatchingAccount(account.id)) {
            Toast.makeText(this, "Tunggu balasan akun ini atau batalkan giliran grup.", Toast.LENGTH_SHORT).show()
            return
        }
        webViewManager.destroyWebView(account.id, clearCache = false)
        warmAccountIds = webViewManager.warmAccountIds
        refreshTelemetry(probeNetwork = false, checkCookies = false)
    }

    private fun closeAllWarmTabs() {
        webViewManager.destroyIdleTabs()
        warmAccountIds = webViewManager.warmAccountIds
        refreshTelemetry(probeNetwork = false, checkCookies = false)
    }

    private fun launchFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams
    ): Boolean {
        pendingFileCallback?.onReceiveValue(null)
        pendingFileCallback = filePathCallback

        val intent = runCatching {
            fileChooserParams.createIntent().apply {
                if (fileChooserParams.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            }
        }.getOrElse {
            pendingFileCallback = null
            filePathCallback.onReceiveValue(null)
            return false
        }

        return runCatching {
            fileChooserLauncher.launch(intent)
            true
        }.getOrElse {
            pendingFileCallback = null
            filePathCallback.onReceiveValue(null)
            false
        }
    }

    private fun parseFileChooserResult(resultCode: Int, data: Intent?): Array<Uri>? {
        if (resultCode != Activity.RESULT_OK || data == null) return null

        val clipData = data.clipData
        if (clipData != null && clipData.itemCount > 0) {
            return Array(clipData.itemCount) { index ->
                clipData.getItemAt(index).uri
            }
        }
        return WebChromeClient.FileChooserParams.parseResult(resultCode, data)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val targetAccountId = intent?.getStringExtra(MuseNotificationHelper.EXTRA_ACCOUNT_ID) ?: return
        val target = accounts.firstOrNull { it.id == targetAccountId } ?: return
        openAccount(target)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun checkForAppUpdate(manual: Boolean) {
        if (isCheckingUpdate || updateDownloadJob?.isActive == true) return
        isCheckingUpdate = true
        if (manual) {
            updateStatusMessage = "Memeriksa rilis terbaru di GitHub..."
        }
        lifecycleScope.launch {
            when (val result = GitHubUpdateManager.checkForUpdate(installedVersion, BuildConfig.VERSION_CODE)) {
                is UpdateCheckResult.Available -> {
                    if (availableUpdate?.versionCode != result.info.versionCode) {
                        downloadedUpdate?.delete()
                        downloadedUpdate = null
                        downloadedVersionCode = null
                        inlineUpdateState = InlineUpdateState.Idle
                    }
                    availableUpdate = result.info
                    updateStatusMessage = "Update v${result.info.latestVersion} tersedia"
                    if (manual) {
                        showUpdateDialog = true
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    availableUpdate = null
                    updateStatusMessage = "Sudah versi terbaru (v${result.currentVersion})"
                    if (manual) {
                        Toast.makeText(
                            this@MainActivity,
                            getString(R.string.app_up_to_date, getString(R.string.app_name), result.currentVersion),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                UpdateCheckResult.NoRelease -> {
                    availableUpdate = null
                    updateStatusMessage = "Belum ada rilis resmi di GitHub."
                }
                is UpdateCheckResult.Error -> {
                    if (manual) {
                        updateStatusMessage = result.message
                        Toast.makeText(this@MainActivity, result.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            isCheckingUpdate = false
        }
    }

    private fun startInlineUpdate() {
        val info = availableUpdate ?: return
        showUpdateDialog = true
        if (updateDownloadJob?.isActive == true) return
        if (downloadedVersionCode == info.versionCode && downloadedUpdate?.isFile == true) {
            requestUpdateInstallation(offerPermission = true)
            return
        }
        inlineUpdateState = InlineUpdateState.Downloading(0)
        updateDownloadJob = lifecycleScope.launch {
            try {
                downloadedUpdate = InlineUpdateInstaller.download(
                    applicationContext,
                    info,
                    onProgress = { percent -> withContext(Dispatchers.Main.immediate) {
                        inlineUpdateState = InlineUpdateState.Downloading(percent)
                    } },
                    onChecking = { withContext(Dispatchers.Main.immediate) {
                        inlineUpdateState = InlineUpdateState.Checking
                    } }
                )
                downloadedVersionCode = info.versionCode
                inlineUpdateState = InlineUpdateState.Ready
                requestUpdateInstallation(offerPermission = false)
            } catch (cancelled: CancellationException) {
                inlineUpdateState = InlineUpdateState.Idle
                throw cancelled
            } catch (error: Exception) {
                inlineUpdateState = InlineUpdateState.Failed(
                    if (error is java.io.IOException) "Unduhan terputus. Periksa koneksi lalu coba lagi."
                    else error.message ?: "Update belum bisa diunduh. Coba lagi."
                )
            }
        }
    }

    private fun requestUpdateInstallation(offerPermission: Boolean) {
        val apk = downloadedUpdate?.takeIf { it.isFile } ?: return
        if (!packageManager.canRequestPackageInstalls()) {
            inlineUpdateState = InlineUpdateState.PermissionNeeded
            if (offerPermission) {
                runCatching {
                    updatePermissionLauncher.launch(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
                    )
                }.onFailure {
                    inlineUpdateState = InlineUpdateState.Failed("Buka Pengaturan Android dan izinkan pemasangan dari NexMuse.")
                }
            }
            return
        }
        runCatching { startActivity(InlineUpdateInstaller.installerIntent(this, apk)) }
            .onSuccess { inlineUpdateState = InlineUpdateState.InstallerOpened }
            .onFailure { inlineUpdateState = InlineUpdateState.Failed("Installer Android tidak dapat dibuka.") }
    }

    private fun updateAccountField(accountId: String, transform: (MuseAccount) -> MuseAccount) {
        val updated = accounts.map { if (it.id == accountId) transform(it) else it }
        if (updated == accounts) return
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    override fun onDestroy() {
        flushActiveSessionDuration()
        pendingFileCallback?.onReceiveValue(null)
        pendingFileCallback = null
        groupRoom.cancelDispatch()
        webViewManager.flushAllCookies()
        webViewManager.destroyAll()
        super.onDestroy()
    }
}
