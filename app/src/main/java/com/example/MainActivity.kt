package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreClassRepository
import com.example.data.ShariaAiRepository
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutWithCleanup
import com.example.model.BankSystemMode
import com.example.model.BankUiModule
import com.example.model.PRIMARY_DOSEN_EMAIL
import com.example.ui.BankLabUiState
import com.example.ui.BankLabViewModel
import com.example.ui.components.BosmAuthorizationDialog
import com.example.ui.components.ConvStrukValidasiDialog
import com.example.ui.components.InbiCampusHeaderBanner
import com.example.ui.components.InbiEmblemLogo
import com.example.ui.components.StrukValidasiDialog
import com.example.ui.screens.AccountOfficerScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackOfficeScreen
import com.example.ui.screens.CustomerServiceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ShariaAiScreen
import com.example.ui.screens.TellerScreen
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiSurfaceCardLight
import com.example.ui.theme.InbiGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KonvContainer
import com.example.ui.theme.KonvPrimary
import com.example.ui.theme.MiniBankInbiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MiniBankInbiTheme(darkTheme = false) {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = this
        )
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        val email = user.email.orEmpty()
        val displayName = user.displayName.orEmpty()
        val isPrimaryDosen = user.isEmailVerified && email.equals(PRIMARY_DOSEN_EMAIL, ignoreCase = true)

        key(uid) {
            val viewModel: BankLabViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        BankLabViewModel(
                            classRepo = FirestoreClassRepository(db, auth, app),
                            aiRepository = ShariaAiRepository(),
                            currentUserId = uid,
                            currentUserEmail = email,
                            currentUserDisplayName = displayName,
                            isPrimaryDosen = isPrimaryDosen
                        )
                    }
                }
            )
            MiniBankAppRoot(viewModel = viewModel)
        }
    }
}

