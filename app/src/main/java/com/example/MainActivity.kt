package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.GeminiAiService
import com.example.core.AppLanguage
import com.example.core.L
import com.example.core.PreferencesManager
import com.example.core.ThemeMode
import com.example.core.configureAppCheck
import com.example.data.JonosathiRepository
import com.example.data.ListingCategory
import com.example.data.ServiceListing
import com.example.data.UiState
import com.example.data.attemptAutoSignIn
import com.example.data.performSignOut
import com.example.ui.components.ListingDetailSheet
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileAndMoreScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.ServicesHubScreen
import com.example.ui.theme.JonosathiTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppNavTab { HOME, SEARCH, AI_ASSISTANT, PROFILE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefs = remember { PreferencesManager(context.applicationContext) }
            val lang by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.BENGALI)
            val themeMode by prefs.themeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val scope = rememberCoroutineScope()

            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            JonosathiTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppContent(
                        lang = lang,
                        themeMode = themeMode,
                        onToggleLanguage = {
                            scope.launch {
                                val next = if (lang == AppLanguage.BENGALI) AppLanguage.ENGLISH else AppLanguage.BENGALI
                                prefs.setLanguage(next)
                            }
                        },
                        onToggleTheme = {
                            scope.launch {
                                val next = when (themeMode) {
                                    ThemeMode.SYSTEM -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.LIGHT
                                    ThemeMode.LIGHT -> ThemeMode.SYSTEM
                                }
                                prefs.setThemeMode(next)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppContent(
    lang: AppLanguage,
    themeMode: ThemeMode,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            lang = lang,
            themeMode = themeMode,
            onToggleLanguage = onToggleLanguage,
            onToggleTheme = onToggleTheme,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        MainViewModel(
                            repository = JonosathiRepository(db, Firebase.auth),
                            aiService = GeminiAiService(),
                            currentUserId = uid,
                            currentUserEmail = user.email,
                            currentUserName = user.displayName,
                            currentUserPhoto = user.photoUrl?.toString(),
                            emailVerified = user.isEmailVerified
                        )
                    }
                }
            )
            MainAuthenticatedShell(
                lang = lang,
                themeMode = themeMode,
                userEmail = user.email ?: "",
                viewModel = viewModel,
                onToggleLanguage = onToggleLanguage,
                onToggleTheme = onToggleTheme,
                onSignOut = {
                    performSignOut(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun MainAuthenticatedShell(
    lang: AppLanguage,
    themeMode: ThemeMode,
    userEmail: String,
    viewModel: MainViewModel,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(AppNavTab.HOME) }
    var selectedCategoryHub by rememberSaveable { mutableStateOf<ListingCategory?>(null) }
    var showAdminPanel by rememberSaveable { mutableStateOf(false) }
    var profileSubModal by rememberSaveable { mutableStateOf<String?>(null) }
    var detailListing by remember { mutableStateOf<ServiceListing?>(null) }
    var reportTargetListingId by remember { mutableStateOf<String?>(null) }

    val listingsState by viewModel.publishedListings.collectAsStateWithLifecycle()
    val bannersState by viewModel.activeBanners.collectAsStateWithLifecycle()
    val notificationsState by viewModel.activeNotifications.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val userCvs by viewModel.userCvs.collectAsStateWithLifecycle()
    val myReports by viewModel.myReports.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val aiToolState by viewModel.aiToolState.collectAsStateWithLifecycle()

    // Admin states
    val adminAllListings by viewModel.adminAllListings.collectAsStateWithLifecycle()
    val adminAllBanners by viewModel.adminAllBanners.collectAsStateWithLifecycle()
    val adminAllReports by viewModel.adminAllReports.collectAsStateWithLifecycle()
    val adminImportBatches by viewModel.adminImportBatches.collectAsStateWithLifecycle()
    val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
    val adminRoles by viewModel.adminRoles.collectAsStateWithLifecycle()
    val listingVersions by viewModel.selectedListingVersions.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val allListings = (listingsState as? UiState.Success)?.data.orEmpty()
    val favoriteIds = remember(favorites) { favorites.map { it.listingId }.toSet() }
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()

    if (showAdminPanel && isAdmin) {
        AdminPanelScreen(
            lang = lang,
            allListings = adminAllListings,
            allBanners = adminAllBanners,
            allReports = adminAllReports,
            importBatches = adminImportBatches,
            auditLogs = adminAuditLogs,
            adminRoles = adminRoles,
            listingVersions = listingVersions,
            appConfig = appConfig,
            importState = importState,
            onBack = { showAdminPanel = false },
            onSeedSampleData = { viewModel.seedSampleDataAdmin() },
            onSaveListing = { viewModel.saveListingAdmin(it) },
            onDeleteListing = { viewModel.deleteListingAdmin(it) },
            onLoadVersions = { viewModel.loadListingVersions(it) },
            onRollbackVersion = { listing, ver -> viewModel.rollbackListingVersion(listing, ver) },
            onSaveBanner = { viewModel.saveBannerAdmin(it) },
            onDeleteBanner = { viewModel.deleteBannerAdmin(it) },
            onSendNotification = { tBn, tEn, bBn, bEn, cat -> viewModel.sendNotificationAdmin(tBn, tEn, bBn, bEn, cat) },
            onSaveConfig = { viewModel.saveAppConfigAdmin(it) },
            onResolveReport = { viewModel.resolveReportAdmin(it) },
            onAddAdminRole = { uid, em, nm, rl -> viewModel.addAdminRole(uid, em, nm, rl) },
            onAnalyzeImportFile = { name, type, txt, bmp -> viewModel.analyzeFileForImport(name, type, txt, bmp) },
            onApproveImport = { prev, recs -> viewModel.approveImportBatch(prev, recs) },
            onRejectImport = { prev -> viewModel.rejectImportBatch(prev) },
            onExportBackupJson = { viewModel.exportBackupJson() },
            onShowMessage = { viewModel.showStatus(it) }
        )
        return
    }

    if (selectedCategoryHub != null) {
        ServicesHubScreen(
            category = selectedCategoryHub!!,
            lang = lang,
            allListings = allListings,
            favoriteIds = favoriteIds,
            savedCvs = userCvs,
            aiToolState = aiToolState,
            defaultName = userProfile?.displayName ?: "",
            defaultEmail = userEmail,
            defaultDistrict = userProfile?.district ?: "ঢাকা",
            onBack = {
                selectedCategoryHub = null
                viewModel.resetAiToolState()
            },
            onToggleFavorite = { item -> viewModel.toggleFavorite(item, item.id in favoriteIds) },
            onSelectListing = { detailListing = it },
            onGenerateCv = { fn, ph, em, dist, edu, exp, sk, role ->
                viewModel.generateAndSaveCv(fn, ph, em, dist, edu, exp, sk, role, lang)
            },
            onGenerateInterviewPrep = { title, elig -> viewModel.generateInterviewPrep(title, elig, lang) },
            onGenerateStudyHelp = { topic, lvl -> viewModel.generateStudyHelp(topic, lvl, lang) },
            onResetAiTool = { viewModel.resetAiToolState() }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(windowInsets = WindowInsets.navigationBars) {
                            AppNavTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        profileSubModal = null
                                        activeTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tabLabel(tab, lang)
                                        )
                                    },
                                    label = { Text(tabLabel(tab, lang), maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail {
                            AppNavTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        profileSubModal = null
                                        activeTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tabLabel(tab, lang)
                                        )
                                    },
                                    label = { Text(tabLabel(tab, lang)) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (activeTab) {
                            AppNavTab.HOME -> HomeScreen(
                                lang = lang,
                                appConfig = appConfig,
                                bannersState = bannersState,
                                listingsState = listingsState,
                                notificationsState = notificationsState,
                                favoriteIds = favoriteIds,
                                isAdmin = isAdmin,
                                onOpenSearch = { activeTab = AppNavTab.SEARCH },
                                onOpenCategory = { selectedCategoryHub = it },
                                onOpenAiAssistant = { activeTab = AppNavTab.AI_ASSISTANT },
                                onOpenNotifications = {
                                    profileSubModal = "NOTIFICATIONS"
                                    activeTab = AppNavTab.PROFILE
                                },
                                onOpenFavorites = {
                                    profileSubModal = "FAVORITES"
                                    activeTab = AppNavTab.PROFILE
                                },
                                onOpenAdminPanel = { if (isAdmin) showAdminPanel = true },
                                onToggleFavorite = { item -> viewModel.toggleFavorite(item, item.id in favoriteIds) },
                                onSelectListing = { detailListing = it }
                            )
                            AppNavTab.SEARCH -> SearchScreen(
                                lang = lang,
                                allListings = allListings,
                                favoriteIds = favoriteIds,
                                onToggleFavorite = { item -> viewModel.toggleFavorite(item, item.id in favoriteIds) },
                                onSelectListing = { detailListing = it }
                            )
                            AppNavTab.AI_ASSISTANT -> AiAssistantScreen(
                                lang = lang,
                                messages = chatMessages,
                                chatState = aiChatState,
                                toolState = aiToolState,
                                onSendMessage = { viewModel.sendAiMessage(it, lang) },
                                onSummarizeDocument = { txt, bmp -> viewModel.summarizeDocument(txt, bmp, lang) },
                                onResetTool = { viewModel.resetAiToolState() }
                            )
                            AppNavTab.PROFILE -> ProfileAndMoreScreen(
                                lang = lang,
                                themeMode = themeMode,
                                userEmail = userEmail,
                                userProfile = userProfile,
                                appConfig = appConfig,
                                favorites = favorites,
                                savedCvs = userCvs,
                                notifications = notifications,
                                myReports = myReports,
                                allListings = allListings,
                                isAdmin = isAdmin,
                                initialSubTab = profileSubModal,
                                onToggleLanguage = onToggleLanguage,
                                onToggleTheme = onToggleTheme,
                                onUpdateProfile = { n, p, d, div -> viewModel.updateProfile(n, p, d, div) },
                                onSubmitReport = { sub, msg -> viewModel.submitSupportReport(sub, msg) },
                                onOpenListing = { detailListing = it },
                                onOpenAdminPanel = { if (isAdmin) showAdminPanel = true },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    detailListing?.let { item ->
        ListingDetailSheet(
            listing = item,
            lang = lang,
            isFavorite = item.id in favoriteIds,
            onToggleFavorite = { viewModel.toggleFavorite(item, item.id in favoriteIds) },
            onReport = { listingId ->
                detailListing = null
                reportTargetListingId = listingId
            },
            onDismiss = { detailListing = null }
        )
    }

    reportTargetListingId?.let { targetId ->
        var reportReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTargetListingId = null },
            title = { Text(L.pick(lang, "তথ্য সম্পর্কে রিপোর্ট করুন", "Report Listing")) },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text(L.pick(lang, "কারণ লিখুন", "Describe the issue")) },
                    minLines = 3
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitSupportReport("Listing Report", reportReason, targetId)
                        reportTargetListingId = null
                    },
                    enabled = reportReason.isNotBlank()
                ) { Text(L.pick(lang, "জমা দিন", "Submit")) }
            },
            dismissButton = {
                TextButton(onClick = { reportTargetListingId = null }) { Text(L.pick(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}

private fun tabLabel(tab: AppNavTab, lang: AppLanguage): String = when (tab) {
    AppNavTab.HOME -> L.pick(lang, "হোম", "Home")
    AppNavTab.SEARCH -> L.pick(lang, "খুঁজুন", "Search")
    AppNavTab.AI_ASSISTANT -> L.pick(lang, "AI সহায়ক", "AI")
    AppNavTab.PROFILE -> L.pick(lang, "প্রোফাইল", "Profile")
}

private fun tabIcon(tab: AppNavTab, selected: Boolean) = when (tab) {
    AppNavTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AppNavTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
    AppNavTab.AI_ASSISTANT -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    AppNavTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
}
