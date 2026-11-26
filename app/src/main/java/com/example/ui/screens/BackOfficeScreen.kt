package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.BankFormatters
import com.example.model.BankSystemMode
import com.example.model.DemoRole
import com.example.model.JournalModule
import com.example.model.JoinRequestDoc
import com.example.model.JoinRequestStatus
import com.example.model.RemoteBosmRequest
import com.example.model.RoleplayRole
import com.example.model.SHARED_APP_URL
import com.example.model.buildWhatsAppInviteMessage
import com.example.ui.BankLabUiState
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiEmeraldLightContainer
import com.example.ui.theme.BsiError
import com.example.ui.theme.BsiSuccess
import com.example.ui.theme.InbiGold
import com.example.ui.theme.InbiGoldContainer
import com.example.ui.theme.InbiGoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KonvContainer
import com.example.ui.theme.KonvPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackOfficeScreen(
    state: BankLabUiState,
    onSelectFilter: (JournalModule) -> Unit,
    onResetLabData: (modeOnly: BankSystemMode?) -> Unit,
    onReviewStudent: (studentUid: String, status: JoinRequestStatus, role: RoleplayRole, note: String) -> Unit,
    onApproveAllPending: () -> Unit,
    onReviewRemoteBosm: (requestId: String, approve: Boolean) -> Unit,
    onUpdateClassSettings: (
        sessionTitle: String,
        lecturerName: String,
        activeScenario: String,
        appDownloadLink: String,
        approvalRequired: Boolean,
        roleplayOpen: Boolean
    ) -> String?,
    onSaveDosenAccessLock: (
        newPlainPassword: String?,
        keyHint: String,
        appKeyShared: Boolean
    ) -> String?,
    onNotify: (String) -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }
    val isDosen = state.isClassDosen
    val canReviewBosm = isDosen || state.loggedInUser?.role == DemoRole.SUPERVISOR
    val isSyariah = state.selectedBankMode == BankSystemMode.SYARIAH
    val accentColor = if (isSyariah) BsiEmeraldDeep else KonvPrimary

    val filteredSyariahJournals = remember(state.journalEntries, state.journalFilter) {
        if (state.journalFilter == JournalModule.SEMUA) state.journalEntries
        else state.journalEntries.filter { it.module == state.journalFilter }
    }
    val filteredConvJournals = remember(state.convJournals, state.journalFilter) {
        if (state.journalFilter == JournalModule.SEMUA) state.convJournals
        else state.convJournals.filter { it.module == state.journalFilter }
    }

    val isBalanced = if (isSyariah) state.isJournalBalanced else state.isConvJournalBalanced
    val totalDebit = if (isSyariah) state.totalDebit else state.totalConvDebit
    val totalCredit = if (isSyariah) state.totalCredit else state.totalConvCredit

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canReviewBosm && state.pendingBosmCount > 0) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                OnlineBosmQueueCard(
                    requests = state.bosmRequests.filter { it.status == "PENDING" },
                    onReviewRemoteBosm = onReviewRemoteBosm
                )
            }
        }

        if (isDosen) {
            item {
                if (!canReviewBosm || state.pendingBosmCount == 0) Spacer(modifier = Modifier.height(4.dp))
                DosenClassroomControlCard(
                    state = state,
                    onReviewStudent = onReviewStudent,
                    onApproveAllPending = onApproveAllPending,
                    onUpdateClassSettings = onUpdateClassSettings,
                    onSaveDosenAccessLock = onSaveDosenAccessLock,
                    onNotify = onNotify
                )
            }
        }

        item {
            if (!isDosen && state.pendingBosmCount == 0) Spacer(modifier = Modifier.height(4.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Book, contentDescription = null, tint = accentColor)
                            Column {
                                Text(
                                    text = if (isSyariah) "Jurnal Umum PSAK Syariah" else "Jurnal Umum SAK Konvensional",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                                Text(
                                    text = "Double-Entry Accounting Otomatis (Debit = Kredit)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            color = if (isBalanced) Color(0xFFD1FAE5) else Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBalanced) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                    contentDescription = "Status Neraca",
                                    tint = if (isBalanced) BsiSuccess else BsiError,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isBalanced) "BALANCE" else "UNBALANCED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (isBalanced) Color(0xFF065F46) else BsiError
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Total Debit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = BankFormatters.formatRupiah(totalDebit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Total Kredit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = BankFormatters.formatRupiah(totalCredit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = InbiGoldDeep
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JournalModule.entries.forEach { mod ->
                            FilterChip(
                                selected = state.journalFilter == mod,
                                onClick = { onSelectFilter(mod) },
                                label = { Text(mod.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentColor,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    if (isDosen) {
                        Button(
                            onClick = { showResetConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = BsiError),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_lab_data_button")
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset Data Praktikum (Mode Dosen)")
                        }
                    } else {
                        Surface(
                            color = InbiGoldContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = InbiGoldDeep, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Kendali kunci sandi aplikasi, persetujuan mahasiswa, undangan Grup WA, & reset data aktif khusus di perangkat Dosen.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InbiGoldDeep
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(color = accentColor, shape = RoundedCornerShape(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSyariah) "COA & Akun PSAK Syariah" else "COA & Akun SAK Konvensional",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1.3f)
                    )
                    Text(
                        text = "Debit",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.7f)
                    )
                    Text(
                        text = "Kredit",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        }

        if (isSyariah) {
            items(filteredSyariahJournals, key = { it.id }) { entry ->
                JournalRowCard(
                    accountCode = entry.accountCode,
                    accountName = entry.accountName,
                    description = entry.description,
                    debit = entry.debit,
                    credit = entry.credit,
                    refAndModule = "${entry.refNo} • ${entry.module.label}",
                    meta = "${entry.createdBy} • ${entry.timestamp}",
                    accentColor = BsiEmeraldDeep,
                    codeBg = BsiEmeraldLightContainer
                )
            }
        } else {
            items(filteredConvJournals, key = { it.id }) { entry ->
                JournalRowCard(
                    accountCode = entry.accountCode,
                    accountName = entry.accountName,
                    description = entry.description,
                    debit = entry.debit,
                    credit = entry.credit,
                    refAndModule = "${entry.refNo} • ${entry.module.label}",
                    meta = "${entry.createdBy} • ${entry.timestamp}",
                    accentColor = KonvPrimary,
                    codeBg = KonvContainer
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            icon = { Icon(Icons.Filled.Balance, contentDescription = null, tint = BsiError) },
            title = { Text("Reset Data Praktikum Kelas?") },
            text = {
                Text(
                    "Pilih apakah ingin me-reset ${state.selectedBankMode.label} saja atau me-reset kedua unit (Bank Syariah & Bank Konvensional) ke data simulasi awal. Kunci sandi & daftar izin mahasiswa tetap aman."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetLabData(null)
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BsiError)
                ) {
                    Text("Reset Semua Unit")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { showResetConfirm = false }) { Text("Batal") }
                    OutlinedButton(
                        onClick = {
                            onResetLabData(state.selectedBankMode)
                            showResetConfirm = false
                        }
                    ) {
                        Text(if (isSyariah) "Unit Syariah Saja" else "Unit Konvensional Saja")
                    }
                }
            }
        )
    }
}

@Composable
private fun OnlineBosmQueueCard(
    requests: List<RemoteBosmRequest>,
    onReviewRemoteBosm: (requestId: String, approve: Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = InbiGoldContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.5.dp, InbiGold)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = InbiGoldDeep)
                Text(
                    text = "Antrean Otorisasi Supervisor Online (${requests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InbiGoldDeep
                )
            }

            requests.forEach { req ->
                val isConv = req.bankMode == BankSystemMode.KONVENSIONAL.name
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, InbiGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "[${if (isConv) "KONVENSIONAL" else "SYARIAH"}] ${req.actionType.replace('_', ' ')} • ${BankFormatters.formatRupiah(req.amount)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isConv) KonvPrimary else BsiEmeraldDeep
                        )
                        Text(
                            text = "Pengaju: ${req.requestedByName} (${req.requestedByEmail})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(text = req.summary, style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onReviewRemoteBosm(req.requestId, false) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = BsiError)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tolak", color = BsiError)
                            }
                            Button(
                                onClick = { onReviewRemoteBosm(req.requestId, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isConv) KonvPrimary else BsiEmeraldDeep),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ACC")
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
private fun DosenClassroomControlCard(
    state: BankLabUiState,
    onReviewStudent: (String, JoinRequestStatus, RoleplayRole, String) -> Unit,
    onApproveAllPending: () -> Unit,
    onUpdateClassSettings: (String, String, String, String, Boolean, Boolean) -> String?,
    onSaveDosenAccessLock: (String?, String, Boolean) -> String?,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val room = state.activeClassRoom ?: return

    // Lock & Password State (held exclusively by Lecturer)
    var newAccessKeyInput by remember(state.dosenPlainAccessKey) { mutableStateOf("") }
    var showKeyText by remember { mutableStateOf(false) }
    var keyHintInput by remember(room.accessKeyHint) { mutableStateOf(room.accessKeyHint) }
    var appKeyShared by remember(room.appKeyShared) { mutableStateOf(room.appKeyShared) }
    var includeKeyInWa by remember { mutableStateOf(true) }
    var lockError by remember { mutableStateOf<String?>(null) }

    // Class Info & WA Settings
    var sessionTitle by remember(room.sessionTitle) { mutableStateOf(room.sessionTitle) }
    var lecturerName by remember(room.lecturerName) { mutableStateOf(room.lecturerName) }
    var activeScenario by remember(room.activeScenario) { mutableStateOf(room.activeScenario) }
    var appDownloadLink by remember(room.appDownloadLink) { mutableStateOf(room.appDownloadLink.ifBlank { SHARED_APP_URL }) }
    var approvalRequired by remember(room.approvalRequired) { mutableStateOf(room.approvalRequired) }
    var roleplayOpen by remember(room.roleplayOpen) { mutableStateOf(room.roleplayOpen) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val effectivePlainKey = newAccessKeyInput.trim().ifBlank { state.dosenPlainAccessKey }
    val waMessage = buildWhatsAppInviteMessage(
        classRoom = room.copy(
            sessionTitle = sessionTitle,
            lecturerName = lecturerName,
            activeScenario = activeScenario,
            appDownloadLink = appDownloadLink
        ),
        plainAccessKeyForWa = if (includeKeyInWa && appKeyShared && effectivePlainKey.isNotBlank()) effectivePlainKey else null
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, InbiGold)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

            // SECTION 0: KUNCI APLIKASI & SANDI AKSES MILIK DOSEN
            Surface(
                color = if (room.appKeyShared && room.isPasswordConfigured) {
                    BsiEmeraldLightContainer.copy(alpha = 0.72f)
                } else {
                    InbiGoldContainer.copy(alpha = 0.7f)
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.2.dp,
                    if (room.appKeyShared && room.isPasswordConfigured) BsiEmeraldDeep else InbiGold
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                tint = if (room.appKeyShared && room.isPasswordConfigured) BsiEmeraldDeep else InbiGoldDeep
                            )
                            Column {
                                Text(
                                    text = "Kunci Aplikasi & Sandi Akses (Milik Dosen)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Mahasiswa di laptop/komputer baru bisa masuk setelah Anda buka kunci & membagikan sandinya.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            color = if (room.appKeyShared && room.isPasswordConfigured) BsiEmeraldDeep else InbiGoldDeep,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (room.appKeyShared && room.isPasswordConfigured) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (room.appKeyShared && room.isPasswordConfigured) "TERBUKA" else "TERKUNCI",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (state.dosenPlainAccessKey.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Sandi Aktif Tersimpan di Perangkat Dosen:", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = state.dosenPlainAccessKey,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = BsiEmeraldDeep
                                    )
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(state.dosenPlainAccessKey))
                                    onNotify("Sandi akses disalin ke clipboard!")
                                }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Salin sandi")
                                }
                            }
                        }
                    } else if (room.isPasswordConfigured) {
                        Text(
                            text = "Sandi kunci sudah aktif di server (tersimpan sebagai hash terenkripsi). Isi kolom di bawah jika ingin mengganti sandi baru.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Belum ada sandi kunci yang diatur. Tetapkan sandi minimal 4 karakter agar mahasiswa bisa memverifikasi akses.",
                            style = MaterialTheme.typography.labelSmall,
                            color = BsiError,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedTextField(
                        value = newAccessKeyInput,
                        onValueChange = { newAccessKeyInput = it; lockError = null },
                        label = {
                            Text(if (room.isPasswordConfigured) "Ganti Sandi Kunci Baru (Opsional)" else "Tetapkan Sandi Kunci Aplikasi *")
                        },
                        placeholder = { Text("Misal: inbipbs2026 (minimal 4 karakter)") },
                        singleLine = true,
                        visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKeyText = !showKeyText }) {
                                Icon(if (showKeyText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Lihat sandi")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("dosen_access_key_input")
                    )

                    OutlinedTextField(
                        value = keyHintInput,
                        onValueChange = { keyHintInput = it; lockError = null },
                        label = { Text("Petunjuk / Catatan Sandi (Opsional)") },
                        placeholder = { Text("Contoh: Sandi diumumkan Dosen saat kelas dimulai") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Buka Kunci Aplikasi & Izinkan Mahasiswa Masuk",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Jika dimatikan atau sandi diganti, akses semua mahasiswa otomatis terkunci.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = appKeyShared,
                            onCheckedChange = { appKeyShared = it; lockError = null },
                            modifier = Modifier.testTag("dosen_app_lock_switch")
                        )
                    }

                    if (lockError != null) {
                        Text(text = lockError!!, style = MaterialTheme.typography.bodySmall, color = BsiError)
                    }

                    Button(
                        onClick = {
                            val err = onSaveDosenAccessLock(
                                newAccessKeyInput.trim().ifBlank { null },
                                keyHintInput.trim(),
                                appKeyShared
                            )
                            lockError = err
                            if (err == null) newAccessKeyInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dosen_save_access_lock_button")
                    ) {
                        Icon(if (appKeyShared) Icons.Filled.LockOpen else Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (appKeyShared) "Simpan Sandi & Buka Kunci Kelas" else "Simpan & Kunci Aplikasi")
                    }
                }
            }

            HorizontalDivider()

            // SECTION 1: PERSETUJUAN IZIN MAHASISWA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.HowToReg, contentDescription = null, tint = InbiGoldDeep)
                    Column {
                        Text(
                            text = "Izin Masuk Mahasiswa (${state.pendingJoinCount} Menunggu)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ACC mahasiswa yang sudah lolos verifikasi sandi dari Laptop/Web/HP",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (state.pendingJoinCount > 0) {
                    Button(
                        onClick = onApproveAllPending,
                        colors = ButtonDefaults.buttonColors(containerColor = BsiSuccess),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("ACC Semua", style = MaterialTheme.typography.labelSmall) }
                }
            }

            if (state.joinRequests.isEmpty()) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = "Belum ada mahasiswa yang mengajukan izin di kelas ${room.classCode}. Buka kunci di atas dan bagikan undangan ke Grup WA.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                state.joinRequests.forEach { req ->
                    StudentApprovalItem(
                        req = req,
                        onApprove = { role ->
                            onReviewStudent(req.userId, JoinRequestStatus.APPROVED, role, "Disetujui untuk sesi roleplay kelas")
                        },
                        onReject = {
                            onReviewStudent(req.userId, JoinRequestStatus.REJECTED, RoleplayRole.fromCode(req.assignedRole), "Silakan cek peran & ajukan ulang")
                        }
                    )
                }
            }

            HorizontalDivider()

            // SECTION 2: PENGATURAN KELAS & BAGIKAN KE GRUP WHATSAPP
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Group, contentDescription = null, tint = BsiEmeraldDeep)
                Text(
                    text = "Pengaturan Kelas & Bagikan ke Grup WA",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = sessionTitle,
                onValueChange = { sessionTitle = it; errorMsg = null },
                label = { Text("Judul Sesi / Mata Kuliah") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = lecturerName,
                onValueChange = { lecturerName = it; errorMsg = null },
                label = { Text("Nama Dosen Pengampu") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = activeScenario,
                onValueChange = { activeScenario = it; errorMsg = null },
                label = { Text("Instruksi Skenario Roleplay") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = appDownloadLink,
                onValueChange = { appDownloadLink = it; errorMsg = null },
                label = { Text("Tautan Download APK / Web Kelas") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Buka Pendaftaran Izin Kelas", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                Switch(checked = roleplayOpen, onCheckedChange = { roleplayOpen = it })
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = includeKeyInWa,
                    onCheckedChange = { includeKeyInWa = it }
                )
                Text(
                    text = "Sertakan sandi akses Dosen otomatis dalam teks undangan WhatsApp (jika kunci sedang dibuka)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (errorMsg != null) {
                Text(text = errorMsg!!, style = MaterialTheme.typography.bodySmall, color = BsiError)
            }

            Button(
                onClick = {
                    errorMsg = onUpdateClassSettings(
                        sessionTitle, lecturerName, activeScenario, appDownloadLink, approvalRequired, roleplayOpen
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dosen_save_class_settings_button")
            ) {
                Text("Simpan Pengaturan Kelas")
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(waMessage))
                        onNotify("Pesan undangan Grup WA disalin ke clipboard!")
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("copy_wa_invite_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Salin Teks WA", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(waMessage))
                        val waIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, waMessage)
                            setPackage("com.whatsapp")
                        }
                        try {
                            context.startActivity(waIntent)
                        } catch (_: Exception) {
                            val fallback = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Undangan Lab Core Banking ${room.classCode}")
                                putExtra(Intent.EXTRA_TEXT, waMessage)
                            }
                            context.startActivity(Intent.createChooser(fallback, "Kirim Undangan ke Grup WhatsApp Kelas"))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E)),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("share_whatsapp_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim Grup WA", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentApprovalItem(
    req: JoinRequestDoc,
    onApprove: (RoleplayRole) -> Unit,
    onReject: () -> Unit
) {
    var selectedRole by remember(req.assignedRole) { mutableStateOf(RoleplayRole.fromCode(req.assignedRole)) }
    val status = JoinRequestStatus.fromCode(req.status)
    val badgeColor = when (status) {
        JoinRequestStatus.APPROVED -> Color(0xFFD1FAE5)
        JoinRequestStatus.PENDING -> InbiGoldContainer
        JoinRequestStatus.REJECTED -> Color(0xFFFEE2E2)
    }
    val badgeTextColor = when (status) {
        JoinRequestStatus.APPROVED -> Color(0xFF065F46)
        JoinRequestStatus.PENDING -> InbiGoldDeep
        JoinRequestStatus.REJECTED -> BsiError
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${req.studentName}${if (req.nim.isNotBlank()) " (${req.nim})" else ""}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${req.studentEmail} • ${req.devicePlatform}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(color = badgeColor, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RoleplayRole.entries.forEach { role ->
                    FilterChip(
                        selected = selectedRole == role,
                        onClick = { selectedRole = role },
                        label = { Text(role.badge, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BsiEmeraldDeep, selectedLabelColor = Color.White)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = BsiError)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tolak", color = BsiError)
                }
                Button(
                    onClick = { onApprove(selectedRole) },
                    colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (status == JoinRequestStatus.APPROVED) "Update Peran" else "ACC Masuk")
                }
            }
        }
    }
}

@Composable
private fun JournalRowCard(
    accountCode: String,
    accountName: String,
    description: String,
    debit: Long,
    credit: Long,
    refAndModule: String,
    meta: String,
    accentColor: Color,
    codeBg: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1.3f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(color = codeBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = accountCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(text = accountName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Text(
                    text = if (debit > 0L) BankFormatters.formatRupiah(debit) else "-",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (debit > 0L) FontWeight.Bold else FontWeight.Normal,
                    color = if (debit > 0L) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.7f)
                )
                Text(
                    text = if (credit > 0L) BankFormatters.formatRupiah(credit) else "-",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (credit > 0L) FontWeight.Bold else FontWeight.Normal,
                    color = if (credit > 0L) InbiGoldDeep else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.7f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = refAndModule,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(text = meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
