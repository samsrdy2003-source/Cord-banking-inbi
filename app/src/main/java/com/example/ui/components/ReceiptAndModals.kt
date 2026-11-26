package com.example.ui.components

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.BankFormatters
import com.example.model.BankSystemMode
import com.example.model.BankTransaction
import com.example.model.ConvBankTransaction
import com.example.model.ConvCustomerAccount
import com.example.model.CustomerAccount
import com.example.model.INBI_HEADER_TEXT
import com.example.ui.PendingBosmAction
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiEmeraldLightContainer
import com.example.ui.theme.BsiSuccess
import com.example.ui.theme.BsiSurfaceCardLight
import com.example.ui.theme.InbiGold
import com.example.ui.theme.InbiGoldContainer
import com.example.ui.theme.InbiGoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KonvContainer
import com.example.ui.theme.KonvPrimary

@Composable
fun BosmAuthorizationDialog(
    pendingAction: PendingBosmAction,
    errorText: String?,
    onAuthorize: (String) -> Unit,
    onSendOnlineRequest: () -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val isSyariah = pendingAction.bankMode == BankSystemMode.SYARIAH
    val roleTitle = if (isSyariah) "Otorisasi Supervisor (BOSM)" else "ACC Supervisor / Kepala Cabang"
    val roleSub = if (isSyariah) "SOP Dual-Control Unit Bank Syariah" else "SOP Dual-Control Unit Bank Konvensional"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(24.dp),
            color = BsiSurfaceCardLight,
            tonalElevation = 6.dp,
            border = BorderStroke(1.5.dp, InbiGold)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = InbiGoldContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = roleTitle,
                                tint = InbiGoldDeep,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = roleTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = roleSub,
                            style = MaterialTheme.typography.labelMedium,
                            color = InbiGoldDeep
                        )
                    }
                }

                Surface(
                    color = InbiGoldContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, InbiGold.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = InbiGoldDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = pendingAction.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = InbiGoldDeep
                            )
                        }
                        Text(
                            text = pendingAction.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF451A03)
                        )
                        Text(
                            text = "Nominal: ${BankFormatters.formatRupiah(pendingAction.amount)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (isSyariah) BsiEmeraldDeep else KonvPrimary
                        )
                    }
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Kata Sandi Supervisor / Kepala Cabang") },
                    placeholder = { Text("Masukkan password otorisasi (spv2026)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Tampilkan sandi"
                            )
                        }
                    },
                    isError = errorText != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bosm_password_input")
                )

                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    onClick = { password = "spv2026" }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Demo Praktikum Supervisor: spv_inbi",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Isi spv2026",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSyariah) BsiEmeraldDeep else KonvPrimary
                        )
                    }
                }

                Button(
                    onClick = onSendOnlineRequest,
                    colors = ButtonDefaults.buttonColors(containerColor = InbiGoldDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("bosm_send_online_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kirim Permintaan ACC ke Supervisor / Dosen")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bosm_cancel_button")
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = { onAuthorize(password) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isSyariah) BsiEmeraldDeep else KonvPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bosm_confirm_button")
                    ) {
                        Text("ACC Langsung")
                    }
                }
            }
        }
    }
}

