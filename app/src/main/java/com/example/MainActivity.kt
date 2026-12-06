package com.example

import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.components.qiloIsPortraitLayout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.remote.SupabaseManager
import com.example.data.repository.PosRepository
import com.example.ui.screens.AccountSelectionScreen
import com.example.ui.screens.AppUpdatePromptOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BahanScreen
import com.example.ui.screens.BerandaScreen
import com.example.ui.screens.HistoriScreen
import com.example.ui.screens.KasirScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.screens.PengaturanScreen
import com.example.ui.screens.ResetNewPasswordDialog
import com.example.ui.screens.SwitchModeDialog
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.AppAccentTheme
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BorderLight
import com.example.ui.components.NetworkCloudSyncButton
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintIndicator
import com.example.ui.theme.TerracottaRed
import com.example.ui.viewmodel.BahanViewModel
import com.example.ui.viewmodel.BerandaViewModel
import com.example.ui.viewmodel.HistoriViewModel
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.LaporanMainTab
import com.example.ui.viewmodel.MenuViewModel
import com.example.ui.viewmodel.PengaturanPage
import com.example.ui.viewmodel.PengaturanViewModel
import com.example.ui.viewmodel.PeriodeFilter
import com.example.ui.viewmodel.PosViewModelFactory
import com.example.util.AppUpdateCoordinator
import com.example.util.DeviceIdentityManager
import com.example.util.NetworkConnectivityObserver
import com.example.util.QiloImageCache
import com.example.util.StartupCrashLogger
import com.example.util.rememberCachedResourcePainter
import com.example.util.rememberIsOnline
import java.util.UUID

enum class PosNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    BERANDA("Beranda", Icons.Filled.Home, Icons.Outlined.Home),
    HISTORI("Laporan", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    KASIR("Kasir", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart),
    MENU("Menu", Icons.Filled.Coffee, Icons.Outlined.Coffee),
    STOK("Stok", Icons.Filled.Inventory2, Icons.Outlined.Inventory2)
}

class MainActivity : FragmentActivity() {

    private var wasInBackground = false
    private lateinit var repository: PosRepository
    private val activityJob = SupervisorJob()
    private val activityScope = CoroutineScope(activityJob + Dispatchers.Main.immediate)
    private var startupInitJob: Job? = null
    private var autoSyncObserverJob: Job? = null
    private var foregroundSyncJob: Job? = null

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        try {
            setIntent(intent)
            SupabaseManager.processDeepLinkIntent(intent, applicationContext)
        } catch (e: Exception) {
            StartupCrashLogger.logException(applicationContext, "OnNewIntent", e)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            QiloImageCache.trimHalf()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        QiloImageCache.clear()
    }

