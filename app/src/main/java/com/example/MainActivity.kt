package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.PengaturanToko
import com.example.data.repository.PosRepository
import com.example.ui.screens.BahanScreen
import com.example.ui.screens.BerandaScreen
import com.example.ui.screens.HistoriScreen
import com.example.ui.screens.KasirScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.screens.PengaturanScreen
import com.example.ui.theme.AppAccentTheme
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintIndicator
import com.example.ui.theme.TerracottaRed
import com.example.ui.viewmodel.BahanViewModel
import com.example.ui.viewmodel.BerandaViewModel
import com.example.ui.viewmodel.HistoriViewModel
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.MenuViewModel
import com.example.ui.viewmodel.PengaturanViewModel
import com.example.ui.viewmodel.PosViewModelFactory

enum class PosNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    BERANDA("Beranda", Icons.Filled.Home, Icons.Outlined.Home),
    HISTORI("Histori", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    KASIR("Kasir", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart),
    MENU("Menu", Icons.Filled.Coffee, Icons.Outlined.Coffee),
    STOK("Stok", Icons.Filled.Inventory2, Icons.Outlined.Inventory2)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        val database = AppDatabase.getInstance(applicationContext)
        val repository = PosRepository(
            bahanBakuDao = database.bahanBakuDao(),
            menuDao = database.menuDao(),
            transaksiDao = database.transaksiDao(),
            kategoriDao = database.kategoriDao(),
            pengaturanDao = database.pengaturanDao(),
            resetAllDatabaseAction = { database.resetAndReseedDatabase() }
        )
        val factory = PosViewModelFactory(repository)

        setContent {
            val pengaturan by repository.pengaturanToko.collectAsStateWithLifecycle(initialValue = PengaturanToko())
            val themeMode = AppThemeMode.fromCode(pengaturan.themeMode)
            val accentTheme = AppAccentTheme.fromCode(pengaturan.accentTheme)
            val isDark = when (themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            var showSplash by rememberSaveable { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                if (showSplash) {
                    delay(1000L)
                    showSplash = false
                }
            }

            val useDarkBars = isDark && !showSplash
            LaunchedEffect(useDarkBars) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkBars) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkBars) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            KopiKasirTheme(
                darkTheme = isDark,
                accentTheme = accentTheme
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    KopiKasirPosApp(factory = factory)

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(durationMillis = 320))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_qilo_splash),
                                contentDescription = "Logo Splash Qilo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .widthIn(max = 320.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KopiKasirPosApp(factory: PosViewModelFactory) {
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

    BackHandler(enabled = showSettingsScreen && !kasirState.isPaymentScreenOpen) {
        showSettingsScreen = false
    }

    // BackHandler mengembalikan ke tab Beranda jika pengguna menekan Back dari tab sekunder
    BackHandler(enabled = !showSettingsScreen && selectedTab != PosNavTab.BERANDA && !kasirState.isPaymentScreenOpen) {
        selectedTab = PosNavTab.BERANDA
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasWhite)
    ) {
        val isPortrait = maxHeight > maxWidth || maxWidth < 600.dp

        if (isPortrait) {
            if (showSettingsScreen) {
                SettingsFullPage(
                    pengaturanViewModel = pengaturanViewModel,
                    onBack = { showSettingsScreen = false },
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                )
            } else {
                // MODE PORTRAIT: Bottom Bar dengan Floating Center Button Kasir & Pill Tab Aktif
                Scaffold(
                    containerColor = CanvasWhite,
                    contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    bottomBar = {
                        QiloBottomBar(
                            selectedTab = selectedTab,
                            totalCartQty = totalCartQty,
                            onSelectTab = { selectedTab = it }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            PosNavTab.BERANDA -> BerandaScreen(
                                viewModel = berandaViewModel,
                                onNavigateTab = { target -> selectedTab = target },
                                onOpenSettings = { showSettingsScreen = true }
                            )
                            PosNavTab.KASIR -> KasirScreen(viewModel = kasirViewModel)
                            PosNavTab.MENU -> MenuScreen(viewModel = menuViewModel)
                            PosNavTab.STOK -> BahanScreen(viewModel = bahanViewModel)
                            PosNavTab.HISTORI -> HistoriScreen(viewModel = historiViewModel)
                        }
                    }
                }
            }
        } else {
            // MODE LANDSCAPE: NavigationRail Ramping di Kiri + Split View
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(
                    containerColor = CanvasWhite,
                    contentColor = InkDark,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    header = {
                        Image(
                            painter = painterResource(id = R.drawable.img_kopikasir_icon),
                            contentDescription = "Logo Qilo",
                            modifier = Modifier
                                .padding(top = 10.dp, bottom = 6.dp)
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    },
                    modifier = Modifier
                        .width(68.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.Top),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PosNavTab.entries.forEach { tab ->
                            val isSelected = !showSettingsScreen && selectedTab == tab
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = {
                                    showSettingsScreen = false
                                    selectedTab = tab
                                },
                                icon = {
                                    val iconContent: @Composable () -> Unit = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    if (tab == PosNavTab.KASIR && totalCartQty > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = EmeraldPrimary, contentColor = Color.White) {
                                                    Text("$totalCartQty")
                                                }
                                            }
                                        ) {
                                            iconContent()
                                        }
                                    } else {
                                        iconContent()
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                alwaysShowLabel = true,
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldDeep,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = MintIndicator,
                                    unselectedIconColor = InkMuted,
                                    unselectedTextColor = InkMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.name}")
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "POS",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = EmeraldPrimary.copy(alpha = 0.75f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                VerticalDivider(color = BorderLight, thickness = 1.dp)

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    color = CanvasWhite
                ) {
                    if (showSettingsScreen) {
                        SettingsFullPage(
                            pengaturanViewModel = pengaturanViewModel,
                            onBack = { showSettingsScreen = false },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        when (selectedTab) {
                            PosNavTab.BERANDA -> BerandaScreen(
                                viewModel = berandaViewModel,
                                onNavigateTab = { target -> selectedTab = target },
                                onOpenSettings = { showSettingsScreen = true }
                            )
                            PosNavTab.KASIR -> KasirScreen(viewModel = kasirViewModel)
                            PosNavTab.MENU -> MenuScreen(viewModel = menuViewModel)
                            PosNavTab.STOK -> BahanScreen(viewModel = bahanViewModel)
                            PosNavTab.HISTORI -> HistoriScreen(viewModel = historiViewModel)
                        }
                    }
                }
            }
        }

        // Jendela Pembayaran Full Screen (menutupi seluruh layar termasuk navigasi)
        AnimatedVisibility(
            visible = kasirState.isPaymentScreenOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PaymentScreen(
                uiState = kasirState,
                viewModel = kasirViewModel
            )
        }
    }
}

@Composable
private fun QiloBottomBar(
    selectedTab: PosNavTab,
    totalCartQty: Int,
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
                QiloSideNavItem(
                    tab = tab,
                    isSelected = selectedTab == tab,
                    badgeCount = if (tab == PosNavTab.KASIR) totalCartQty else 0,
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
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (isSelected) EmeraldDeep else InkMuted

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .padding(horizontal = 2.dp)
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) MintContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp)
            .testTag("nav_${tab.name}")
    ) {
        val iconContent: @Composable () -> Unit = {
            Icon(
                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
        if (badgeCount > 0) {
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
        } else {
            iconContent()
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
private fun SettingsFullPage(
    pengaturanViewModel: PengaturanViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    PengaturanScreen(
        viewModel = pengaturanViewModel,
        onNavigateBack = onBack,
        modifier = modifier
    )
}