@Composable
fun StrukValidasiDialog(
    transaction: BankTransaction,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(22.dp),
            color = BsiSurfaceCardLight,
            tonalElevation = 8.dp,
            border = BorderStroke(1.5.dp, BsiEmeraldDeep)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InbiEmblemLogo(size = 46.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "STRUK VALIDASI — UNIT SYARIAH",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BsiEmeraldDeep
                        )
                        Text(
                            text = INBI_HEADER_TEXT,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF334155)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup struk")
                    }
                }

                HorizontalDivider(color = BsiEmeraldDeep.copy(alpha = 0.35f))

                Surface(
                    color = BsiEmeraldLightContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BsiSuccess, modifier = Modifier.size(18.dp))
                        Text(
                            text = "TRANSAKSI BERHASIL & JURNAL PSAK SYARIAH TERBENTUK",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BsiEmeraldDeep
                        )
                    }
                }

                ReceiptRow("No. Referensi", transaction.refNo, monospace = true)
                ReceiptRow("Tanggal / Waktu", transaction.timestamp)
                ReceiptRow("Jenis Transaksi", transaction.type.label, boldValue = true)
                ReceiptRow("No. Rekening", BankFormatters.formatAccountNumber(transaction.accountNumber), monospace = true)
                ReceiptRow("Nama Nasabah", transaction.customerName, boldValue = true)

                if (!transaction.targetAccountNumber.isNullOrBlank()) {
                    ReceiptRow(
                        "Rekening Tujuan",
                        "${BankFormatters.formatAccountNumber(transaction.targetAccountNumber)} (${transaction.targetCustomerName.orEmpty()})",
                        monospace = true
                    )
                }

                HorizontalDivider(color = Color(0xFFCBD5E1))

                Surface(
                    color = BsiEmeraldLightContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BsiEmeraldDeep.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("NOMINAL TRANSAKSI", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                        Text(
                            text = BankFormatters.formatRupiah(transaction.amount),
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = BsiEmeraldDeep
                        )
                        Text(
                            text = "Terbilang: ${BankFormatters.terbilang(transaction.amount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF0F172A)
                        )
                    }
                }

                ReceiptRow("Keterangan", transaction.description)
                ReceiptRow("Petugas / Operator", transaction.processedBy, monospace = true)

                if (transaction.bosmAuthorized) {
                    Surface(
                        color = InbiGoldContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, InbiGold)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = InbiGoldDeep, modifier = Modifier.size(18.dp))
                            Text(
                                text = "OTORISASI BOSM DISETUJUI OLEH: ${transaction.bosmAuthorizer ?: "spv_inbi"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InbiGoldDeep
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFCBD5E1))

                Text(
                    text = "Core Banking Lab — Institut Binamadani Indonesia (INBI) KC Tangerang",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("receipt_close_button")
                    ) {
                        Text("Tutup")
                    }
                    Button(
                        onClick = {
                            printReceiptHtml(
                                context = context,
                                unitTitle = "STRUK VALIDASI — UNIT BANK SYARIAH",
                                refNo = transaction.refNo,
                                timestamp = transaction.timestamp,
                                typeLabel = transaction.type.label,
                                accountNumber = transaction.accountNumber,
                                customerName = transaction.customerName,
                                targetAccount = transaction.targetAccountNumber,
                                targetName = transaction.targetCustomerName,
                                amount = transaction.amount,
                                fee = 0L,
                                description = transaction.description,
                                processedBy = transaction.processedBy,
                                authorizer = if (transaction.bosmAuthorized) (transaction.bosmAuthorizer ?: "spv_inbi") else null,
                                primaryHex = "#3E6F5E"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("receipt_print_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cetak Struk")
                    }
                }
            }
        }
    }
}

@Composable
fun ConvStrukValidasiDialog(
    transaction: ConvBankTransaction,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(22.dp),
            color = BsiSurfaceCardLight,
            tonalElevation = 8.dp,
            border = BorderStroke(1.5.dp, KonvPrimary)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InbiEmblemLogo(size = 46.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SLIP VALIDASI — UNIT KONVENSIONAL",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KonvPrimary
                        )
                        Text(
                            text = "LABORATORIUM MINI BANK KONVENSIONAL — INSTITUT BINAMADANI INDONESIA (INBI)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF334155)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup struk")
                    }
                }

                HorizontalDivider(color = KonvPrimary.copy(alpha = 0.35f))

                Surface(
                    color = KonvContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KonvPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "TRANSAKSI VALID & JURNAL SAK KONVENSIONAL TERBENTUK",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KonvPrimary
                        )
                    }
                }

                ReceiptRow("No. Referensi", transaction.refNo, monospace = true)
                ReceiptRow("Tanggal / Waktu", transaction.timestamp)
                ReceiptRow("Jenis Transaksi", transaction.type.label, boldValue = true)
                ReceiptRow("No. Rekening", BankFormatters.formatAccountNumber(transaction.accountNumber), monospace = true)
                ReceiptRow("Nama Nasabah", transaction.customerName, boldValue = true)

                if (!transaction.targetAccountNumber.isNullOrBlank()) {
                    ReceiptRow(
                        "Rekening Tujuan",
                        "${BankFormatters.formatAccountNumber(transaction.targetAccountNumber)} (${transaction.targetCustomerName.orEmpty()})",
                        monospace = true
                    )
                }
                if (transaction.adminFee > 0L) {
                    ReceiptRow("Biaya Admin / Provisi / PPh", BankFormatters.formatRupiah(transaction.adminFee), monospace = true)
                }

                HorizontalDivider(color = Color(0xFFCBD5E1))

                Surface(
                    color = KonvContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, KonvPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("NOMINAL TRANSAKSI", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                        Text(
                            text = BankFormatters.formatRupiah(transaction.amount),
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = KonvPrimary
                        )
                        Text(
                            text = "Terbilang: ${BankFormatters.terbilang(transaction.amount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF0F172A)
                        )
                    }
                }

                ReceiptRow("Keterangan", transaction.description)
                ReceiptRow("Petugas / Operator", transaction.processedBy, monospace = true)

                if (transaction.supervisorAuthorized) {
                    Surface(
                        color = InbiGoldContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, InbiGold)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = InbiGoldDeep, modifier = Modifier.size(18.dp))
                            Text(
                                text = "OTORISASI SUPERVISOR: ${transaction.supervisorAuthorizer ?: "Kepala Cabang"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InbiGoldDeep
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFCBD5E1))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Tutup")
                    }
                    Button(
                        onClick = {
                            printReceiptHtml(
                                context = context,
                                unitTitle = "SLIP VALIDASI — UNIT BANK KONVENSIONAL",
                                refNo = transaction.refNo,
                                timestamp = transaction.timestamp,
                                typeLabel = transaction.type.label,
                                accountNumber = transaction.accountNumber,
                                customerName = transaction.customerName,
                                targetAccount = transaction.targetAccountNumber,
                                targetName = transaction.targetCustomerName,
                                amount = transaction.amount,
                                fee = transaction.adminFee,
                                description = transaction.description,
                                processedBy = transaction.processedBy,
                                authorizer = if (transaction.supervisorAuthorized) (transaction.supervisorAuthorizer ?: "Kepala Cabang") else null,
                                primaryHex = "#3A5F78"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KonvPrimary),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cetak Slip")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    boldValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF64748B),
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (monospace) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
            fontWeight = if (boldValue || monospace) FontWeight.SemiBold else FontWeight.Normal,
            color = Color(0xFF0F172A),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.62f)
        )
    }
}

