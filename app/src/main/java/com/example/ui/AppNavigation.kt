package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.AuthScreen
import com.example.data.LudoRepository
import com.example.engine.SoundEffectsManager
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.RoyalBackground
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalNavyElevated
import com.example.ui.theme.RoyalNavySurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_WALLET = "wallet"
const val ROUTE_PROFILE = "profile"
const val ROUTE_REWARDS = "rewards"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_LEADERBOARD = "leaderboard"
const val ROUTE_HISTORY = "history"
const val ROUTE_GAME = "game"
const val ROUTE_ADMIN = "admin"

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val BottomTabs = listOf(
    BottomNavTab(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab(ROUTE_WALLET, "Wallet", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    BottomNavTab(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person),
    BottomNavTab(ROUTE_REWARDS, "Rewards", Icons.Filled.CardGiftcard, Icons.Outlined.CardGiftcard),
    BottomNavTab(ROUTE_SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedAppShell(
                currentUserId = uid,
                onSignedOut = { currentUser = auth.currentUser }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    onSignedOut: () -> Unit
) {
    val vm: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = LudoRepository(db),
                    currentUserId = currentUserId,
                    soundManager = SoundEffectsManager(app.applicationContext)
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val accountState by vm.userAccountState.collectAsStateWithLifecycle()
    val transactionsState by vm.walletTransactionsState.collectAsStateWithLifecycle()
    val matchHistoryState by vm.matchHistoryState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val openRoomsState by vm.openRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by vm.myRoomsState.collectAsStateWithLifecycle()
    val jurisdictionRulesState by vm.jurisdictionRulesState.collectAsStateWithLifecycle()
    val auditLogsState by vm.auditLogsState.collectAsStateWithLifecycle()
    val multiplayerRoomState by vm.activeMultiplayerRoomState.collectAsStateWithLifecycle()
    val practiceSession by vm.practiceSession.collectAsStateWithLifecycle()
    val isDiceRolling by vm.isDiceAnimating.collectAsStateWithLifecycle()
    val captureBurstColor by vm.captureBurstColor.collectAsStateWithLifecycle()
    val practiceSecondsLeft by vm.localTurnSeconds.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    val showBottomBar = currentRoute in BottomTabs.map { it.route }

    RoyalBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = RoyalNavyElevated,
                        contentColor = GoldBright
                    )
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = RoyalNavyDeep.copy(alpha = 0.96f),
                        contentColor = TextPrimary,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 8.dp
                    ) {
                        BottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    vm.playTapSound()
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GoldBright,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = GoldPrimary.copy(alpha = 0.22f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(
                        if (currentRoute != ROUTE_GAME) Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        else Modifier
                    )
            ) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            accountState = accountState,
                            openRoomsState = openRoomsState,
                            myRoomsState = myRoomsState,
                            onClaimDailyReward = vm::claimDailyReward,
                            onStartPractice = { account, count ->
                                vm.startPracticeMatch(account, count)
                                navController.navigate(ROUTE_GAME)
                            },
                            onCreateRoom = { account, mode, priv, count, fillBots ->
                                vm.createMultiplayerRoom(account, mode, priv, count, fillBots) {
                                    navController.navigate(ROUTE_GAME)
                                }
                            },
                            onJoinRoomCode = { account, code ->
                                vm.joinMultiplayerRoom(account, code) {
                                    navController.navigate(ROUTE_GAME)
                                }
                            },
                            onOpenExistingRoom = { roomId ->
                                vm.openExistingRoom(roomId)
                                navController.navigate(ROUTE_GAME)
                            },
                            onNavigateHistory = { navController.navigate(ROUTE_HISTORY) },
                            onNavigateLeaderboard = { navController.navigate(ROUTE_LEADERBOARD) },
                            onNavigateRewards = { navController.navigate(ROUTE_REWARDS) },
                            onNavigateWallet = { navController.navigate(ROUTE_WALLET) },
                            onNavigateSettings = { navController.navigate(ROUTE_SETTINGS) }
                        )
                    }

                    composable(ROUTE_WALLET) {
                        WalletScreen(
                            accountState = accountState,
                            transactionsState = transactionsState,
                            jurisdictionRulesState = jurisdictionRulesState,
                            onSaveLimits = vm::updateResponsibleGamingLimits,
                            onSubmitKyc = vm::submitKycRequest
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            accountState = accountState,
                            onUpdateProfile = vm::updateProfile,
                            onNavigateHistory = { navController.navigate(ROUTE_HISTORY) }
                        )
                    }

                    composable(ROUTE_REWARDS) {
                        RewardsScreen(
                            accountState = accountState,
                            onClaimDailyReward = vm::claimDailyReward,
                            onClaimAchievement = vm::claimAchievement
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            prefs = prefs,
                            isAdminUser = vm.isAdminUser,
                            onToggleSound = vm::setSoundEnabled,
                            onToggleMusic = vm::setMusicAmbianceEnabled,
                            onToggleHaptics = vm::setHapticsEnabled,
                            onToggle3DCamera = vm::setIsometric3DCamera,
                            onOpenAdminConsole = { navController.navigate(ROUTE_ADMIN) },
                            onSignedOut = onSignedOut
                        )
                    }

                    composable(ROUTE_LEADERBOARD) {
                        LeaderboardScreen(
                            currentUserId = currentUserId,
                            leaderboardState = leaderboardState,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_HISTORY) {
                        HistoryScreen(
                            historyState = matchHistoryState,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_GAME) {
                        GameScreen(
                            currentUserId = currentUserId,
                            practiceSession = practiceSession,
                            multiplayerRoomState = multiplayerRoomState,
                            isDiceRolling = isDiceRolling,
                            is3DCamera = prefs.isometric3DCamera,
                            captureBurstColor = captureBurstColor,
                            practiceSecondsLeft = practiceSecondsLeft,
                            onToggle3DCamera = { vm.setIsometric3DCamera(!prefs.isometric3DCamera) },
                            onRollPractice = vm::rollDicePractice,
                            onMovePractice = vm::moveTokenPractice,
                            onRollMultiplayer = vm::rollDiceMultiplayer,
                            onMoveMultiplayer = vm::moveTokenMultiplayer,
                            onStartRoomWithBots = vm::startMultiplayerRoomWithBots,
                            onHandleMultiplayerTick = vm::handleBotOrFinishedMultiplayerRoom,
                            onExitMatch = {
                                vm.exitCurrentMatch()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(ROUTE_ADMIN) {
                        AdminConsoleScreen(
                            jurisdictionRulesState = jurisdictionRulesState,
                            openRoomsState = openRoomsState,
                            auditLogsState = auditLogsState,
                            onInitGlobalRule = vm::adminInitGlobalRule,
                            onToggleFreeToPlay = vm::adminToggleJurisdictionFreePlay,
                            onApproveKycUid = vm::adminApproveVerification,
                            onCancelRoom = vm::adminCancelRoom,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
