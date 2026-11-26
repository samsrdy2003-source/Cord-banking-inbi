package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BankFormatters
import com.example.model.BankSystemMode
import com.example.model.BankTransaction
import com.example.model.ConvBankTransaction
import com.example.model.ConvTellerTxType
import com.example.model.TELLER_BOSM_THRESHOLD
import com.example.model.TellerTxType
import com.example.ui.BankLabUiState
import com.example.ui.components.ConvCustomerAccountDropdown
import com.example.ui.components.CustomerAccountDropdown
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiEmeraldLightContainer
import com.example.ui.theme.InbiGold
import com.example.ui.theme.InbiGoldContainer
import com.example.ui.theme.InbiGoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KonvContainer
import com.example.ui.theme.KonvPrimary
import kotlin.math.roundToLong

@Composable
fun TellerScreen(
    state: BankLabUiState,
    onSubmitTellerTx: (
        type: TellerTxType,
        accountNumber: String,
        targetAccountNumber: String?,
        amount: Long,
        description: String
    ) -> String?,
    onSubmitConvTellerTx: (
        type: ConvTellerTxType,
        accountNumber: String,
        targetAccountNumber: String?,
        amount: Long,
        adminFee: Long,
        description: String
    ) -> String?,
    onViewReceipt: (BankTransaction) -> Unit,
    onViewConvReceipt: (ConvBankTransaction) -> Unit
) {
    val isSyariah = state.selectedBankMode == BankSystemMode.SYARIAH

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        val isWide = maxWidth >= 880.dp
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (isSyariah) {
                    TellerTransactionFormCard(
                        state = state,
                        onSubmitTellerTx = onSubmitTellerTx,
                        modifier = Modifier.weight(1f)
                    )
                    TellerHistoryCard(
                        transactions = state.transactions,
                        onViewReceipt = onViewReceipt,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    ConvTellerFormCard(
                        state = state,
                        onSubmitConvTellerTx = onSubmitConvTellerTx,
                        modifier = Modifier.weight(1f)
                    )
                    ConvTellerHistoryCard(
                        transactions = state.convTransactions,
                        onViewConvReceipt = onViewConvReceipt,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isSyariah) {
                    TellerTransactionFormCard(
                        state = state,
                        onSubmitTellerTx = onSubmitTellerTx,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TellerHistoryCard(
                        transactions = state.transactions,
                        onViewReceipt = onViewReceipt,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    ConvTellerFormCard(
                        state = state,
                        onSubmitConvTellerTx = onSubmitConvTellerTx,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ConvTellerHistoryCard(
                        transactions = state.convTransactions,
                        onViewConvReceipt = onViewConvReceipt,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TellerTransactionFormCard(
    state: BankLabUiState,
    onSubmitTellerTx: (TellerTxType, String, String?, Long, String) -> String?,
    modifier: Modifier = Modifier
) {
    var txType by remember { mutableStateOf(TellerTxType.SETOR_TUNAI) }
    val mudharabahAccounts = remember(state.customers) {
        state.customers.filter { it.product.supportsNisbah }
    }
    val accountList = if (txType == TellerTxType.DISTRIBUSI_BAGI_HASIL && mudharabahAccounts.isNotEmpty()) {
        mudharabahAccounts
    } else {
        state.customers
    }

    var sourceAccount by remember(accountList) {
        mutableStateOf(accountList.firstOrNull()?.accountNumber.orEmpty())
    }
    var targetAccount by remember(state.customers) {
        mutableStateOf(state.customers.getOrNull(1)?.accountNumber.orEmpty())
    }
    var amountText by remember { mutableStateOf("1000000") }
    var description by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val requiresBosm = txType == TellerTxType.TARIK_TUNAI && parsedAmount > TELLER_BOSM_THRESHOLD

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.PointOfSale, contentDescription = null, tint = BsiEmeraldDeep)
                Column {
                    Text(
                        text = "Loket Teller Bank Syariah",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Setor • Tarik (BOSM > Rp 5 Jt) • Pemindahbukuan • ZISWAF • Bagi Hasil",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple(TellerTxType.SETOR_TUNAI, "Setor Tunai", Icons.Filled.ArrowDownward),
                    Triple(TellerTxType.TARIK_TUNAI, "Tarik Tunai", Icons.Filled.ArrowUpward),
                    Triple(TellerTxType.PEMINDAHBUKUAN, "Pemindahbukuan", Icons.Filled.SwapHoriz),
                    Triple(TellerTxType.ZISWAF_ZAKAT, "ZISWAF / Infaq", Icons.Filled.VolunteerActivism),
                    Triple(TellerTxType.DISTRIBUSI_BAGI_HASIL, "Bagi Hasil", Icons.Filled.AutoGraph)
                ).forEach { (type, label, icon) ->
                    val selected = txType == type
                    FilterChip(
                        selected = selected,
                        onClick = {
                            txType = type
                            formError = null
                            if (type == TellerTxType.DISTRIBUSI_BAGI_HASIL) {
                                sourceAccount = mudharabahAccounts.firstOrNull()?.accountNumber ?: sourceAccount
                                if (amountText == "1000000") amountText = "500000"
                            }
                        },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BsiEmeraldDeep,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("teller_tab_${type.name}")
                    )
                }
            }

            CustomerAccountDropdown(
                label = when (txType) {
                    TellerTxType.PEMINDAHBUKUAN -> "Rekening Pengirim"
                    TellerTxType.DISTRIBUSI_BAGI_HASIL -> "Rekening Mudharabah Penerima Bagi Hasil"
                    else -> "Rekening Nasabah Syariah"
                },
                customers = accountList,
                selectedAccountNumber = sourceAccount,
                onSelect = { sourceAccount = it.accountNumber; formError = null }
            )

            if (txType == TellerTxType.PEMINDAHBUKUAN) {
                CustomerAccountDropdown(
                    label = "Rekening Tujuan (Syariah)",
                    customers = state.customers,
                    selectedAccountNumber = targetAccount,
                    onSelect = { targetAccount = it.accountNumber; formError = null }
                )
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter(Char::isDigit); formError = null },
                label = {
                    Text(
                        if (txType == TellerTxType.DISTRIBUSI_BAGI_HASIL) "Pool Pendapatan Bruto Bank (Rp)"
                        else "Nominal Transaksi (Rp)"
                    )
                },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("teller_amount_input")
            )

            if (txType == TellerTxType.DISTRIBUSI_BAGI_HASIL) {
                val chosen = state.customers.find { it.accountNumber == sourceAccount }
                if (chosen != null && chosen.product.supportsNisbah) {
                    val share = ((parsedAmount * chosen.nisbahCustomer) / 100L).coerceAtLeast(1_000L)
                    Surface(
                        color = BsiEmeraldLightContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BsiEmeraldDeep.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Simulasi Nisbah ${chosen.nisbahCustomer}:${chosen.nisbahBank} → Porsi Nasabah: ${BankFormatters.formatRupiah(share)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = BsiEmeraldDeep,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    250_000L to "Rp 250rb",
                    500_000L to "Rp 500rb",
                    2_000_000L to "Rp 2 Jt",
                    6_000_000L to "Rp 6 Jt (SOP BOSM)"
                ).forEach { (preset, label) ->
                    FilterChip(
                        selected = parsedAmount == preset,
                        onClick = { amountText = preset.toString(); formError = null },
                        label = { Text(label) }
                    )
                }
            }

            if (requiresBosm) {
                Surface(
                    color = InbiGoldContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, InbiGold)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = "SOP BOSM", tint = InbiGoldDeep)
                        Text(
                            text = "SOP BSI Aktif: Tarik tunai > Rp 5.000.000 wajib Otorisasi Supervisor (BOSM) atau ACC Online Dosen.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = InbiGoldDeep
                        )
                    }
                }
            }

            if (txType != TellerTxType.DISTRIBUSI_BAGI_HASIL) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = {
                        Text(
                            if (txType == TellerTxType.ZISWAF_ZAKAT) "Jenis ZISWAF (Zakat Maal / Infaq / Wakaf)"
                            else "Berita / Keterangan Transaksi"
                        )
                    },
                    placeholder = {
                        Text(
                            if (txType == TellerTxType.ZISWAF_ZAKAT) "Zakat Maal via BSI Maslahat"
                            else "Opsional"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (formError != null) {
                Text(text = formError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val err = onSubmitTellerTx(
                        txType,
                        sourceAccount,
                        if (txType == TellerTxType.PEMINDAHBUKUAN) targetAccount else null,
                        parsedAmount,
                        description
                    )
                    formError = err
                    if (err == null) description = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("teller_submit_button")
            ) {
                Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (requiresBosm) "Proses & Minta Otorisasi BOSM" else "Proses & Cetak Struk Syariah")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConvTellerFormCard(
    state: BankLabUiState,
    onSubmitConvTellerTx: (ConvTellerTxType, String, String?, Long, Long, String) -> String?,
    modifier: Modifier = Modifier
) {
    var txType by remember { mutableStateOf(ConvTellerTxType.SETOR_TUNAI) }
    var sourceAccount by remember(state.convCustomers) {
        mutableStateOf(state.convCustomers.firstOrNull()?.accountNumber.orEmpty())
    }
    var targetAccount by remember(state.convCustomers) {
        mutableStateOf(state.convCustomers.getOrNull(1)?.accountNumber.orEmpty())
    }
    var amountText by remember { mutableStateOf("1000000") }
    var adminFee by remember { mutableLongStateOf(2_500L) }
    var description by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val requiresSupervisor = txType == ConvTellerTxType.TARIK_TUNAI && parsedAmount > TELLER_BOSM_THRESHOLD

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, KonvPrimary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.PointOfSale, contentDescription = null, tint = KonvPrimary)
                Column {
                    Text(
                        text = "Loket Teller Bank Konvensional",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KonvPrimary
                    )
                    Text(
                        text = "Setor • Tarik (ACC Kacab > Rp 5 Jt) • Kliring/BI-FAST • Bunga & PPh 20%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple(ConvTellerTxType.SETOR_TUNAI, "Setor Tunai", Icons.Filled.ArrowDownward),
                    Triple(ConvTellerTxType.TARIK_TUNAI, "Tarik Tunai", Icons.Filled.ArrowUpward),
                    Triple(ConvTellerTxType.TRANSFER_KLIRING, "Kliring / BI-FAST", Icons.Filled.SwapHoriz),
                    Triple(ConvTellerTxType.POSTING_BUNGA, "Posting Bunga", Icons.Filled.Percent)
                ).forEach { (type, label, icon) ->
                    val selected = txType == type
                    FilterChip(
                        selected = selected,
                        onClick = { txType = type; formError = null },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KonvPrimary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("conv_teller_tab_${type.name}")
                    )
                }
            }

            ConvCustomerAccountDropdown(
                label = if (txType == ConvTellerTxType.TRANSFER_KLIRING) "Rekening Pengirim" else "Rekening Nasabah Konvensional",
                customers = state.convCustomers,
                selectedAccountNumber = sourceAccount,
                onSelect = { sourceAccount = it.accountNumber; formError = null }
            )

            if (txType == ConvTellerTxType.TRANSFER_KLIRING) {
                ConvCustomerAccountDropdown(
                    label = "Rekening Tujuan",
                    customers = state.convCustomers,
                    selectedAccountNumber = targetAccount,
                    onSelect = { targetAccount = it.accountNumber; formError = null }
                )

                Text(
                    text = "Pilih Kanal Transfer & Biaya Admin",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0L to "Overbooking (Rp 0)",
                        2_500L to "BI-FAST (Rp 2.500)",
                        25_000L to "RTGS (Rp 25.000)"
                    ).forEach { (fee, label) ->
                        FilterChip(
                            selected = adminFee == fee,
                            onClick = { adminFee = fee },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = KonvContainer)
                        )
                    }
                }
            }

            if (txType == ConvTellerTxType.POSTING_BUNGA) {
                val chosen = state.convCustomers.find { it.accountNumber == sourceAccount }
                if (chosen != null) {
                    val gross = ((chosen.balance * (chosen.annualInterestRatePct / 100.0)) / 12.0).roundToLong().coerceAtLeast(1_000L)
                    val tax = if (chosen.balance > 7_500_000L) (gross * 20L) / 100L else 0L
                    val net = (gross - tax).coerceAtLeast(1L)
                    Surface(
                        color = KonvContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KonvPrimary.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Simulasi Bunga Bulanan (${String.format("%.2f%%", chosen.annualInterestRatePct)} p.a.)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = KonvPrimary
                            )
                            Text(
                                text = "Bunga Bruto: ${BankFormatters.formatRupiah(gross)} • PPh 20% (> Rp 7,5 Jt): ${BankFormatters.formatRupiah(tax)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            Text(
                                text = "Bunga Bersih Dikreditkan: ${BankFormatters.formatRupiah(net)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = KonvPrimary
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit); formError = null },
                    label = { Text("Nominal Transaksi (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("conv_teller_amount_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        500_000L to "Rp 500rb",
                        2_000_000L to "Rp 2 Jt",
                        6_000_000L to "Rp 6 Jt (ACC Kacab)",
                        10_000_000L to "Rp 10 Jt"
                    ).forEach { (preset, label) ->
                        FilterChip(
                            selected = parsedAmount == preset,
                            onClick = { amountText = preset.toString(); formError = null },
                            label = { Text(label) }
                        )
                    }
                }

                if (requiresSupervisor) {
                    Surface(
                        color = InbiGoldContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, InbiGold)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = InbiGoldDeep)
                            Text(
                                text = "SOP Konvensional: Penarikan tunai > Rp 5.000.000 wajib Otorisasi Kepala Cabang / Supervisor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InbiGoldDeep
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Berita / Keterangan Slip") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (formError != null) {
                Text(text = formError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val err = onSubmitConvTellerTx(
                        txType,
                        sourceAccount,
                        if (txType == ConvTellerTxType.TRANSFER_KLIRING) targetAccount else null,
                        parsedAmount,
                        if (txType == ConvTellerTxType.TRANSFER_KLIRING) adminFee else 0L,
                        description
                    )
                    formError = err
                    if (err == null) description = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = KonvPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("conv_teller_submit_button")
            ) {
                Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    when {
                        requiresSupervisor -> "Proses & Minta ACC Kepala Cabang"
                        txType == ConvTellerTxType.POSTING_BUNGA -> "Posting Bunga & PPh 20%"
                        else -> "Proses & Cetak Slip Konvensional"
                    }
                )
            }
        }
    }
}

@Composable
private fun TellerHistoryCard(
    transactions: List<BankTransaction>,
    onViewReceipt: (BankTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Log Validasi & Struk Syariah (${transactions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            transactions.forEachIndexed { idx, tx ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                TellerHistoryRow(
                    title = tx.type.label,
                    badge = if (tx.bosmAuthorized) "BOSM OK" else null,
                    amount = tx.amount,
                    subtitle = "${tx.customerName} (${tx.accountNumber}) • ${tx.refNo}",
                    timestamp = tx.timestamp,
                    accent = BsiEmeraldDeep,
                    onClickReceipt = { onViewReceipt(tx) }
                )
            }
        }
    }
}

@Composable
private fun ConvTellerHistoryCard(
    transactions: List<ConvBankTransaction>,
    onViewConvReceipt: (ConvBankTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, KonvPrimary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Log Validasi & Slip Konvensional (${transactions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = KonvPrimary
            )

            transactions.forEachIndexed { idx, tx ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                TellerHistoryRow(
                    title = tx.type.label,
                    badge = if (tx.supervisorAuthorized) "ACC KACAB" else null,
                    amount = tx.amount,
                    subtitle = "${tx.customerName} (${tx.accountNumber}) • ${tx.refNo}",
                    timestamp = tx.timestamp,
                    accent = KonvPrimary,
                    onClickReceipt = { onViewConvReceipt(tx) }
                )
            }
        }
    }
}

@Composable
private fun TellerHistoryRow(
    title: String,
    badge: String?,
    amount: Long,
    subtitle: String,
    timestamp: String,
    accent: Color,
    onClickReceipt: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (!badge.isNullOrBlank()) {
                    Surface(color = InbiGoldContainer, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InbiGoldDeep,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = BankFormatters.formatRupiah(amount),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = timestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onClickReceipt, modifier = Modifier.height(36.dp)) {
                Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Struk", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