@Composable
fun CustomerAccountDropdown(
    label: String,
    customers: List<CustomerAccount>,
    selectedAccountNumber: String,
    onSelect: (CustomerAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = customers.find { it.accountNumber == selectedAccountNumber }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected?.let {
                "${it.fullName} — ${it.accountNumber} (${BankFormatters.formatRupiah(it.balance)})"
            } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pilih nasabah")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Surface(
            onClick = { expanded = true },
            color = Color.Transparent,
            modifier = Modifier
                .matchParentSize()
                .padding(top = 6.dp)
        ) {}

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            customers.forEach { customer ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = "${customer.fullName} (${customer.accountNumber})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${customer.product.productName} • Saldo: ${BankFormatters.formatRupiah(customer.balance)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onSelect(customer)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun ConvCustomerAccountDropdown(
    label: String,
    customers: List<ConvCustomerAccount>,
    selectedAccountNumber: String,
    onSelect: (ConvCustomerAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = customers.find { it.accountNumber == selectedAccountNumber }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected?.let {
                "${it.fullName} — ${it.accountNumber} (${BankFormatters.formatRupiah(it.balance)})"
            } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pilih nasabah konvensional")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Surface(
            onClick = { expanded = true },
            color = Color.Transparent,
            modifier = Modifier
                .matchParentSize()
                .padding(top = 6.dp)
        ) {}

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            customers.forEach { customer ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = "${customer.fullName} (${customer.accountNumber})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${customer.product.productName} • Bunga ${String.format("%.2f%%", customer.annualInterestRatePct)} • ${BankFormatters.formatRupiah(customer.balance)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onSelect(customer)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun printReceiptHtml(
    context: Context,
    unitTitle: String,
    refNo: String,
    timestamp: String,
    typeLabel: String,
    accountNumber: String,
    customerName: String,
    targetAccount: String?,
    targetName: String?,
    amount: Long,
    fee: Long,
    description: String,
    processedBy: String,
    authorizer: String?,
    primaryHex: String
) {
    val webView = WebView(context)
    val esc = { value: String -> android.text.TextUtils.htmlEncode(value) }
    val targetRow = if (!targetAccount.isNullOrBlank()) {
        "<tr><td>Rekening Tujuan</td><td class='val mono'>${esc(targetAccount)} (${esc(targetName.orEmpty())})</td></tr>"
    } else ""
    val feeRow = if (fee > 0L) {
        "<tr><td>Biaya Admin / Provisi / Pajak</td><td class='val mono'>${esc(BankFormatters.formatRupiah(fee))}</td></tr>"
    } else ""
    val bosmRow = if (!authorizer.isNullOrBlank()) {
        "<div class='bosm'>OTORISASI SUPERVISOR DISETUJUI OLEH: ${esc(authorizer)}</div>"
    } else ""

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
        <meta charset="utf-8"/>
        <style>
          body { font-family: sans-serif; color: #1A2923; background: #FAF7F0; padding: 20px; max-width: 480px; margin: auto; }
          .card { background: #FFFFFE; padding: 18px; border-radius: 12px; border: 1.5px solid $primaryHex; }
          .kop { display: flex; align-items: center; gap: 12px; border-bottom: 2px solid $primaryHex; padding-bottom: 12px; margin-bottom: 14px; }
          .title { font-size: 14px; font-weight: bold; color: $primaryHex; }
          .sub { font-size: 10px; color: #4F665D; line-height: 1.35; }
          table { width: 100%; border-collapse: collapse; font-size: 12px; }
          td { padding: 5px 0; vertical-align: top; color: #4F665D; }
          td.val { text-align: right; color: #1A2923; font-weight: 600; }
          .mono { font-family: monospace; }
          .amount-box { background: #E0ECE5; border: 1px solid $primaryHex; border-radius: 8px; padding: 12px; margin: 12px 0; }
          .amount { font-size: 20px; font-weight: bold; color: $primaryHex; font-family: monospace; }
          .terbilang { font-size: 11px; margin-top: 4px; color: #1A2923; }
          .bosm { background: #F7EEDB; border: 1px solid #D29B3C; padding: 8px; border-radius: 6px; font-size: 11px; font-weight: bold; color: #8A5D12; margin-top: 10px; }
          .footer { border-top: 1px dashed #94a3b8; margin-top: 14px; padding-top: 10px; text-align: center; font-size: 10px; color: #4F665D; }
        </style>
        </head>
        <body>
          <div class="card">
            <div class="kop">
              <svg width="48" height="48" viewBox="0 0 100 100" xmlns="http://www.w3.org/2000/svg">
                <circle cx="50" cy="50" r="46" fill="#FFFFFE" stroke="#3E6F5E" stroke-width="5"/>
                <circle cx="50" cy="50" r="40" fill="none" stroke="#D29B3C" stroke-width="2.5"/>
                <path d="M50 16 L76 28 L72 56 Q62 72 50 78 Q38 72 28 56 L24 28 Z" fill="#3E6F5E" stroke="#D29B3C" stroke-width="3"/>
                <rect x="37" y="29" width="26" height="26" fill="none" stroke="#D29B3C" stroke-width="2.5"/>
                <rect x="37" y="29" width="26" height="26" transform="rotate(45 50 42)" fill="none" stroke="#D29B3C" stroke-width="2.5"/>
                <rect x="26" y="78" width="48" height="16" rx="8" fill="#D29B3C" stroke="#FFFFFE" stroke-width="2"/>
                <text x="50" y="90" font-family="monospace" font-size="11" font-weight="bold" fill="#281900" text-anchor="middle">INBI</text>
              </svg>
              <div>
                <div class="title">${esc(unitTitle)}</div>
                <div class="sub">${esc(INBI_HEADER_TEXT)}</div>
              </div>
            </div>
            <table>
              <tr><td>No. Referensi</td><td class="val mono">${esc(refNo)}</td></tr>
              <tr><td>Tanggal / Waktu</td><td class="val">${esc(timestamp)}</td></tr>
              <tr><td>Jenis Transaksi</td><td class="val">${esc(typeLabel)}</td></tr>
              <tr><td>No. Rekening</td><td class="val mono">${esc(accountNumber)}</td></tr>
              <tr><td>Nama Nasabah</td><td class="val">${esc(customerName)}</td></tr>
              $targetRow
              $feeRow
              <tr><td>Keterangan</td><td class="val">${esc(description)}</td></tr>
              <tr><td>Operator</td><td class="val mono">${esc(processedBy)}</td></tr>
            </table>
            <div class="amount-box">
              <div style="font-size:10px;color:#4F665D;">NOMINAL TRANSAKSI</div>
              <div class="amount">${esc(BankFormatters.formatRupiah(amount))}</div>
              <div class="terbilang">Terbilang: ${esc(BankFormatters.terbilang(amount))}</div>
            </div>
            $bosmRow
            <div class="footer">
              Validasi Resmi Laboratorium Dual Core Banking INBI — KC Tangerang
            </div>
          </div>
        </body>
        </html>
    """.trimIndent()

    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            val adapter = view?.createPrintDocumentAdapter("Struk_$refNo")
            if (printManager != null && adapter != null) {
                printManager.print(
                    "Struk Validasi $refNo",
                    adapter,
                    PrintAttributes.Builder().build()
                )
            }
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
}