    override fun onStart() {
        super.onStart()
        if (wasInBackground) {
            wasInBackground = false
            try {
                AppUpdateCoordinator.checkOnAppOpen(force = false)
            } catch (e: Exception) {
                StartupCrashLogger.logException(applicationContext, "OnStartUpdateCheck", e)
            }
        }
        if (::repository.isInitialized && foregroundSyncJob?.isActive != true) {
            foregroundSyncJob = activityScope.launch(Dispatchers.IO) {
                val p = runCatching { repository.getPengaturanOnce() }.getOrNull() ?: return@launch
                if (p.userId.isNotBlank() && !p.userId.startsWith("local-skip")) {
                    runCatching {
                        repository.syncAuthEmailIfChanged(
                            context = applicationContext,
                            refreshFromServer = true
                        )
                    }
                    runCatching {
                        repository.flushPendingTransactionsIfEligible()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            AppUpdateCoordinator.resumePendingInstallIfReady(this)
        } catch (e: Exception) {
            StartupCrashLogger.logException(applicationContext, "OnResumeInstallCheck", e)
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            wasInBackground = true
        }
    }

    override fun onDestroy() {
        autoSyncObserverJob?.cancel()
        autoSyncObserverJob = null
        foregroundSyncJob?.cancel()
        foregroundSyncJob = null
        startupInitJob?.cancel()
        startupInitJob = null
        activityJob.cancel()
        SupabaseManager.stopStockRealtimeSubscription()
        NetworkConnectivityObserver.stop()
        if (isFinishing) {
            QiloImageCache.clear()
        }
        super.onDestroy()
    }

    private fun startStartupInitialization(runInitialUpdateCheck: Boolean) {
        if (startupInitJob?.isActive == true) return
        startupInitJob = activityScope.launch {
            launch(Dispatchers.IO) {
                try {
                    SupabaseManager.initializeAndRestoreSessionSafely(applicationContext)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    StartupCrashLogger.logException(applicationContext, "StartupSupabaseInit", e)
                }
            }
            if (runInitialUpdateCheck) {
                try {
                    AppUpdateCoordinator.checkOnAppOpen(force = true)
                } catch (e: Exception) {
                    StartupCrashLogger.logException(applicationContext, "StartupUpdateCheck", e)
                }
            }
        }
    }

    private fun startAutoSyncObserver() {
        if (autoSyncObserverJob?.isActive == true) return
        autoSyncObserverJob = activityScope.launch {
            var wasOffline = !NetworkConnectivityObserver.isOnlineFlow.value
            combine(
                NetworkConnectivityObserver.isOnlineFlow,
                repository.pengaturanToko
                    .map { pengaturan ->
                        val isCloudLinked = pengaturan.userId.isNotBlank() &&
                            !pengaturan.userId.startsWith("local-skip")
                        Triple(pengaturan.userId, pengaturan.autoSyncEnabled, isCloudLinked)
                    }
                    .distinctUntilChanged()
            ) { isOnline, (userId, autoSyncEnabled, isCloudLinked) ->
                Triple(isOnline, isCloudLinked && autoSyncEnabled, userId)
            }
                .distinctUntilChanged()
                .collect { (isOnline, shouldSync, userId) ->
                    if (!isOnline) {
                        wasOffline = true
                        SupabaseManager.stopStockRealtimeSubscription()
                    } else if (shouldSync) {
                        if (wasOffline) {
                            wasOffline = false
                            launch(Dispatchers.IO) {
                                runCatching {
                                    repository.flushPendingTransactionsIfEligible()
                                }
                            }
                        }
                        SupabaseManager.startStockRealtimeSubscription(repository, userId)
                    } else {
                        wasOffline = false
                        SupabaseManager.stopStockRealtimeSubscription()
                    }
                }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            StartupCrashLogger.install(applicationContext)
        } catch (_: Exception) {
        }
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            try {
                SupabaseManager.processDeepLinkIntent(intent, applicationContext)
            } catch (e: Exception) {
                StartupCrashLogger.logException(applicationContext, "OnCreateDeepLink", e)
            }
        }

        try {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            )
        } catch (e: Exception) {
            StartupCrashLogger.logException(applicationContext, "EnableEdgeToEdge", e)
        }

        val deviceId = try {
            DeviceIdentityManager.initialize(applicationContext)
            DeviceIdentityManager.getOrCreateDeviceId(applicationContext)
        } catch (e: Exception) {
            StartupCrashLogger.logException(applicationContext, "DeviceIdentityStartup", e)
            UUID.randomUUID().toString()
        }

        val database = try {
            AppDatabase.getDatabase(applicationContext)
        } catch (e: Exception) {
            StartupCrashLogger.logException(applicationContext, "DatabaseStartup", e)
            AppDatabase.getInstance(applicationContext)
        }

        repository = PosRepository(
            bahanBakuDao = database.bahanBakuDao(),
            menuDao = database.menuDao(),
            transaksiDao = database.transaksiDao(),
            kategoriDao = database.kategoriDao(),
            pengaturanDao = database.pengaturanDao(),
            karyawanDao = database.karyawanDao(),
            shiftDao = database.shiftDao(),
            resetAllDatabaseAction = { database.resetAndReseedDatabase() },
            clearForAccountSwitchAction = { database.clearForAccountSwitch() },
            deviceId = deviceId,
            connectivityCheck = { NetworkConnectivityObserver.isOnline(applicationContext) }
        )
        val factory = PosViewModelFactory(repository)

        NetworkConnectivityObserver.start(applicationContext)
        startStartupInitialization(runInitialUpdateCheck = savedInstanceState == null)
        startAutoSyncObserver()

        setContent {
            val context = LocalContext.current
            val pengaturanOrNull by repository.pengaturanToko.collectAsStateWithLifecycle(initialValue = null)
            val pengaturan = pengaturanOrNull ?: PengaturanToko()
            val activeKaryawanList by repository.activeKaryawan.collectAsStateWithLifecycle(initialValue = emptyList())
            val updateDialogState by AppUpdateCoordinator.state.collectAsStateWithLifecycle()
            val themeMode = AppThemeMode.fromCode(pengaturan.themeMode)
            val accentTheme = AppAccentTheme.fromCode(pengaturan.accentTheme)
            val isDark = when (themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            var showSplash by rememberSaveable { mutableStateOf(true) }
            var isSessionUnlocked by rememberSaveable { mutableStateOf(false) }
            var isBerandaStatusBarVisible by rememberSaveable { mutableStateOf(false) }
            val isAuthenticatedCloud = pengaturan.userId.isNotBlank()
            var didStartupCloudSync by rememberSaveable(pengaturan.userId) { mutableStateOf(false) }
            val isPasswordRecovery by SupabaseManager.isPasswordRecovery.collectAsStateWithLifecycle()
            val isVerifyingRecoveryLink by SupabaseManager.isVerifyingRecoveryLink.collectAsStateWithLifecycle()
            val passwordRecoveryError by SupabaseManager.passwordRecoveryError.collectAsStateWithLifecycle()
            val passwordRecoveryState by SupabaseManager.passwordRecoveryState.collectAsStateWithLifecycle()
            val emailChangeFeedback by SupabaseManager.emailChangeFeedback.collectAsStateWithLifecycle()
            val rootScope = rememberCoroutineScope()

            LaunchedEffect(emailChangeFeedback) {
                emailChangeFeedback?.let { feedback ->
                    Toast.makeText(context, feedback, Toast.LENGTH_LONG).show()
                    SupabaseManager.consumeEmailChangeFeedback()
                    launch(Dispatchers.IO) {
                        runCatching {
                            repository.syncAuthEmailIfChanged(context = context, refreshFromServer = true)
                        }
                    }
                }
            }

            LaunchedEffect(pengaturanOrNull != null, pengaturan.userId) {
                if (pengaturanOrNull != null && isAuthenticatedCloud && !pengaturan.userId.startsWith("local-skip")) {
                    launch(Dispatchers.IO) {
                        runCatching {
                            repository.syncAuthEmailIfChanged(context = context, refreshFromServer = true)
                        }
                    }
                }
            }

            LaunchedEffect(pengaturanOrNull != null, pengaturan.userId, pengaturan.autoSyncEnabled) {
                if (pengaturanOrNull != null && !didStartupCloudSync && isAuthenticatedCloud) {
                    didStartupCloudSync = true
                    try {
                        repository.syncOnAppOpenIfAuthenticated()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        StartupCrashLogger.logException(context, "StartupCloudSync", e)
                    }
                }
            }

            LaunchedEffect(Unit) {
                if (showSplash) {
                    delay(1000L)
                    showSplash = false
                }
            }

            LaunchedEffect(isPasswordRecovery, isVerifyingRecoveryLink, passwordRecoveryError) {
                if ((isPasswordRecovery || isVerifyingRecoveryLink || passwordRecoveryError != null) && showSplash) {
                    showSplash = false
                }
            }

            LaunchedEffect(pengaturanOrNull != null, pengaturan.hasOwnerPin()) {
                if (pengaturanOrNull != null && !pengaturan.hasOwnerPin()) {
                    isSessionUnlocked = true
                }
            }

            val effectivelyUnlocked = isSessionUnlocked || !pengaturan.hasOwnerPin()
            val hasRecoveryOverlay = isPasswordRecovery || isVerifyingRecoveryLink || passwordRecoveryError != null
            val useDarkBars = !showSplash && isAuthenticatedCloud && !hasRecoveryOverlay && effectivelyUnlocked && (isDark || isBerandaStatusBarVisible)
            LaunchedEffect(useDarkBars, isDark, showSplash, isSessionUnlocked, isAuthenticatedCloud, hasRecoveryOverlay, pengaturan.hasOwnerPin()) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkBars) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark && !showSplash && isAuthenticatedCloud && !hasRecoveryOverlay && effectivelyUnlocked) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (pengaturanOrNull != null && !isAuthenticatedCloud) {
                    KopiKasirTheme(
                        darkTheme = false,
                        accentTheme = accentTheme
                    ) {
                        AuthScreen(
                            onLoginSuccess = { uid, email, username ->
                                val syncRes = repository.completeCloudLogin(
                                    userId = uid,
                                    email = email,
                                    username = username
                                )
                                syncRes.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        "Login berhasil. Sinkronisasi awal tertunda: ${err.message ?: "Periksa koneksi"}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                isSessionUnlocked = true
                            },
                            onRegisterSuccess = { uid, email, namaToko, username ->
                                val syncRes = repository.completeCloudRegister(
                                    userId = uid,
                                    email = email,
                                    namaToko = namaToko,
                                    username = username
                                )
                                syncRes.onSuccess {
                                    Toast.makeText(
                                        context,
                                        "Akun toko '$namaToko' berhasil dibuat!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        "Akun toko '$namaToko' dibuat, namun sinkronisasi awal tertunda: ${err.message ?: "Periksa koneksi"}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                isSessionUnlocked = true
                            },
                            onSkipLogin = {
                                repository.skipLoginWithDefaultAccounts()
                                Toast.makeText(
                                    context,
                                    "Masuk sebagai admin (PIN: 000000) • Kasir Test (PIN: 000000)",
                                    Toast.LENGTH_SHORT
                                ).show()
                                isSessionUnlocked = true
                            }
                        )
                    }
                } else if (pengaturanOrNull != null && pengaturan.hasOwnerPin() && !isSessionUnlocked) {
                    KopiKasirTheme(
                        darkTheme = false,
                        accentTheme = accentTheme
                    ) {
                        AccountSelectionScreen(
                            pengaturan = pengaturan,
                            activeKaryawanList = activeKaryawanList,
                            onCreateOwnerPin = { newPin, namaToko, securityQuestion, securityAnswer ->
                                val created = repository.createOwnerPin(
                                    newPin = newPin,
                                    namaToko = namaToko,
                                    securityQuestion = securityQuestion,
                                    securityAnswer = securityAnswer
                                )
                                if (created) {
                                    isSessionUnlocked = true
                                }
                                created
                            },
                            onVerifyOwnerPin = { inputPin ->
                                val ok = repository.switchToOwner(inputPin)
                                if (ok) {
                                    isSessionUnlocked = true
                                }
                                ok
                            },
                            onVerifySecurityAnswer = { answer ->
                                repository.verifyOwnerSecurityAnswer(answer)
                            },
                            onResetOwnerPinWithAnswer = { answer, newPin ->
                                val ok = repository.resetOwnerPinWithSecurityAnswer(answer, newPin)
                                if (ok) {
                                    isSessionUnlocked = true
                                }
                                ok
                            },
                            onLoginOwnerBiometric = {
                                val ok = repository.switchToOwnerWithBiometric()
                                if (ok) {
                                    isSessionUnlocked = true
                                }
                                ok
                            },
                            onVerifyKaryawanPin = { karyawan, inputPin ->
                                val ok = repository.verifyAndSwitchToKaryawan(karyawan.id, inputPin)
                                if (ok) {
                                    isSessionUnlocked = true
                                }
                                ok
                            },
                            onSkipLogin = {
                                repository.skipLoginWithDefaultAccounts()
                                isSessionUnlocked = true
                            }
                        )
                    }
                } else if (pengaturanOrNull != null) {
                    KopiKasirTheme(
                        darkTheme = isDark,
                        accentTheme = accentTheme
                    ) {
                        androidx.compose.runtime.key(pengaturan.userId) {
                            KopiKasirPosApp(
                                factory = factory,
                                repository = repository,
                                onLockToAccountPicker = {
                                    isBerandaStatusBarVisible = false
                                    isSessionUnlocked = false
                                },
                                onCloudLoggedOut = {
                                    isBerandaStatusBarVisible = false
                                    isSessionUnlocked = false
                                },
                                onBerandaStatusBarActive = { active ->
                                    isBerandaStatusBarVisible = active
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = (showSplash || pengaturanOrNull == null) && !hasRecoveryOverlay,
                    exit = fadeOut(animationSpec = tween(durationMillis = 320))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = rememberCachedResourcePainter(resId = R.drawable.img_qilo_splash, maxDimensionPx = 1024),
                            contentDescription = "Logo Splash Qilo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .widthIn(max = 320.dp)
                        )
                    }
                }

                if (isVerifyingRecoveryLink && !isPasswordRecovery) {
                    KopiKasirTheme(
                        darkTheme = false,
                        accentTheme = accentTheme
                    ) {
                        AlertDialog(
                            onDismissRequest = {},
                            properties = QiloDialogProperties,
                            modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
                            containerColor = CanvasWhite,
                            title = {
                                Text(
                                    text = "Memverifikasi Tautan",
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark
                                )
                            },
                            text = {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = EmeraldPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "Memvalidasi tautan reset password dari email Anda...",
                                        color = InkMuted,
                                        fontSize = 13.sp
                                    )
                                }
                            },
                            confirmButton = {}
                        )
                    }
                }

                if (!isVerifyingRecoveryLink && !isPasswordRecovery && !passwordRecoveryError.isNullOrBlank()) {
                    KopiKasirTheme(
                        darkTheme = false,
                        accentTheme = accentTheme
                    ) {
                        AlertDialog(
                            onDismissRequest = { SupabaseManager.consumePasswordRecoveryError() },
                            properties = QiloDialogProperties,
                            modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
                            containerColor = CanvasWhite,
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = TerracottaRed
                                    )
                                    Text(
                                        text = "Tautan Reset Tidak Valid",
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark
                                    )
                                }
                            },
                            text = {
                                Text(
                                    text = passwordRecoveryError.orEmpty(),
                                    color = InkMuted,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        rootScope.launch {
                                            SupabaseManager.consumePasswordRecoveryError()
                                            if (isAuthenticatedCloud) {
                                                repository.logoutCloudAccount()
                                            }
                                            isSessionUnlocked = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("recovery_error_back_to_login_button")
                                ) {
                                    Text("Kembali ke Login", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { SupabaseManager.consumePasswordRecoveryError() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Tutup", color = InkMuted, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        )
                    }
                }

                if (isPasswordRecovery) {
                    KopiKasirTheme(
                        darkTheme = false,
                        accentTheme = accentTheme
                    ) {
                        ResetNewPasswordDialog(
                            recoveryState = passwordRecoveryState,
                            onSubmitNewPassword = { newPassword, onError ->
                                rootScope.launch {
                                    val sessionAuth = SupabaseManager.getCurrentSessionAuthData()
                                    val res = SupabaseManager.updateRecoveredPassword(newPassword, context)
                                    res.onSuccess {
                                        Toast.makeText(
                                            context,
                                            "Password berhasil diperbarui",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        if (sessionAuth != null &&
                                            sessionAuth.userId.isNotBlank() &&
                                            sessionAuth.email.isNotBlank()
                                        ) {
                                            if (!isAuthenticatedCloud || pengaturan.userId != sessionAuth.userId) {
                                                repository.completeCloudLogin(
                                                    userId = sessionAuth.userId,
                                                    email = sessionAuth.email,
                                                    username = sessionAuth.username
                                                )
                                            }
                                            isSessionUnlocked = true
                                        }
                                    }.onFailure { err ->
                                        onError(
                                            err.message ?: "Gagal memperbarui password. Tautan mungkin sudah kedaluwarsa."
                                        )
                                    }
                                }
                            },
                            onBackToLogin = {
                                rootScope.launch {
                                    if (isAuthenticatedCloud) {
                                        repository.logoutCloudAccount()
                                    } else {
                                        SupabaseManager.logout()
                                    }
                                    SupabaseManager.clearPasswordRecoveryState()
                                    isSessionUnlocked = false
                                }
                            }
                        )
                    }
                }

                if (!showSplash && !hasRecoveryOverlay) {
                    KopiKasirTheme(
                        darkTheme = false,
                        accentTheme = accentTheme
                    ) {
                        AppUpdatePromptOverlay(
                            state = updateDialogState,
                            onUpdateNow = {
                                AppUpdateCoordinator.startUpdate(context)
                            },
                            onDismissLater = AppUpdateCoordinator::dismissOptionalUpdate,
                            onRecheckMandatory = AppUpdateCoordinator::recheckMandatoryUpdate,
                            onRetryDownload = {
                                AppUpdateCoordinator.retryDownload(context)
                            },
                            onDismissError = AppUpdateCoordinator::dismissDownloadError,
                            onOpenInstallPermissionSettings = {
                                AppUpdateCoordinator.openInstallPermissionSettings(context)
                            },
                            onContinueInstall = {
                                AppUpdateCoordinator.tryContinuePendingInstall(context)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KopiKasirPosApp(
    factory: PosViewModelFactory,
    repository: PosRepository,
    onLockToAccountPicker: () -> Unit = {},
    onCloudLoggedOut: () -> Unit = {},
    onBerandaStatusBarActive: (Boolean) -> Unit = {}
) {
    var selectedTab by rememberSaveable { mutableStateOf(PosNavTab.BERANDA) }
    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

    val berandaViewModel: BerandaViewModel = viewModel(factory = factory)
    val kasirViewModel: KasirViewModel = viewModel(factory = factory)
    val menuViewModel: MenuViewModel = viewModel(factory = factory)
    val bahanViewModel: BahanViewModel = viewModel(factory = factory)
    val historiViewModel: HistoriViewModel = viewModel(factory = factory)
    val pengaturanViewModel: PengaturanViewModel = viewModel(factory = factory)

    val kasirState by kasirViewModel.uiState.collectAsStateWithLifecycle()
    val totalCartQty = kasirState.cartItems.sumOf { it.qty }

    val pengaturan by repository.pengaturanToko.collectAsStateWithLifecycle(initialValue = PengaturanToko())
    val activeKaryawanList by repository.activeKaryawan.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeShiftState by repository.activeShift
        .map { it != null && it.status == "BUKA" }
        .collectAsStateWithLifecycle(initialValue = null as Boolean?)
    val isShiftOpen = activeShiftState == true
    val scope = rememberCoroutineScope()

    val isKaryawanMode = pengaturan.activeRole == "KARYAWAN" && pengaturan.hasOwnerPin()
    val roleLabel = if (isKaryawanMode) {
        pengaturan.activeKaryawanNama.ifBlank { "Karyawan" }
    } else {
        pengaturan.resolvedNamaPemilik()
    }
    val isOnline = rememberIsOnline()
    val isCloudLinked = pengaturan.userId.isNotBlank() &&
        !pengaturan.userId.startsWith("local-skip")

    var showSwitchModeDialog by rememberSaveable { mutableStateOf(false) }
    var pendingUnlockedTab by rememberSaveable { mutableStateOf<PosNavTab?>(null) }
    var pendingOpenSettings by rememberSaveable { mutableStateOf(false) }
    var shiftRequiredDialogTab by rememberSaveable { mutableStateOf<PosNavTab?>(null) }
    var triggerOpenBukaShift by rememberSaveable { mutableStateOf(false) }

    fun isPinLocked(tab: PosNavTab): Boolean =
        isKaryawanMode && tab == PosNavTab.MENU

    fun isShiftLocked(tab: PosNavTab): Boolean =
        isKaryawanMode && !isShiftOpen && (tab == PosNavTab.HISTORI || tab == PosNavTab.KASIR || tab == PosNavTab.STOK)

    fun isTabLocked(tab: PosNavTab): Boolean =
        isPinLocked(tab) || isShiftLocked(tab)

    LaunchedEffect(isKaryawanMode, activeShiftState, selectedTab) {
        if (isKaryawanMode) {
            if (showSettingsScreen) {
                showSettingsScreen = false
            }
            if (selectedTab == PosNavTab.MENU) {
                selectedTab = if (isShiftOpen) PosNavTab.KASIR else PosNavTab.BERANDA
            } else if (activeShiftState == false && isShiftLocked(selectedTab)) {
                selectedTab = PosNavTab.BERANDA
            }
        }
    }

    LaunchedEffect(isKaryawanMode, isShiftOpen) {
        if (!isKaryawanMode || isShiftOpen) {
            shiftRequiredDialogTab = null
        }
    }

    fun onTabClick(tab: PosNavTab) {
        if (kasirState.isPaymentScreenOpen) return
        when {
            isPinLocked(tab) -> {
                pendingUnlockedTab = tab
                pendingOpenSettings = false
                showSwitchModeDialog = true
            }
            isShiftLocked(tab) -> {
                shiftRequiredDialogTab = tab
            }
            else -> {
                showSettingsScreen = false
                selectedTab = tab
            }
        }
    }

    fun onSettingsClick() {
        if (kasirState.isPaymentScreenOpen) return
        if (isKaryawanMode) {
            pendingUnlockedTab = null
            pendingOpenSettings = true
            showSwitchModeDialog = true
        } else {
            showSettingsScreen = true
        }
    }

    fun onOpenModeBadge() {
        if (kasirState.isPaymentScreenOpen) return
        pendingUnlockedTab = null
        pendingOpenSettings = false
        showSwitchModeDialog = true
    }

    BackHandler(enabled = showSettingsScreen && !kasirState.isPaymentScreenOpen) {
        showSettingsScreen = false
    }

    val backTargetTab = if (isKaryawanMode && isShiftOpen) PosNavTab.KASIR else PosNavTab.BERANDA
    BackHandler(
        enabled = !showSettingsScreen &&
            !kasirState.isPaymentScreenOpen &&
            selectedTab != backTargetTab
    ) {
        selectedTab = backTargetTab
    }

    val effectiveTab = when {
        isKaryawanMode && selectedTab == PosNavTab.MENU ->
            if (isShiftOpen) PosNavTab.KASIR else PosNavTab.BERANDA
        isKaryawanMode && activeShiftState == false && isShiftLocked(selectedTab) ->
            PosNavTab.BERANDA
        else -> selectedTab
    }
    val isBerandaScreenActive = !showSettingsScreen &&
        !kasirState.isPaymentScreenOpen &&
        effectiveTab == PosNavTab.BERANDA

    LaunchedEffect(isBerandaScreenActive) {
        onBerandaStatusBarActive(isBerandaScreenActive)
    }

    val currentEffectiveTab by rememberUpdatedState(effectiveTab)
    val currentRoleLabel by rememberUpdatedState(roleLabel)
    val currentTriggerBukaShift by rememberUpdatedState(triggerOpenBukaShift)

    val mainTabContent = remember {
        movableContentOf {
            when (currentEffectiveTab) {
                PosNavTab.BERANDA -> BerandaScreen(
                    viewModel = berandaViewModel,
                    onNavigateTab = ::onTabClick,
                    onOpenSettings = ::onSettingsClick,
                    activeRoleLabel = currentRoleLabel,
                    onOpenModeSwitch = ::onOpenModeBadge,
                    onOpenMonthlyOmzetReport = {
                        historiViewModel.openLaporan(LaporanMainTab.RINGKASAN, PeriodeFilter.BULAN_INI)
                        onTabClick(PosNavTab.HISTORI)
                    },
                    triggerBukaShift = currentTriggerBukaShift,
                    onConsumeTriggerBukaShift = { triggerOpenBukaShift = false }
                )
                PosNavTab.KASIR -> KasirScreen(viewModel = kasirViewModel)
                PosNavTab.MENU -> MenuScreen(viewModel = menuViewModel)
                PosNavTab.STOK -> BahanScreen(viewModel = bahanViewModel)
                PosNavTab.HISTORI -> HistoriScreen(viewModel = historiViewModel)
            }
        }
    }

    val settingsPageContent = remember {
        movableContentOf {
            SettingsFullPage(
                pengaturanViewModel = pengaturanViewModel,
                onBack = { showSettingsScreen = false },
                onLogout = {
                    showSettingsScreen = false
                    pengaturanViewModel.openPage(null)
                    onLockToAccountPicker()
                },
                onCloudLoggedOut = {
                    showSettingsScreen = false
                    pengaturanViewModel.openPage(null)
                    onCloudLoggedOut()
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasWhite)
    ) {
        val isPortrait = qiloIsPortraitLayout(
            availableWidth = maxWidth.coerceAtLeast(1.dp),
            availableHeight = maxHeight.coerceAtLeast(1.dp)
        )

        val isMainUiInteractive = !kasirState.isPaymentScreenOpen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blockPointerEventsWhen(kasirState.isPaymentScreenOpen)
        ) {
        if (isPortrait) {
            if (showSettingsScreen && !isKaryawanMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    settingsPageContent()
                }
            } else {
                Scaffold(
                    containerColor = CanvasWhite,
                    contentWindowInsets = if (isBerandaScreenActive) {
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    } else {
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    },
                    topBar = {
                        val isKasirScreenVisible = (effectiveTab == PosNavTab.KASIR && (!isKaryawanMode || isShiftOpen))
                        if (isKasirScreenVisible) {
                            PortraitRoleStatusBar(
                                storeName = "Qilo Pos Kasir",
                                roleLabel = roleLabel,
                                isKaryawanMode = isKaryawanMode,
                                holdCount = kasirState.holdOrders.size,
                                isOnline = isOnline,
                                isCloudLinked = isCloudLinked,
                                isSyncingCloud = kasirState.isSyncingCloud,
                                actionsEnabled = isMainUiInteractive,
                                onModeClick = ::onOpenModeBadge,
                                onSyncClick = { if (isMainUiInteractive) kasirViewModel.syncCloudNow() },
                                onHoldClick = { if (isMainUiInteractive) kasirViewModel.openHoldListDialog() }
                            )
                        }
                    },
                    bottomBar = {
                        QiloBottomBar(
                            selectedTab = selectedTab,
                            totalCartQty = totalCartQty,
                            isTabLocked = ::isTabLocked,
                            isPinLocked = ::isPinLocked,
                            enabled = isMainUiInteractive,
                            onSelectTab = ::onTabClick
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        mainTabContent()
                    }
                }
            }
        } else {
            // MODE LANDSCAPE: NavigationRail Ramping (58.dp) di Kiri + Badge Mode + Split View
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            ) {
                Surface(
                    color = CanvasWhite,
                    contentColor = InkDark,
                    modifier = Modifier
                        .width(58.dp)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = rememberCachedResourcePainter(resId = R.drawable.img_kopikasir_icon, maxDimensionPx = 256),
                            contentDescription = "Logo Qilo",
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )

                        Surface(
                            onClick = ::onOpenModeBadge,
                            enabled = isMainUiInteractive,
                            shape = RoundedCornerShape(9.dp),
                            color = if (isKaryawanMode) AmberWarningContainer else MintContainer,
                            border = BorderStroke(
                                1.dp,
                                if (isKaryawanMode) AmberWarning.copy(alpha = 0.5f) else EmeraldPrimary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 36.dp)
                                .testTag("nav_mode_switch_button")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isKaryawanMode) Icons.Filled.Person else Icons.Outlined.VerifiedUser,
                                    contentDescription = "Ganti Mode Akses: $roleLabel",
                                    tint = if (isKaryawanMode) AmberWarning else EmeraldDeep,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = roleLabel,
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isKaryawanMode) AmberWarning else EmeraldDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        HorizontalDivider(
                            color = BorderLight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                        )

                        PosNavTab.entries.forEach { tab ->
                            val isPinTabLocked = isPinLocked(tab)
                            val isLocked = isTabLocked(tab)
                            val isSelected = !showSettingsScreen && selectedTab == tab && !isLocked
                            val iconTint = when {
                                isLocked -> InkMuted.copy(alpha = 0.55f)
                                isSelected -> EmeraldDeep
                                else -> InkMuted
                            }
                            CompactTabletRailItem(
                                selected = isSelected,
                                onClick = { onTabClick(tab) },
                                enabled = isMainUiInteractive,
                                label = tab.label,
                                isLocked = isLocked,
                                badgeCount = if (tab == PosNavTab.KASIR) totalCartQty else 0,
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = when {
                                            isPinTabLocked -> "${tab.label} (Terkunci PIN Pemilik)"
                                            isLocked -> "${tab.label} (Terkunci - Buka Shift Dahulu)"
                                            else -> tab.label
                                        },
                                        tint = iconTint,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.name}")
                            )
                        }

                        if (selectedTab == PosNavTab.BERANDA && !isKaryawanMode) {
                            HorizontalDivider(
                                color = BorderLight,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )

                            CompactTabletRailItem(
                                selected = showSettingsScreen,
                                onClick = ::onSettingsClick,
                                enabled = isMainUiInteractive,
                                label = "Setelan",
                                isLocked = false,
                                badgeCount = 0,
                                icon = {
                                    Icon(
                                        imageVector = if (showSettingsScreen) Icons.Filled.Settings else Icons.Outlined.Settings,
                                        contentDescription = "Pengaturan",
                                        tint = if (showSettingsScreen) EmeraldDeep else InkMuted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                modifier = Modifier.testTag("nav_PENGATURAN")
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f, fill = true))
                        Text(
                            text = "POS",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.5.sp,
                            color = EmeraldPrimary.copy(alpha = 0.75f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                VerticalDivider(color = BorderLight, thickness = 1.dp)

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .let { base ->
                            if (isBerandaScreenActive) base else base.statusBarsPadding()
                        },
                    color = CanvasWhite
                ) {
                    if (showSettingsScreen && !isKaryawanMode) {
                        settingsPageContent()
                    } else {
                        mainTabContent()
                    }
                }
            }
        }
        }

        // Jendela Pembayaran Full Screen (menutupi seluruh layar termasuk navigasi)
        AnimatedVisibility(
            visible = kasirState.isPaymentScreenOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .blockPointerEventsWhen(kasirState.isPaymentScreenOpen)
        ) {
            PaymentScreen(
                uiState = kasirState,
                viewModel = kasirViewModel
            )
        }
    }

    if (showSwitchModeDialog) {
        val lockedTargetLabel = when {
            pendingOpenSettings -> "Pengaturan"
            pendingUnlockedTab != null -> pendingUnlockedTab?.label
            else -> null
        }
        SwitchModeDialog(
            pengaturan = pengaturan,
            activeKaryawanList = activeKaryawanList,
            lockedTargetLabel = lockedTargetLabel,
            onDismiss = {
                showSwitchModeDialog = false
                pendingUnlockedTab = null
                pendingOpenSettings = false
            },
            onSelectKaryawan = { karyawan ->
                scope.launch {
                    val switched = repository.switchToKaryawan(karyawan.nama)
                    if (switched) {
                        showSwitchModeDialog = false
                        pendingUnlockedTab = null
                        pendingOpenSettings = false
                    }
                }
            },
            onVerifyOwnerPin = { inputPin ->
                val verified = repository.switchToOwner(inputPin)
                if (verified) {
                    val targetTab = pendingUnlockedTab
                    val openSettings = pendingOpenSettings
                    showSwitchModeDialog = false
                    pendingUnlockedTab = null
                    pendingOpenSettings = false
                    if (openSettings) {
                        showSettingsScreen = true
                    } else if (targetTab != null) {
                        showSettingsScreen = false
                        selectedTab = targetTab
                    }
                }
                verified
            },
            onCreateOwnerPin = { newPin, namaToko, securityQuestion, securityAnswer ->
                repository.createOwnerPin(
                    newPin = newPin,
                    namaToko = namaToko,
                    securityQuestion = securityQuestion,
                    securityAnswer = securityAnswer
                )
            },
            onOpenKaryawanSettings = {
                showSwitchModeDialog = false
                pendingUnlockedTab = null
                pendingOpenSettings = false
                showSettingsScreen = true
                if (!pengaturan.hasOwnerPin()) {
                    pengaturanViewModel.openOwnerPinSettings()
                } else {
                    pengaturanViewModel.openPage(PengaturanPage.KARYAWAN_PIN)
                }
            },
            onSwitchToAccountPicker = {
                showSwitchModeDialog = false
                pendingUnlockedTab = null
                pendingOpenSettings = false
                onLockToAccountPicker()
            }
        )
    }

    shiftRequiredDialogTab?.let { lockedTab ->
        AlertDialog(
            onDismissRequest = { shiftRequiredDialogTab = null },
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
            containerColor = CanvasWhite,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = AmberWarning
                    )
                    Text(
                        text = "Shift Kasir Belum Dibuka",
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                }
            },
            text = {
                Text(
                    text = "Tab ${lockedTab.label} terkunci pada Mode Karyawan sebelum shift kasir dimulai. Silakan buka shift terlebih dahulu di Beranda.",
                    color = InkMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        shiftRequiredDialogTab = null
                        showSettingsScreen = false
                        selectedTab = PosNavTab.BERANDA
                        triggerOpenBukaShift = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("shift_required_open_buka_shift_button")
                ) {
                    Text("Buka Shift", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { shiftRequiredDialogTab = null },
                    modifier = Modifier.testTag("shift_required_dismiss_button")
                ) {
                    Text("Tutup", color = InkMuted, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun PortraitRoleStatusBar(
    storeName: String,
    roleLabel: String,
    isKaryawanMode: Boolean,
    holdCount: Int,
    isOnline: Boolean,
    isCloudLinked: Boolean,
    isSyncingCloud: Boolean,
    actionsEnabled: Boolean = true,
    onModeClick: () -> Unit,
    onSyncClick: () -> Unit,
    onHoldClick: () -> Unit
) {
    Surface(
        color = CanvasWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .testTag("topbar_fixed_brand_title")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onModeClick,
                        enabled = actionsEnabled,
                        shape = RoundedCornerShape(50),
                        color = if (isKaryawanMode) AmberWarningContainer else MintContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isKaryawanMode) AmberWarning.copy(alpha = 0.55f) else EmeraldPrimary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("portrait_mode_switch_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isKaryawanMode) Icons.Filled.Person else Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = if (isKaryawanMode) AmberWarning else EmeraldDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isKaryawanMode) "Kasir: $roleLabel" else "Pemilik",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isKaryawanMode) AmberWarning else EmeraldDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    NetworkCloudSyncButton(
                        isOnline = isOnline,
                        isSyncingCloud = isSyncingCloud,
                        isCloudAccountLinked = isCloudLinked,
                        enabled = actionsEnabled,
                        onClick = onSyncClick,
                        buttonSize = 40.dp,
                        cornerRadius = 12.dp,
                        iconSize = 20.dp,
                        modifier = Modifier.testTag("kasir_sync_button")
                    )

                    Surface(
                        onClick = onHoldClick,
                        enabled = actionsEnabled,
                        shape = RoundedCornerShape(12.dp),
                        color = if (holdCount > 0) MintContainer else CanvasWhite,
                        border = BorderStroke(
                            1.dp,
                            if (holdCount > 0) EmeraldPrimary.copy(alpha = 0.45f) else BorderLight
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("open_hold_list_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BadgedBox(
                                badge = {
                                    if (holdCount > 0) {
                                        Badge(
                                            containerColor = EmeraldPrimary,
                                            contentColor = Color.White
                                        ) {
                                            Text(
                                                text = "$holdCount",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmarks,
                                    contentDescription = "Daftar Pesanan Di-Hold",
                                    tint = if (holdCount > 0) EmeraldDeep else InkDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = BorderLight, thickness = 1.dp)
        }
    }
}

@Composable
private fun QiloBottomBar(
    selectedTab: PosNavTab,
    totalCartQty: Int,
    isTabLocked: (PosNavTab) -> Boolean,
    isPinLocked: (PosNavTab) -> Boolean,
    enabled: Boolean = true,
    onSelectTab: (PosNavTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CanvasWhite)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = BorderLight, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PosNavTab.entries.forEach { tab ->
                val isLocked = isTabLocked(tab)
                val isPinTabLocked = isPinLocked(tab)
                QiloSideNavItem(
                    tab = tab,
                    isSelected = selectedTab == tab && !isLocked,
                    isLocked = isLocked,
                    lockedDescription = when {
                        isPinTabLocked -> "${tab.label} (Terkunci PIN Pemilik)"
                        isLocked -> "${tab.label} (Terkunci - Buka Shift Dahulu)"
                        else -> tab.label
                    },
                    badgeCount = if (tab == PosNavTab.KASIR) totalCartQty else 0,
                    enabled = enabled,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun QiloSideNavItem(
    tab: PosNavTab,
    isSelected: Boolean,
    isLocked: Boolean = false,
    lockedDescription: String = tab.label,
    badgeCount: Int = 0,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = when {
        isLocked -> InkMuted.copy(alpha = 0.55f)
        isSelected -> EmeraldDeep
        else -> InkMuted
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .padding(horizontal = 2.dp)
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) MintContainer else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp)
            .testTag("nav_${tab.name}")
    ) {
        val iconContent: @Composable () -> Unit = {
            Icon(
                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = if (isLocked) lockedDescription else tab.label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
        when {
            isLocked -> {
                BadgedBox(
                    badge = {
                        Badge(containerColor = AmberWarningContainer, contentColor = AmberWarning) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Terkunci",
                                modifier = Modifier.size(9.dp)
                            )
                        }
                    }
                ) {
                    iconContent()
                }
            }
            badgeCount > 0 -> {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = TerracottaRed,
                            contentColor = Color.White
                        ) {
                            Text(
                                text = "$badgeCount",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                ) {
                    iconContent()
                }
            }
            else -> iconContent()
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = tab.label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactTabletRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    label: String,
    isLocked: Boolean,
    badgeCount: Int,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) MintIndicator else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLocked -> {
                    BadgedBox(
                        badge = {
                            Badge(containerColor = AmberWarningContainer, contentColor = AmberWarning) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Terkunci",
                                    modifier = Modifier.size(8.dp)
                                )
                            }
                        }
                    ) {
                        icon()
                    }
                }
                badgeCount > 0 -> {
                    BadgedBox(
                        badge = {
                            Badge(containerColor = EmeraldPrimary, contentColor = Color.White) {
                                Text("$badgeCount", fontSize = 9.sp)
                            }
                        }
                    ) {
                        icon()
                    }
                }
                else -> icon()
            }
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = when {
                isLocked -> InkMuted.copy(alpha = 0.6f)
                selected -> EmeraldPrimary
                else -> InkMuted
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SettingsFullPage(
    pengaturanViewModel: PengaturanViewModel,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onCloudLoggedOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    PengaturanScreen(
        viewModel = pengaturanViewModel,
        onNavigateBack = onBack,
        onLogout = onLogout,
        onCloudLoggedOut = onCloudLoggedOut,
        modifier = modifier
    )
}

private fun Modifier.blockPointerEventsWhen(active: Boolean): Modifier =
    if (!active) {
        this
    } else {
        pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }
