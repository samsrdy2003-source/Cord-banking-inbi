package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.DEFAULT_CLASS_ID
import com.example.model.DEMO_ACCOUNTS
import com.example.model.DemoAccount
import com.example.model.DevicePlatform
import com.example.model.INBI_HEADER_TEXT
import com.example.model.JoinRequestStatus
import com.example.model.RoleplayRole
import com.example.ui.BankLabUiState
import com.example.ui.components.InbiEmblemLogo
import com.example.ui.theme.BsiEmeraldBright
import com.example.ui.theme.BsiEmeraldDarkContainer
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiEmeraldLightContainer
import com.example.ui.theme.BsiError
import com.example.ui.theme.BsiSuccess
import com.example.ui.theme.BsiSurfaceCardLight
import com.example.ui.theme.BsiSurfaceLight
import com.example.ui.theme.InbiGold
import com.example.ui.theme.InbiGoldContainer
import com.example.ui.theme.InbiGoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun LoginScreen(
    state: BankLabUiState,
    onStaffLogin: (username: String, password: String) -> Unit,
    onLookupClass: (String) -> Unit,
    onSubmitJoinRequest: (name: String, nim: String, enteredAccessKey: String, role: RoleplayRole, platform: DevicePlatform) -> Unit,
    onCreateCustomClass: (code: String, title: String, lecturer: String, initialAccessPassword: String) -> Unit,
    onEnterDosenWorkspace: () -> Unit,
    onClearError: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable(state.isClassDosen) {
        mutableIntStateOf(if (state.isClassDosen) 0 else 0)
    }

    // Staff & Demo Firestore Credential Form State
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // Student Classroom Lock & Join Request Form State
    var classCodeInput by remember(state.activeClassRoom?.classCode) {
        mutableStateOf(state.activeClassRoom?.classCode ?: DEFAULT_CLASS_ID)
    }
    var studentNameInput by remember(state.currentUserDisplayName) {
        mutableStateOf(state.currentUserDisplayName.ifBlank { state.currentUserEmail.substringBefore("@") })
    }
    var nimInput by remember { mutableStateOf("") }
    var accessKeyInput by remember { mutableStateOf("") }
    var showAccessKey by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(RoleplayRole.TELLER) }
    var selectedPlatform by remember { mutableStateOf(DevicePlatform.WEB_KOMPUTER) }

    var showCreateCustom by remember { mutableStateOf(false) }
    var newClassCode by remember { mutableStateOf("") }
    var newSessionTitle by remember { mutableStateOf("Praktikum Dual Core Banking Syariah & Konvensional") }
    var newLecturerName by remember(state.currentUserDisplayName) {
        mutableStateOf(state.currentUserDisplayName.ifBlank { "Dosen / Instruktur Lab INBI" })
    }
    var newClassPassword by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BsiSurfaceLight,
                        BsiEmeraldLightContainer.copy(alpha = 0.72f),
                        BsiSurfaceLight
                    )
                )
            )
            .safeDrawingPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 880.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1140.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    LoginCampusHeroCard(
                        state = state,
                        onSignOut = onSignOut,
                        modifier = Modifier.weight(0.92f)
                    )
                    LoginPortalCard(
                        state = state,
                        selectedTab = selectedTab,
                        onSelectTab = {
                            selectedTab = it
                            onClearError()
                        },
                        username = username,
                        password = password,
                        showPassword = showPassword,
                        onUsernameChange = { username = it; onClearError() },
                        onPasswordChange = { password = it; onClearError() },
                        onToggleShowPassword = { showPassword = !showPassword },
                        onSelectDemo = { account ->
                            username = account.username
                            password = account.password
                            onClearError()
                        },
                        onSubmitStaff = { onStaffLogin(username, password) },
                        onEnterDosenWorkspace = onEnterDosenWorkspace,
                        classCodeInput = classCodeInput,
                        onClassCodeInputChange = { classCodeInput = it.uppercase(); onClearError() },
                        studentNameInput = studentNameInput,
                        onStudentNameInputChange = { studentNameInput = it; onClearError() },
                        nimInput = nimInput,
                        onNimInputChange = { nimInput = it },
                        accessKeyInput = accessKeyInput,
                        onAccessKeyInputChange = { accessKeyInput = it; onClearError() },
                        showAccessKey = showAccessKey,
                        onToggleShowAccessKey = { showAccessKey = !showAccessKey },
                        selectedRole = selectedRole,
                        onSelectRole = { selectedRole = it },
                        selectedPlatform = selectedPlatform,
                        onSelectPlatform = { selectedPlatform = it },
                        onLookupClass = onLookupClass,
                        onSubmitJoinRequest = onSubmitJoinRequest,
                        showCreateCustom = showCreateCustom,
                        onToggleCreateCustom = { showCreateCustom = !showCreateCustom },
                        newClassCode = newClassCode,
                        onNewClassCodeChange = { newClassCode = it.uppercase() },
                        newSessionTitle = newSessionTitle,
                        onNewSessionTitleChange = { newSessionTitle = it },
                        newLecturerName = newLecturerName,
                        onNewLecturerNameChange = { newLecturerName = it },
                        newClassPassword = newClassPassword,
                        onNewClassPasswordChange = { newClassPassword = it },
                        onCreateCustomClass = onCreateCustomClass,
                        modifier = Modifier.weight(1.18f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LoginCampusHeroCard(
                        state = state,
                        onSignOut = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LoginPortalCard(
                        state = state,
                        selectedTab = selectedTab,
                        onSelectTab = {
                            selectedTab = it
                            onClearError()
                        },
                        username = username,
                        password = password,
                        showPassword = showPassword,
                        onUsernameChange = { username = it; onClearError() },
                        onPasswordChange = { password = it; onClearError() },
                        onToggleShowPassword = { showPassword = !showPassword },
                        onSelectDemo = { account ->
                            username = account.username
                            password = account.password
                            onClearError()
                        },
                        onSubmitStaff = { onStaffLogin(username, password) },
                        onEnterDosenWorkspace = onEnterDosenWorkspace,
                        classCodeInput = classCodeInput,
                        onClassCodeInputChange = { classCodeInput = it.uppercase(); onClearError() },
                        studentNameInput = studentNameInput,
                        onStudentNameInputChange = { studentNameInput = it; onClearError() },
                        nimInput = nimInput,
                        onNimInputChange = { nimInput = it },
                        accessKeyInput = accessKeyInput,
                        onAccessKeyInputChange = { accessKeyInput = it; onClearError() },
                        showAccessKey = showAccessKey,
                        onToggleShowAccessKey = { showAccessKey = !showAccessKey },
                        selectedRole = selectedRole,
                        onSelectRole = { selectedRole = it },
                        selectedPlatform = selectedPlatform,
                        onSelectPlatform = { selectedPlatform = it },
                        onLookupClass = onLookupClass,
                        onSubmitJoinRequest = onSubmitJoinRequest,
                        showCreateCustom = showCreateCustom,
                        onToggleCreateCustom = { showCreateCustom = !showCreateCustom },
                        newClassCode = newClassCode,
                        onNewClassCodeChange = { newClassCode = it.uppercase() },
                        newSessionTitle = newSessionTitle,
                        onNewSessionTitleChange = { newSessionTitle = it },
                        newLecturerName = newLecturerName,
                        onNewLecturerNameChange = { newLecturerName = it },
                        newClassPassword = newClassPassword,
                        onNewClassPasswordChange = { newClassPassword = it },
                        onCreateCustomClass = onCreateCustomClass,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginCampusHeroCard(
    state: BankLabUiState,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val room = state.activeClassRoom
    val isUnlocked = room?.appKeyShared == true && room.isPasswordConfigured

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.4.dp, InbiGold)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(BsiEmeraldDeep, Color(0xFF284F42), BsiEmeraldBright)
                    )
                )
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InbiEmblemLogo(size = 86.dp)

            Surface(
                color = InbiGold,
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = Color(0xFF1F1600),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "CORE BANKING SYSTEM • SYARIAH & KONVENSIONAL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F1600)
                    )
                }
            }

            Text(
                text = INBI_HEADER_TEXT,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("university_branding_text")
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.24f))

            // Signed-in Google identity card
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, InbiGold.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = InbiGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.currentUserDisplayName.ifBlank { "Peserta Praktikum INBI" },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = state.currentUserEmail,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = Color(0xFFE0ECE5)
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("login_google_signout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Ganti Akun Google",
                            tint = Color.White
                        )
                    }
                }
            }

            // Active class lock status pill
            Surface(
                color = Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (isUnlocked) Color(0xFFBBF7D0) else InbiGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Kelas ${room?.classCode ?: DEFAULT_CLASS_ID} • " +
                                if (isUnlocked) "KUNCI DIBUKA DOSEN" else "TERKUNCI OLEH DOSEN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) Color(0xFFBBF7D0) else InbiGold
                        )
                    }
                    Text(
                        text = room?.sessionTitle ?: "Praktikum Dual Core Banking Syariah & Konvensional INBI",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                    Text(
                        text = "Pemegang Kunci: ${room?.lecturerName ?: "Dosen Pengampu INBI"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = Color(0xFFD7E8DF)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoginPortalCard(
    state: BankLabUiState,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    username: String,
    password: String,
    showPassword: Boolean,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onToggleShowPassword: () -> Unit,
    onSelectDemo: (DemoAccount) -> Unit,
    onSubmitStaff: () -> Unit,
    onEnterDosenWorkspace: () -> Unit,
    classCodeInput: String,
    onClassCodeInputChange: (String) -> Unit,
    studentNameInput: String,
    onStudentNameInputChange: (String) -> Unit,
    nimInput: String,
    onNimInputChange: (String) -> Unit,
    accessKeyInput: String,
    onAccessKeyInputChange: (String) -> Unit,
    showAccessKey: Boolean,
    onToggleShowAccessKey: () -> Unit,
    selectedRole: RoleplayRole,
    onSelectRole: (RoleplayRole) -> Unit,
    selectedPlatform: DevicePlatform,
    onSelectPlatform: (DevicePlatform) -> Unit,
    onLookupClass: (String) -> Unit,
    onSubmitJoinRequest: (String, String, String, RoleplayRole, DevicePlatform) -> Unit,
    showCreateCustom: Boolean,
    onToggleCreateCustom: () -> Unit,
    newClassCode: String,
    onNewClassCodeChange: (String) -> Unit,
    newSessionTitle: String,
    onNewSessionTitleChange: (String) -> Unit,
    newLecturerName: String,
    onNewLecturerNameChange: (String) -> Unit,
    newClassPassword: String,
    onNewClassPasswordChange: (String) -> Unit,
    onCreateCustomClass: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = BsiSurfaceCardLight),
        border = BorderStroke(1.dp, BsiEmeraldDeep.copy(alpha = 0.22f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = BsiEmeraldLightContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "Keamanan Login Firestore",
                            tint = BsiEmeraldDeep
                        )
                    }
                }
                Column {
                    Text(
                        text = "Masuk Portal Core Banking Lab",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = BsiEmeraldDarkContainer
                    )
                    Text(
                        text = "Validasi kredensial langsung ke database Firestore kelas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = BsiEmeraldLightContainer.copy(alpha = 0.55f),
                contentColor = BsiEmeraldDeep
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { onSelectTab(0) },
                    text = { Text("Petugas & Dosen") },
                    modifier = Modifier.testTag("login_tab_staff")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { onSelectTab(1) },
                    text = { Text("Mahasiswa (Email & Kunci)") },
                    modifier = Modifier.testTag("login_tab_student")
                )
            }

            if (selectedTab == 0) {
                StaffFirestoreLoginSection(
                    state = state,
                    username = username,
                    password = password,
                    showPassword = showPassword,
                    onUsernameChange = onUsernameChange,
                    onPasswordChange = onPasswordChange,
                    onToggleShowPassword = onToggleShowPassword,
                    onSelectDemo = onSelectDemo,
                    onSubmit = onSubmitStaff,
                    onEnterDosenWorkspace = onEnterDosenWorkspace,
                    onSwitchToStudentTab = { onSelectTab(1) }
                )
            } else {
                StudentClassroomLockSection(
                    state = state,
                    classCodeInput = classCodeInput,
                    onClassCodeInputChange = onClassCodeInputChange,
                    studentNameInput = studentNameInput,
                    onStudentNameInputChange = onStudentNameInputChange,
                    nimInput = nimInput,
                    onNimInputChange = onNimInputChange,
                    accessKeyInput = accessKeyInput,
                    onAccessKeyInputChange = onAccessKeyInputChange,
                    showAccessKey = showAccessKey,
                    onToggleShowAccessKey = onToggleShowAccessKey,
                    selectedRole = selectedRole,
                    onSelectRole = onSelectRole,
                    selectedPlatform = selectedPlatform,
                    onSelectPlatform = onSelectPlatform,
                    onLookupClass = onLookupClass,
                    onSubmitJoinRequest = onSubmitJoinRequest,
                    showCreateCustom = showCreateCustom,
                    onToggleCreateCustom = onToggleCreateCustom,
                    newClassCode = newClassCode,
                    onNewClassCodeChange = onNewClassCodeChange,
                    newSessionTitle = newSessionTitle,
                    onNewSessionTitleChange = onNewSessionTitleChange,
                    newLecturerName = newLecturerName,
                    onNewLecturerNameChange = onNewLecturerNameChange,
                    newClassPassword = newClassPassword,
                    onNewClassPasswordChange = onNewClassPasswordChange,
                    onCreateCustomClass = onCreateCustomClass
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffFirestoreLoginSection(
    state: BankLabUiState,
    username: String,
    password: String,
    showPassword: Boolean,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onToggleShowPassword: () -> Unit,
    onSelectDemo: (DemoAccount) -> Unit,
    onSubmit: () -> Unit,
    onEnterDosenWorkspace: () -> Unit,
    onSwitchToStudentTab: () -> Unit
) {
    val room = state.activeClassRoom
    val isStudentApproved = room != null &&
        room.appKeyShared &&
        room.isPasswordConfigured &&
        state.myJoinRequest?.status == JoinRequestStatus.APPROVED.code &&
        state.myJoinRequest.verifiedKeyHash == room.accessKeyHash

    if (!state.isClassDosen && !isStudentApproved) {
        Surface(
            color = InbiGoldContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, InbiGold)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Kunci Kelas Diperlukan untuk Mahasiswa",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InbiGoldDeep
                )
                Text(
                    text = "Mahasiswa harus memasukkan sandi kunci dari Dosen dan mendapat ACC pada tab \"Mahasiswa (Email & Kunci)\" sebelum masuk menggunakan akun peran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF451A03)
                )
                OutlinedButton(
                    onClick = onSwitchToStudentTab,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buka Tab Mahasiswa (Email & Kunci)")
                }
            }
        }
    }

    OutlinedTextField(
        value = username,
        onValueChange = onUsernameChange,
        label = { Text("Nama Pengguna") },
        placeholder = { Text("Contoh: cs_inbi, teller_inbi, dosen_pbs") },
        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("login_username_input")
    )

    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text("Kata Sandi") },
        placeholder = { Text("Masukkan kata sandi akun lab") },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = onToggleShowPassword) {
                Icon(
                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = "Ubah visibilitas kata sandi"
                )
            }
        },
        singleLine = true,
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        isError = state.loginError != null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("login_password_input")
    )

    if (state.loginError != null) {
        Surface(
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
        ) {
            Text(
                text = state.loginError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
                    .testTag("login_error_banner")
            )
        }
    }

    Button(
        onClick = onSubmit,
        enabled = !state.isValidatingLogin && !state.isLoadingClassroom,
        colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("login_submit_button")
    ) {
        if (state.isValidatingLogin) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Memvalidasi ke Firestore...", style = MaterialTheme.typography.titleSmall)
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Login,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Masuk ke Core Banking Lab",
                style = MaterialTheme.typography.titleSmall
            )
        }
    }

    if (state.isClassDosen) {
        OutlinedButton(
            onClick = onEnterDosenWorkspace,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, BsiEmeraldDeep),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("dosen_quick_enter_button")
        ) {
            Icon(
                imageVector = Icons.Filled.AdminPanelSettings,
                contentDescription = null,
                tint = BsiEmeraldDeep,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Masuk Langsung ke Panel Kunci & ACC Dosen",
                color = BsiEmeraldDeep,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    HorizontalDivider()

    Surface(
        color = BsiSurfaceLight,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, InbiGold.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = InbiGoldDeep,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Akun Demo Praktikum (Klik untuk isi otomatis)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BsiEmeraldDarkContainer
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DEMO_ACCOUNTS.forEach { account ->
                    val selected = username.trim().equals(account.username, ignoreCase = true) &&
                        password == account.password
                    Surface(
                        onClick = { onSelectDemo(account) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) BsiEmeraldDeep else BsiSurfaceCardLight,
                        border = BorderStroke(
                            1.dp,
                            if (selected) InbiGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.testTag("demo_account_${account.username}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = if (selected) InbiGold else InbiGoldContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = account.role.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = InbiGoldDeep,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = account.username,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else BsiEmeraldDarkContainer
                                )
                                Text(
                                    text = "pass: ${account.password}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (selected) Color(0xFFD7E8DF) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentClassroomLockSection(
    state: BankLabUiState,
    classCodeInput: String,
    onClassCodeInputChange: (String) -> Unit,
    studentNameInput: String,
    onStudentNameInputChange: (String) -> Unit,
    nimInput: String,
    onNimInputChange: (String) -> Unit,
    accessKeyInput: String,
    onAccessKeyInputChange: (String) -> Unit,
    showAccessKey: Boolean,
    onToggleShowAccessKey: () -> Unit,
    selectedRole: RoleplayRole,
    onSelectRole: (RoleplayRole) -> Unit,
    selectedPlatform: DevicePlatform,
    onSelectPlatform: (DevicePlatform) -> Unit,
    onLookupClass: (String) -> Unit,
    onSubmitJoinRequest: (String, String, String, RoleplayRole, DevicePlatform) -> Unit,
    showCreateCustom: Boolean,
    onToggleCreateCustom: () -> Unit,
    newClassCode: String,
    onNewClassCodeChange: (String) -> Unit,
    newSessionTitle: String,
    onNewSessionTitleChange: (String) -> Unit,
    newLecturerName: String,
    onNewLecturerNameChange: (String) -> Unit,
    newClassPassword: String,
    onNewClassPasswordChange: (String) -> Unit,
    onCreateCustomClass: (String, String, String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Class, contentDescription = null, tint = BsiEmeraldDeep)
            Text(
                text = "1. Cek Kode Kelas & Status Kunci Dosen",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = classCodeInput,
                onValueChange = onClassCodeInputChange,
                label = { Text("Kode Kelas dari Dosen") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("lobby_class_code_input")
            )
            Button(
                onClick = { onLookupClass(classCodeInput) },
                colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("lobby_check_class_button")
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cek")
            }
        }

        if (state.isLoadingClassroom) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text("Memeriksa status kunci kelas dari Firestore...", style = MaterialTheme.typography.bodySmall)
            }
        }

        if (state.classroomError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = state.classroomError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        state.activeClassRoom?.let { room ->
            val isKeyUnlocked = room.appKeyShared && room.isPasswordConfigured
            val existingReq = state.myJoinRequest
            val reqStatus = JoinRequestStatus.fromCode(existingReq?.status)
            val passwordRotatedOut = existingReq != null &&
                reqStatus == JoinRequestStatus.APPROVED &&
                (!isKeyUnlocked || existingReq.verifiedKeyHash != room.accessKeyHash)

            if (!state.isClassDosen) {
                if (!isKeyUnlocked) {
                    Surface(
                        color = BsiSurfaceLight,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, BsiError.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Aplikasi Dikunci Dosen",
                                tint = BsiError,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Aplikasi Sedang Dikunci oleh Dosen",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = BsiError
                            )
                            Text(
                                text = "Kunci & sandi dipegang sepenuhnya oleh ${room.lecturerName}. Tunggu hingga Dosen membuka kunci dan membagikan sandinya.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(onClick = { onLookupClass(classCodeInput) }) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cek Status Kunci")
                            }
                        }
                    }
                } else {
                    if (passwordRotatedOut) {
                        Surface(
                            color = InbiGoldContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, InbiGold)
                        ) {
                            Text(
                                text = "Sandi kunci aplikasi telah diganti oleh Dosen. Masukkan sandi terbaru di bawah ini untuk verifikasi ulang.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InbiGoldDeep,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (existingReq != null && reqStatus == JoinRequestStatus.PENDING &&
                        existingReq.verifiedKeyHash == room.accessKeyHash
                    ) {
                        Surface(
                            color = InbiGoldContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, InbiGold)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = InbiGoldDeep)
                                Text(
                                    text = "Sandi Cocok • Menunggu ACC Dosen",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Permintaan masuk dari ${existingReq.devicePlatform} (${RoleplayRole.fromCode(existingReq.requestedRole).label}) sudah dikirim ke ${room.lecturerName}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (existingReq != null && reqStatus == JoinRequestStatus.REJECTED) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = BsiError)
                                Text(
                                    text = "Permintaan sebelumnya ditolak${if (existingReq.reviewerNote.isNotBlank()) ": ${existingReq.reviewerNote}" else ""}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = "2. Masukkan Sandi dari Dosen & Ajukan Izin",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = accessKeyInput,
                        onValueChange = onAccessKeyInputChange,
                        label = { Text("Sandi Kunci Aplikasi dari Dosen *") },
                        placeholder = { Text("Masukkan sandi yang dibagikan Dosen") },
                        leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = InbiGoldDeep) },
                        trailingIcon = {
                            IconButton(onClick = onToggleShowAccessKey) {
                                Icon(
                                    imageVector = if (showAccessKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Tampilkan sandi"
                                )
                            }
                        },
                        visualTransformation = if (showAccessKey) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_access_key_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = studentNameInput,
                            onValueChange = onStudentNameInputChange,
                            label = { Text("Nama Mahasiswa") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("lobby_student_name_input")
                        )
                        OutlinedTextField(
                            value = nimInput,
                            onValueChange = onNimInputChange,
                            label = { Text("NIM") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.7f)
                                .testTag("lobby_nim_input")
                        )
                    }

                    Text(
                        text = "Perangkat yang Digunakan:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DevicePlatform.entries.forEach { platform ->
                            FilterChip(
                                selected = selectedPlatform == platform,
                                onClick = { onSelectPlatform(platform) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (platform == DevicePlatform.ANDROID) Icons.Filled.PhoneAndroid else Icons.Filled.LaptopMac,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(platform.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BsiEmeraldDeep,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = InbiGold
                                )
                            )
                        }
                    }

                    Text(
                        text = "Peran Roleplay di Lab Bank:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RoleplayRole.entries.forEach { role ->
                            FilterChip(
                                selected = selectedRole == role,
                                onClick = { onSelectRole(role) },
                                label = { Text("${role.badge} • ${role.label}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BsiEmeraldDeep,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSubmitJoinRequest(
                                studentNameInput,
                                nimInput,
                                accessKeyInput,
                                selectedRole,
                                selectedPlatform
                            )
                        },
                        enabled = !state.isSubmittingRequest,
                        colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("lobby_submit_join_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.isSubmittingRequest) "Memverifikasi Sandi..." else "Verifikasi Sandi & Ajukan Izin Dosen",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        HorizontalDivider()

        TextButton(
            onClick = onToggleCreateCustom,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (showCreateCustom) "Tutup Form Ruang Kelas Baru" else "Buat Ruang Kelas Baru (Untuk Dosen / Asisten)"
            )
        }

        if (showCreateCustom) {
            OutlinedTextField(
                value = newClassCode,
                onValueChange = onNewClassCodeChange,
                label = { Text("Kode Kelas Baru (cth: INBI-PBS-4A)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newSessionTitle,
                onValueChange = onNewSessionTitleChange,
                label = { Text("Judul Sesi Praktikum") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newLecturerName,
                onValueChange = onNewLecturerNameChange,
                label = { Text("Nama Dosen / Pemegang Kunci") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newClassPassword,
                onValueChange = onNewClassPasswordChange,
                label = { Text("Sandi Kunci Kelas (min 4 karakter, opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onCreateCustomClass(newClassCode, newSessionTitle, newLecturerName, newClassPassword)
                },
                colors = ButtonDefaults.buttonColors(containerColor = InbiGoldDeep),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buat & Kelola Ruang Kelas Ini")
            }
        }
    }
}
