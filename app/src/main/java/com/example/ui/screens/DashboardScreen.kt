package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BankFormatters
import com.example.model.BankSystemMode
import com.example.model.BankTransaction
import com.example.model.BankUiModule
import com.example.model.ConvBankTransaction
import com.example.model.DemoRole
import com.example.ui.BankLabUiState
import com.example.ui.theme.BsiEmeraldBright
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
import com.example.ui.theme.KonvSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: BankLabUiState,
    onNavigate: (BankUiModule) -> Unit,
    onViewReceipt: (BankTransaction) -> Unit,
    onViewConvReceipt: (ConvBankTransaction) -> Unit,
    onSwitchDosenRole: (DemoRole) -> Unit
) {
    val isSyariah = state.selectedBankMode == BankSystemMode.SYARIAH
    val primaryAccent = if (isSyariah) BsiEmeraldDeep else KonvPrimary
    val secondaryAccent = if (isSyariah) BsiEmeraldBright else KonvSecondary
    val containerAccent = if (isSyariah) BsiEmeraldLightContainer else KonvContainer
    val canReviewBosm = state.isClassDosen || state.loggedInUser?.role == DemoRole.SUPERVISOR

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Classroom Banner + Dosen Master Lock Pill
        state.activeClassRoom?.let { room ->
            Surface(
                color = containerAccent.copy(alpha = 0.72f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Kelas ${room.classCode} • ${state.selectedBankMode.label}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = primaryAccent
                            )
                        }
                        Surface(
                            color = if (room.appKeyShared && room.isPasswordConfigured) Color(0xFFD1FAE5) else InbiGoldContainer,
                            shape = RoundedCornerShape(8.dp),
                            onClick = { if (state.isClassDosen) onNavigate(BankUiModule.BACK_OFFICE) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (room.appKeyShared && room.isPasswordConfigured) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (room.appKeyShared && room.isPasswordConfigured) BsiSuccess else InbiGoldDeep,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (room.appKeyShared && room.isPasswordConfigured) "KUNCI DIBUKA" else "TERKUNCI DOSEN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (room.appKeyShared && room.isPasswordConfigured) BsiSuccess else InbiGoldDeep
                                )
                            }
                        }
                    }

                    Text(
                        text = state.selectedBankMode.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryAccent
                    )

                    if (room.activeScenario.isNotBlank()) {
                        Text(
                            text = room.activeScenario,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.lastSyncedBy.isNotBlank()) {
                        Text(
                            text = "Aktivitas terakhir: ${state.lastSyncedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = primaryAccent
                        )
                    }
                }
            }
        }

        // Urgent Alert for Dosen: Password/Lock Reminder or Pending Queue
        val activeRoomForAlert = state.activeClassRoom
        if (state.isClassDosen && activeRoomForAlert != null && (!activeRoomForAlert.isPasswordConfigured || !activeRoomForAlert.appKeyShared)) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InbiGoldContainer.copy(alpha = 0.78f)),
                border = BorderStroke(1.5.dp, InbiGold)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = InbiGoldDeep)
                        Column {
                            Text(
                                text = if (!activeRoomForAlert.isPasswordConfigured) {
                                    "Atur Sandi & Buka Kunci Aplikasi untuk Mahasiswa"
                                } else {
                                    "Kunci Aplikasi Sedang Tertutup"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InbiGoldDeep
                            )
                            Text(
                                text = "Mahasiswa belum dapat mengakses lab sebelum Anda mengatur sandi & membuka sakelar akses di menu Back Office.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InbiGoldDeep
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onNavigate(BankUiModule.BACK_OFFICE) },
                        colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Atur Kunci", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        } else if ((state.isClassDosen && state.pendingJoinCount > 0) || (canReviewBosm && state.pendingBosmCount > 0)) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InbiGoldContainer.copy(alpha = 0.7f)),
                border = BorderStroke(1.5.dp, InbiGold)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (state.pendingJoinCount > 0) Icons.Filled.HowToReg else Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = InbiGoldDeep
                        )
                        Column {
                            if (state.isClassDosen && state.pendingJoinCount > 0) {
                                Text(
                                    text = "${state.pendingJoinCount} Mahasiswa Meminta Izin Masuk!",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InbiGoldDeep
                                )
                            }
                            if (canReviewBosm && state.pendingBosmCount > 0) {
                                Text(
                                    text = "${state.pendingBosmCount} Permintaan Otorisasi Supervisor Menunggu",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InbiGoldDeep
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onNavigate(BankUiModule.BACK_OFFICE) },
                        colors = ButtonDefaults.buttonColors(containerColor = primaryAccent),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Tinjau", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Roleplay Desk Switcher for Dosen
        if (state.isClassDosen) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Simulasi Roleplay Dosen (Ganti Meja Pegawai)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DemoRole.entries.forEach { role ->
                            FilterChip(
                                selected = state.loggedInUser?.role == role,
                                onClick = { onSwitchDosenRole(role) },
                                label = { Text("${role.badge} • ${role.label}", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primaryAccent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // KPI Summary Grid strictly separated per BankSystemMode
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            maxItemsInEachRow = 4
        ) {
            if (isSyariah) {
                KpiStatCard(
                    title = "DPK Unit Syariah",
                    value = BankFormatters.formatRupiah(state.totalDpk),
                    subtitle = "${state.customers.size} Rekening Syariah",
                    icon = Icons.Filled.AccountBalanceWallet,
                    accentColor = BsiEmeraldDeep,
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(0.48f)
                )
                KpiStatCard(
                    title = "Portofolio Pembiayaan",
                    value = BankFormatters.formatRupiah(state.totalOutstandingMurabahah),
                    subtitle = "${state.financings.count { !it.isPaidOff }} Akad Aktif",
                    icon = Icons.Filled.RequestQuote,
                    accentColor = BsiEmeraldBright,
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(0.48f)
                )
                KpiStatCard(
                    title = "Jurnal PSAK Syariah",
                    value = if (state.isJournalBalanced) "BALANCE" else "CEK NERACA",
                    subtitle = "${state.journalEntries.size} Baris Debit/Kredit",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = if (state.isJournalBalanced) BsiSuccess else BsiError,
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(0.48f)
                )
                KpiStatCard(
                    title = "Transaksi Syariah",
                    value = "${state.transactions.size} Trx",
                    subtitle = "Wadiah • Mudharabah • Murabahah",
                    icon = Icons.Filled.AccountBalance,
                    accentColor = InbiGoldDeep,
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(0.48f)
                )
            } else {
                KpiStatCard(
                    title = "DPK Konvensional",
                    value = BankFormatters.formatRupiah(state.totalConvDpk),
                    subtitle = "${state.convCustomers.size} Rekening Umum",
                    icon = Icons.Filled.AccountBalanceWallet,
                    accentColor = KonvPrimary,
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(0.48f)
                )
                KpiStatCard(
                    title = "Baki Debet Kredit",
                    value = BankFormatters.formatRupiah(state.totalOutstandingCredits),
                    subtitle = "${state.convCredits.count { !it.isPaidOff }} Fasilitas Kredit",
                    icon = Icons.Filled.RequestQuote,
                    accentColor = KonvSecondary,
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(0.48f)
                )
                KpiStatCard(
                    title = "Jurnal SAK Konvensional",
                    value = if (state.isConvJournalBalanced) "BALANCE" else "CEK NERACA",
                    subtitle = "${state.convJournals.size} Baris Debit/Kredit",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = if (state.isConvJournalBalanced) BsiSuccess else BsiError,
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(0.48f)
                )
                KpiStatCard(
                    title = "Transaksi Konvensional",
                    value = "${state.convTransactions.size} Trx",
                    subtitle = "Bunga • BI-FAST • PPh 20%",
                    icon = Icons.Filled.AccountBalance,
                    accentColor = InbiGoldDeep,
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(0.48f)
                )
            }
        }

        // Quick Module Launchers
        Text(
            text = if (isSyariah) "Modul Operasional Bank Syariah" else "Modul Operasional Bank Konvensional",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickModuleButton(
                title = "Customer Service",
                subtitle = if (isSyariah) "CIF & Akad Simpanan" else "CIF & Rekening Bunga",
                icon = Icons.Filled.PersonAdd,
                tint = primaryAccent,
                onClick = { onNavigate(BankUiModule.CS) },
                testTag = "quick_nav_cs"
            )
            QuickModuleButton(
                title = if (isSyariah) "Teller & BOSM" else "Teller & Kliring",
                subtitle = if (isSyariah) "Setor, Tarik, ZISWAF" else "Setor, Tarik, BI-FAST, Bunga",
                icon = Icons.Filled.PointOfSale,
                tint = secondaryAccent,
                onClick = { onNavigate(BankUiModule.TELLER) },
                testTag = "quick_nav_teller"
            )
            QuickModuleButton(
                title = if (isSyariah) "Account Officer" else "Credit Officer",
                subtitle = if (isSyariah) "Murabahah, Ijarah, Qardh" else "KMK, KTA, KPR, Investasi",
                icon = Icons.Filled.RequestQuote,
                tint = InbiGoldDeep,
                onClick = { onNavigate(BankUiModule.AO) },
                testTag = "quick_nav_ao"
            )
            QuickModuleButton(
                title = if (isSyariah) "Jurnal PSAK & Kunci" else "Jurnal SAK & Kunci",
                subtitle = "Neraca, ACC & Kunci Dosen",
                icon = Icons.Filled.Book,
                tint = primaryAccent,
                onClick = { onNavigate(BankUiModule.BACK_OFFICE) },
                testTag = "quick_nav_journal"
            )
            QuickModuleButton(
                title = "Asisten Lab AI",
                subtitle = "PSAK Syariah & SAK",
                icon = Icons.Filled.AutoAwesome,
                tint = InbiGoldDeep,
                onClick = { onNavigate(BankUiModule.AI_ASSISTANT) },
                testTag = "quick_nav_ai"
            )
        }

        // Active Customers Overview (Separated per Mode)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Group, contentDescription = null, tint = primaryAccent)
                        Text(
                            text = if (isSyariah) "Rekening Nasabah Syariah" else "Rekening Nasabah Konvensional",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    TextButton(onClick = { onNavigate(BankUiModule.CS) }) {
                        Text("Kelola CIF")
                    }
                }

                if (isSyariah) {
                    state.customers.take(4).forEachIndexed { idx, customer ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = customer.fullName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${customer.accountNumber} • ${customer.product.productName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = BankFormatters.formatRupiah(customer.balance),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = BsiEmeraldDeep
                            )
                        }
                    }
                } else {
                    state.convCustomers.take(4).forEachIndexed { idx, customer ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = customer.fullName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${customer.accountNumber} • ${customer.product.productName} (${String.format("%.2f%%", customer.annualInterestRatePct)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = BankFormatters.formatRupiah(customer.balance),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = KonvPrimary
                            )
                        }
                    }
                }
            }
        }

        // Recent Transactions (Separated per Mode)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = primaryAccent)
                        Text(
                            text = if (isSyariah) "Mutasi Transaksi Syariah" else "Mutasi Transaksi Konvensional",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    TextButton(onClick = { onNavigate(BankUiModule.TELLER) }) {
                        Text("Buka Teller")
                    }
                }

                if (isSyariah) {
                    state.transactions.take(5).forEachIndexed { idx, tx ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        TransactionOverviewRow(
                            typeLabel = tx.type.label,
                            refAndCustomer = "${tx.refNo} • ${tx.customerName}",
                            amount = tx.amount,
                            authorizedBadge = if (tx.bosmAuthorized) "BOSM" else null,
                            accent = BsiEmeraldDeep,
                            onViewReceipt = { onViewReceipt(tx) }
                        )
                    }
                } else {
                    state.convTransactions.take(5).forEachIndexed { idx, tx ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        TransactionOverviewRow(
                            typeLabel = tx.type.label,
                            refAndCustomer = "${tx.refNo} • ${tx.customerName}",
                            amount = tx.amount,
                            authorizedBadge = if (tx.supervisorAuthorized) "ACC KACAB" else null,
                            accent = KonvPrimary,
                            onViewReceipt = { onViewConvReceipt(tx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionOverviewRow(
    typeLabel: String,
    refAndCustomer: String,
    amount: Long,
    authorizedBadge: String?,
    accent: Color,
    onViewReceipt: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = typeLabel, style = MaterialTheme.typography.titleSmall)
                if (!authorizedBadge.isNullOrBlank()) {
                    Surface(color = InbiGoldContainer, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = authorizedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InbiGoldDeep,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = refAndCustomer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = BankFormatters.formatRupiah(amount),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = accent
            )
            TextButton(
                onClick = onViewReceipt,
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Filled.Receipt, contentDescription = "Lihat struk", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Struk", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = accentColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickModuleButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = tint.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