@Composable
fun MiniBankAppRoot(viewModel: BankLabViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val handleSignOut: () -> Unit = {
        signOutWithCleanup(
            credentialManager = credentialManager,
            scope = scope,
            beforeFirebaseSignOut = { viewModel.cancelActiveListeners() }
        )
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (!state.isInRoleplayWorkspace) {
        LoginScreen(
            state = state,
            onStaffLogin = viewModel::loginWithFirestoreCredentials,
            onLookupClass = viewModel::lookupAndWatchClassRoom,
            onSubmitJoinRequest = viewModel::submitJoinRequest,
            onCreateCustomClass = viewModel::createCustomClassRoom,
            onEnterDosenWorkspace = viewModel::enterDosenWorkspace,
            onClearError = viewModel::clearLoginError,
            onSignOut = handleSignOut
        )
    } else {
        BackHandler(enabled = state.selectedModule != BankUiModule.DASHBOARD) {
            viewModel.selectModule(BankUiModule.DASHBOARD)
        }

        val urgentCount = (if (state.isClassDosen) state.pendingJoinCount else 0) + state.pendingBosmCount
        val activeAccent = if (state.selectedBankMode == BankSystemMode.SYARIAH) BsiEmeraldDeep else KonvPrimary

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = BsiSurfaceCardLight,
                            tonalElevation = 4.dp
                        ) {
                            BankUiModule.entries.forEach { module ->
                                val selected = state.selectedModule == module
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectModule(module) },
                                    icon = {
                                        if (module == BankUiModule.BACK_OFFICE && urgentCount > 0) {
                                            BadgedBox(badge = { Badge { Text("$urgentCount") } }) {
                                                Icon(moduleIcon(module), contentDescription = module.label)
                                            }
                                        } else {
                                            Icon(moduleIcon(module), contentDescription = module.label)
                                        }
                                    },
                                    label = { Text(text = module.shortLabel, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = activeAccent,
                                        selectedTextColor = activeAccent,
                                        indicatorColor = if (state.selectedBankMode == BankSystemMode.SYARIAH) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else KonvContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${module.name}")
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
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = BsiSurfaceCardLight,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding(),
                            header = {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    InbiEmblemLogo(size = 46.dp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = state.activeClassRoom?.classCode ?: "INBI LAB",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = activeAccent
                                    )
                                }
                            }
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            BankUiModule.entries.forEach { module ->
                                val selected = state.selectedModule == module
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectModule(module) },
                                    icon = {
                                        if (module == BankUiModule.BACK_OFFICE && urgentCount > 0) {
                                            BadgedBox(badge = { Badge { Text("$urgentCount") } }) {
                                                Icon(moduleIcon(module), contentDescription = module.label)
                                            }
                                        } else {
                                            Icon(moduleIcon(module), contentDescription = module.label)
                                        }
                                    },
                                    label = { Text(module.shortLabel) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = activeAccent,
                                        selectedTextColor = activeAccent,
                                        indicatorColor = if (state.selectedBankMode == BankSystemMode.SYARIAH) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else KonvContainer
                                    ),
                                    modifier = Modifier.testTag("rail_${module.name}")
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = viewModel::returnToLoginScreen,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("rail_switch_account_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = "Ganti akun peran / kembali ke Login",
                                    tint = activeAccent
                                )
                            }
                            IconButton(
                                onClick = handleSignOut,
                                modifier = Modifier
                                    .padding(bottom = 12.dp)
                                    .size(48.dp)
                                    .testTag("rail_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Keluar akun Google",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1280.dp)
                        ) {
                            DashboardHeaderBar(
                                state = state,
                                onSelectBankMode = viewModel::selectBankMode,
                                onSwitchAccount = viewModel::returnToLoginScreen,
                                onLogout = handleSignOut
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                when (state.selectedModule) {
                                    BankUiModule.DASHBOARD -> DashboardScreen(
                                        state = state,
                                        onNavigate = viewModel::selectModule,
                                        onViewReceipt = viewModel::showReceipt,
                                        onViewConvReceipt = viewModel::showConvReceipt,
                                        onSwitchDosenRole = viewModel::switchDosenPreviewRole
                                    )
                                    BankUiModule.CS -> CustomerServiceScreen(
                                        state = state,
                                        onOpenAccount = viewModel::openCustomerAccount,
                                        onOpenConvAccount = viewModel::openConvCustomerAccount
                                    )
                                    BankUiModule.TELLER -> TellerScreen(
                                        state = state,
                                        onSubmitTellerTx = viewModel::submitTellerTransaction,
                                        onSubmitConvTellerTx = viewModel::submitConvTellerTransaction,
                                        onViewReceipt = viewModel::showReceipt,
                                        onViewConvReceipt = viewModel::showConvReceipt
                                    )
                                    BankUiModule.AO -> AccountOfficerScreen(
                                        state = state,
                                        onSubmitDisbursement = viewModel::submitMurabahahDisbursement,
                                        onPayInstallment = viewModel::payMurabahahInstallment,
                                        onSubmitConvCredit = viewModel::submitConvCreditDisbursement,
                                        onPayConvInstallment = viewModel::payConvCreditInstallment
                                    )
                                    BankUiModule.BACK_OFFICE -> BackOfficeScreen(
                                        state = state,
                                        onSelectFilter = viewModel::setJournalFilter,
                                        onResetLabData = viewModel::resetLabData,
                                        onReviewStudent = viewModel::approveOrRejectStudent,
                                        onApproveAllPending = viewModel::approveAllPendingStudents,
                                        onReviewRemoteBosm = viewModel::reviewRemoteBosm,
                                        onUpdateClassSettings = viewModel::updateClassRoomSettings,
                                        onSaveDosenAccessLock = viewModel::saveDosenAccessLock,
                                        onNotify = viewModel::showMessage
                                    )
                                    BankUiModule.AI_ASSISTANT -> ShariaAiScreen(
                                        state = state,
                                        onSendQuery = viewModel::askShariaAi,
                                        onDismissError = viewModel::clearAiError,
                                        onUpdateRegulationSearch = viewModel::updateRegulationSearch,
                                        onSelectRegulationCategory = viewModel::selectRegulationCategory,
                                        onSaveRegulation = viewModel::saveRegulation
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        state.pendingBosmAction?.let { pending ->
            BosmAuthorizationDialog(
                pendingAction = pending,
                errorText = state.bosmError,
                onAuthorize = viewModel::authorizeBosm,
                onSendOnlineRequest = viewModel::sendBosmRequestOnline,
                onDismiss = viewModel::dismissBosmDialog
            )
        }

        state.activeReceipt?.let { receiptTx ->
            StrukValidasiDialog(
                transaction = receiptTx,
                onDismiss = viewModel::dismissReceipt
            )
        }

        state.activeConvReceipt?.let { convReceiptTx ->
            ConvStrukValidasiDialog(
                transaction = convReceiptTx,
                onDismiss = viewModel::dismissConvReceipt
            )
        }
    }
}

@Composable
private fun DashboardHeaderBar(
    state: BankLabUiState,
    onSelectBankMode: (BankSystemMode) -> Unit,
    onSwitchAccount: () -> Unit,
    onLogout: () -> Unit
) {
    val user = state.loggedInUser ?: return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        InbiCampusHeaderBanner(
            trailingContent = {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, InbiGold.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Column {
                            Text(
                                text = "${user.role.badge} • ${state.activeClassRoom?.classCode ?: "LAB"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = InbiGold
                            )
                            Text(
                                text = user.username,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = Color.White
                            )
                        }
                        IconButton(
                            onClick = onSwitchAccount,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("header_switch_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = "Ganti akun peran / kembali ke Login",
                                tint = InbiGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("header_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Keluar dari sesi ${user.username}",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        )

        // Separated Dual Core Banking Mode Switcher (Bank Syariah vs Bank Konvensional)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BankSystemMode.entries.forEach { mode ->
                val isSelected = state.selectedBankMode == mode
                val container = if (mode == BankSystemMode.SYARIAH) {
                    if (isSelected) BsiEmeraldDeep else BsiSurfaceCardLight
                } else {
                    if (isSelected) KonvPrimary else BsiSurfaceCardLight
                }
                val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                val borderColor = if (mode == BankSystemMode.SYARIAH) {
                    BsiEmeraldDeep.copy(alpha = if (isSelected) 1f else 0.35f)
                } else {
                    KonvPrimary.copy(alpha = if (isSelected) 1f else 0.35f)
                }

                Surface(
                    onClick = { onSelectBankMode(mode) },
                    shape = RoundedCornerShape(14.dp),
                    color = container,
                    border = BorderStroke(1.2.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mode_switch_${mode.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (mode == BankSystemMode.SYARIAH) Icons.Filled.Mosque else Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = if (isSelected) InbiGold else borderColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (mode == BankSystemMode.SYARIAH) "Bank Syariah" else "Bank Konvensional",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun moduleIcon(module: BankUiModule): ImageVector = when (module) {
    BankUiModule.DASHBOARD -> Icons.Filled.Dashboard
    BankUiModule.CS -> Icons.Filled.PersonAdd
    BankUiModule.TELLER -> Icons.Filled.PointOfSale
    BankUiModule.AO -> Icons.Filled.RequestQuote
    BankUiModule.BACK_OFFICE -> Icons.Filled.Book
    BankUiModule.AI_ASSISTANT -> Icons.Filled.AutoAwesome
}
