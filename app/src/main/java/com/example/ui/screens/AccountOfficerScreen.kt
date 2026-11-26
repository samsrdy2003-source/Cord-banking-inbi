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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.ConvCreditFacility
import com.example.model.ConvCreditProduct
import com.example.model.FinancingProduct
import com.example.model.MurabahahFinancing
import com.example.ui.BankLabUiState
import com.example.ui.components.ConvCustomerAccountDropdown
import com.example.ui.components.CustomerAccountDropdown
import com.example.ui.theme.BsiEmeraldBright
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiEmeraldLightContainer
import com.example.ui.theme.BsiSuccess
import com.example.ui.theme.InbiGoldContainer
import com.example.ui.theme.InbiGoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KonvContainer
import com.example.ui.theme.KonvPrimary
import com.example.ui.theme.KonvSecondary
import kotlin.math.roundToLong

@Composable
fun AccountOfficerScreen(
    state: BankLabUiState,
    onSubmitDisbursement: (
        accountNumber: String,
        product: FinancingProduct,
        purpose: String,
        costPrice: Long,
        bankMargin: Long,
        tenorMonths: Int
    ) -> String?,
    onPayInstallment: (contractNo: String, deductFromAccount: Boolean) -> String?,
    onSubmitConvCredit: (
        accountNumber: String,
        product: ConvCreditProduct,
        purpose: String,
        principalAmount: Long,
        annualInterestRatePct: Double,
        tenorMonths: Int
    ) -> String?,
    onPayConvInstallment: (contractNo: String, deductFromAccount: Boolean) -> String?
) {
    var installmentTarget by remember { mutableStateOf<MurabahahFinancing?>(null) }
    var convInstallmentTarget by remember { mutableStateOf<ConvCreditFacility?>(null) }
    var paymentError by remember { mutableStateOf<String?>(null) }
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
                    MurabahahFormCard(
                        state = state,
                        onSubmitDisbursement = onSubmitDisbursement,
                        modifier = Modifier.weight(1.05f)
                    )
                    ActiveFinancingListCard(
                        financings = state.financings,
                        onRequestInstallment = { paymentError = null; installmentTarget = it },
                        modifier = Modifier.weight(0.95f)
                    )
                } else {
                    ConvCreditFormCard(
                        state = state,
                        onSubmitConvCredit = onSubmitConvCredit,
                        modifier = Modifier.weight(1.05f)
                    )
                    ActiveConvCreditListCard(
                        credits = state.convCredits,
                        onRequestInstallment = { paymentError = null; convInstallmentTarget = it },
                        modifier = Modifier.weight(0.95f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isSyariah) {
                    MurabahahFormCard(
                        state = state,
                        onSubmitDisbursement = onSubmitDisbursement,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ActiveFinancingListCard(
                        financings = state.financings,
                        onRequestInstallment = { paymentError = null; installmentTarget = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    ConvCreditFormCard(
                        state = state,
                        onSubmitConvCredit = onSubmitConvCredit,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ActiveConvCreditListCard(
                        credits = state.convCredits,
                        onRequestInstallment = { paymentError = null; convInstallmentTarget = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    installmentTarget?.let { contract ->
        val isLast = contract.paidInstallments + 1 >= contract.tenorMonths
        val dueAmount = if (isLast) contract.remainingReceivable else minOf(contract.monthlyInstallment, contract.remainingReceivable)
        AlertDialog(
            onDismissRequest = { installmentTarget = null },
            title = { Text("Bayar Angsuran Syariah") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "${contract.contractNo} • ${contract.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(text = "Angsuran ke-${contract.paidInstallments + 1} dari ${contract.tenorMonths} bulan", style = MaterialTheme.typography.bodySmall)
                    Surface(color = BsiEmeraldLightContainer.copy(alpha = 0.65f), shape = RoundedCornerShape(10.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Text("Nominal Angsuran", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = BankFormatters.formatRupiah(dueAmount),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = BsiEmeraldDeep
                            )
                        }
                    }
                    if (paymentError != null) {
                        Text(text = paymentError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Text(
                        text = "Otomatis membentuk Jurnal PSAK Syariah:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val err = onPayInstallment(contract.contractNo, true)
                        if (err != null) paymentError = err else installmentTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep)
                ) { Text("Autodebet Rekening") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { installmentTarget = null }) { Text("Batal") }
                    OutlinedButton(onClick = {
                        val err = onPayInstallment(contract.contractNo, false)
                        if (err != null) paymentError = err else installmentTarget = null
                    }) { Text("Bayar Tunai") }
                }
            }
        )
    }

    convInstallmentTarget?.let { credit ->
        val nextNum = credit.paidInstallments + 1
        val isLast = nextNum >= credit.tenorMonths
        val basePrincipal = credit.principalAmount / credit.tenorMonths
        val principalPortion = if (isLast) credit.remainingPrincipal else minOf(basePrincipal, credit.remainingPrincipal)
        val baseInterest = credit.totalInterestAmount / credit.tenorMonths
        val interestPortion = if (isLast) (credit.totalInterestAmount - baseInterest * (credit.tenorMonths - 1)).coerceAtLeast(0L) else baseInterest
        val totalDue = principalPortion + interestPortion

        AlertDialog(
            onDismissRequest = { convInstallmentTarget = null },
            title = { Text("Bayar Angsuran Kredit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "${credit.contractNo} • ${credit.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(text = "Angsuran ke-$nextNum dari ${credit.tenorMonths} bulan", style = MaterialTheme.typography.bodySmall)
                    Surface(color = KonvContainer.copy(alpha = 0.7f), shape = RoundedCornerShape(10.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Total Tagihan (Pokok + Bunga)", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = BankFormatters.formatRupiah(totalDue),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = KonvPrimary
                            )
                            Text(
                                text = "Pokok ${BankFormatters.formatRupiah(principalPortion)} • Bunga ${BankFormatters.formatRupiah(interestPortion)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                    if (paymentError != null) {
                        Text(text = paymentError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val err = onPayConvInstallment(credit.contractNo, true)
                        if (err != null) paymentError = err else convInstallmentTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KonvPrimary)
                ) { Text("Autodebet Rekening") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { convInstallmentTarget = null }) { Text("Batal") }
                    OutlinedButton(onClick = {
                        val err = onPayConvInstallment(credit.contractNo, false)
                        if (err != null) paymentError = err else convInstallmentTarget = null
                    }) { Text("Bayar Tunai") }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MurabahahFormCard(
    state: BankLabUiState,
    onSubmitDisbursement: (String, FinancingProduct, String, Long, Long, Int) -> String?,
    modifier: Modifier = Modifier
) {
    var selectedAccount by remember(state.customers) {
        mutableStateOf(state.customers.firstOrNull()?.accountNumber.orEmpty())
    }
    var selectedProduct by remember { mutableStateOf(FinancingProduct.MITRAGUNA_BERKAH) }
    var purpose by remember { mutableStateOf("") }
    var costPriceText by remember { mutableStateOf("10000000") }
    var marginText by remember { mutableStateOf("1500000") }
    var tenorMonths by remember { mutableIntStateOf(12) }
    var formError by remember { mutableStateOf<String?>(null) }

    val costPrice = costPriceText.toLongOrNull() ?: 0L
    val bankMargin = if (selectedProduct == FinancingProduct.QARDHUL_HASAN) 0L else (marginText.toLongOrNull() ?: 0L)
    val sellingPrice = costPrice + bankMargin
    val monthlyInstallment = if (tenorMonths > 0) sellingPrice / tenorMonths else 0L
    val marginPct = if (costPrice > 0) (bankMargin.toDouble() / costPrice.toDouble() * 100.0) else 0.0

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
                Icon(Icons.Filled.RequestQuote, contentDescription = null, tint = BsiEmeraldDeep)
                Column {
                    Text(
                        text = "Pembiayaan Syariah (AO)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Murabahah, Mudharabah Modal Kerja, Ijarah & Qardhul Hasan",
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
                FinancingProduct.entries.forEach { product ->
                    val isSelected = selectedProduct == product
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedProduct = product
                            if (product == FinancingProduct.QARDHUL_HASAN) marginText = "0"
                            else if (marginText == "0") marginText = "1500000"
                        },
                        label = { Text(product.productName, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BsiEmeraldDeep,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Text(
                text = "${selectedProduct.akad} — ${selectedProduct.description}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CustomerAccountDropdown(
                label = "Nasabah Pemohon Pembiayaan",
                customers = state.customers,
                selectedAccountNumber = selectedAccount,
                onSelect = { selectedAccount = it.accountNumber; formError = null }
            )

            OutlinedTextField(
                value = purpose,
                onValueChange = { purpose = it; formError = null },
                label = { Text("Objek / Tujuan Akad *") },
                placeholder = { Text("Contoh: Modal Usaha UMKM / Renovasi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("ao_purpose_input")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = costPriceText,
                    onValueChange = { costPriceText = it.filter(Char::isDigit); formError = null },
                    label = { Text("Pokok / Plafon (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ao_cost_price_input")
                )
                OutlinedTextField(
                    value = if (selectedProduct == FinancingProduct.QARDHUL_HASAN) "0" else marginText,
                    onValueChange = { marginText = it.filter(Char::isDigit); formError = null },
                    enabled = selectedProduct != FinancingProduct.QARDHUL_HASAN,
                    label = { Text("Margin / Ujrah (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ao_margin_input")
                )
            }

            Text(text = "Pilih Tenor Pembiayaan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(6, 12, 24, 36, 60).forEach { months ->
                    FilterChip(
                        selected = tenorMonths == months,
                        onClick = { tenorMonths = months },
                        label = { Text("$months Bln") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BsiEmeraldDeep, selectedLabelColor = Color.White)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BsiEmeraldBright.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Kewajiban Akad", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = BankFormatters.formatRupiah(sellingPrice),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = BsiEmeraldDeep
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Angsuran / Bulan ($tenorMonths bln)", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = BankFormatters.formatRupiah(monthlyInstallment),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = BsiEmeraldDeep
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ekuivalen Margin Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format("%.2f%% flat", marginPct),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = InbiGoldDeep
                        )
                    }
                }
            }

            if (formError != null) {
                Text(text = formError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val err = onSubmitDisbursement(selectedAccount, selectedProduct, purpose, costPrice, bankMargin, tenorMonths)
                    formError = err
                    if (err == null) purpose = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ao_disburse_button")
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ajukan & Cairkan (Otorisasi BOSM)")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConvCreditFormCard(
    state: BankLabUiState,
    onSubmitConvCredit: (String, ConvCreditProduct, String, Long, Double, Int) -> String?,
    modifier: Modifier = Modifier
) {
    var selectedAccount by remember(state.convCustomers) {
        mutableStateOf(state.convCustomers.firstOrNull()?.accountNumber.orEmpty())
    }
    var selectedProduct by remember { mutableStateOf(ConvCreditProduct.KMK) }
    var purpose by remember { mutableStateOf("") }
    var principalText by remember { mutableStateOf("20000000") }
    var rateText by remember { mutableStateOf(ConvCreditProduct.KMK.defaultAnnualRatePct.toString()) }
    var tenorMonths by remember { mutableIntStateOf(12) }
    var formError by remember { mutableStateOf<String?>(null) }

    val principal = principalText.toLongOrNull() ?: 0L
    val rate = rateText.toDoubleOrNull() ?: selectedProduct.defaultAnnualRatePct
    val totalInterest = (principal * (rate / 100.0) * (tenorMonths / 12.0)).roundToLong()
    val provision = (principal * (selectedProduct.provisionRatePct / 100.0)).roundToLong()
    val totalRepayment = principal + totalInterest
    val monthlyInstallment = if (tenorMonths > 0) totalRepayment / tenorMonths else 0L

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
                Icon(Icons.Filled.RequestQuote, contentDescription = null, tint = KonvPrimary)
                Column {
                    Text(
                        text = "Kredit Konvensional (Credit Officer)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KonvPrimary
                    )
                    Text(
                        text = "KMK, KTA Multiguna, KPR & Kredit Investasi • Provisi & Bunga p.a.",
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
                ConvCreditProduct.entries.forEach { product ->
                    val isSelected = selectedProduct == product
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedProduct = product
                            rateText = product.defaultAnnualRatePct.toString()
                        },
                        label = { Text(product.productName, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = KonvPrimary, selectedLabelColor = Color.White)
                    )
                }
            }

            Text(
                text = "${selectedProduct.interestMethod} • Provisi ${selectedProduct.provisionRatePct}% — ${selectedProduct.description}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ConvCustomerAccountDropdown(
                label = "Debitur Pemohon Kredit",
                customers = state.convCustomers,
                selectedAccountNumber = selectedAccount,
                onSelect = { selectedAccount = it.accountNumber; formError = null }
            )

            OutlinedTextField(
                value = purpose,
                onValueChange = { purpose = it; formError = null },
                label = { Text("Tujuan Penggunaan Kredit *") },
                placeholder = { Text("Contoh: Modal Kerja Ekspansi Toko / KPR") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("conv_ao_purpose_input")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it.filter(Char::isDigit); formError = null },
                    label = { Text("Plafon Kredit (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.58f)
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { c -> c.isDigit() || c == '.' }; formError = null },
                    label = { Text("Bunga (% p.a.)") },
                    leadingIcon = { Icon(Icons.Filled.Percent, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.42f)
                )
            }

            Text(text = "Tenor Kredit (Bulan)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(6, 12, 24, 36, 60).forEach { months ->
                    FilterChip(
                        selected = tenorMonths == months,
                        onClick = { tenorMonths = months },
                        label = { Text("$months Bln") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = KonvPrimary, selectedLabelColor = Color.White)
                    )
                }
            }

            Surface(
                color = KonvContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, KonvSecondary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estimasi Total Bunga", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = BankFormatters.formatRupiah(totalInterest),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = KonvPrimary
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Biaya Provisi (${selectedProduct.provisionRatePct}%)", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = BankFormatters.formatRupiah(provision),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = InbiGoldDeep
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Angsuran / Bulan ($tenorMonths bln)", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = BankFormatters.formatRupiah(monthlyInstallment),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = KonvPrimary
                        )
                    }
                }
            }

            if (formError != null) {
                Text(text = formError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val err = onSubmitConvCredit(selectedAccount, selectedProduct, purpose, principal, rate, tenorMonths)
                    formError = err
                    if (err == null) purpose = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = KonvPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("conv_ao_disburse_button")
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Realisasi Kredit (ACC Kepala Cabang)")
            }
        }
    }
}

@Composable
private fun ActiveFinancingListCard(
    financings: List<MurabahahFinancing>,
    onRequestInstallment: (MurabahahFinancing) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = BsiEmeraldDeep)
                Text(text = "Pembiayaan Syariah Aktif (${financings.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (financings.isEmpty()) {
                Text(text = "Belum ada kontrak pembiayaan syariah aktif.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                financings.forEach { f ->
                    val progress = (f.paidInstallments.toFloat() / f.tenorMonths.toFloat()).coerceIn(0f, 1f)
                    FacilityItemCard(
                        title = "${f.product.productName} • ${f.contractNo}",
                        customerLine = "${f.customerName} (${f.accountNumber})",
                        purposeLine = "Objek: ${f.purpose}",
                        installmentLine = "Angsuran: ${BankFormatters.formatRupiah(f.monthlyInstallment)}/bln",
                        remainingLine = "Sisa: ${BankFormatters.formatRupiah(f.remainingReceivable)}",
                        progress = progress,
                        progressText = "${f.paidInstallments} / ${f.tenorMonths} Bulan",
                        isPaidOff = f.isPaidOff,
                        paidOffText = "Akad Syariah Telah Lunas",
                        nextPayText = "Bayar Angsuran ke-${f.paidInstallments + 1}",
                        accent = BsiEmeraldDeep,
                        testTag = "pay_installment_${f.contractNo}",
                        onPayClick = { onRequestInstallment(f) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveConvCreditListCard(
    credits: List<ConvCreditFacility>,
    onRequestInstallment: (ConvCreditFacility) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, KonvPrimary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = KonvPrimary)
                Text(
                    text = "Fasilitas Kredit Konvensional (${credits.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KonvPrimary
                )
            }

            if (credits.isEmpty()) {
                Text(text = "Belum ada fasilitas kredit aktif.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                credits.forEach { c ->
                    val progress = (c.paidInstallments.toFloat() / c.tenorMonths.toFloat()).coerceIn(0f, 1f)
                    FacilityItemCard(
                        title = "${c.product.productName} • ${c.contractNo}",
                        customerLine = "${c.customerName} (${c.accountNumber}) • Bunga ${String.format("%.2f%%", c.annualInterestRatePct)} p.a.",
                        purposeLine = "Tujuan: ${c.purpose}",
                        installmentLine = "Angsuran: ${BankFormatters.formatRupiah(c.monthlyInstallment)}/bln",
                        remainingLine = "Baki Debet: ${BankFormatters.formatRupiah(c.remainingPrincipal)}",
                        progress = progress,
                        progressText = "${c.paidInstallments} / ${c.tenorMonths} Bulan",
                        isPaidOff = c.isPaidOff,
                        paidOffText = "Fasilitas Kredit Lunas",
                        nextPayText = "Bayar Angsuran ke-${c.paidInstallments + 1}",
                        accent = KonvPrimary,
                        testTag = "pay_conv_installment_${c.contractNo}",
                        onPayClick = { onRequestInstallment(c) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FacilityItemCard(
    title: String,
    customerLine: String,
    purposeLine: String,
    installmentLine: String,
    remainingLine: String,
    progress: Float,
    progressText: String,
    isPaidOff: Boolean,
    paidOffText: String,
    nextPayText: String,
    accent: Color,
    testTag: String,
    onPayClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(text = customerLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(color = if (isPaidOff) Color(0xFFD1FAE5) else InbiGoldContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = if (isPaidOff) "LUNAS" else "AKTIF",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaidOff) BsiSuccess else InbiGoldDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(text = purposeLine, style = MaterialTheme.typography.bodySmall)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = installmentLine, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily)
                Text(
                    text = remainingLine,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Progress Angsuran", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = progressText, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily)
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
            }
            if (!isPaidOff) {
                Button(
                    onClick = onPayClick,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag(testTag)
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(nextPayText)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BsiSuccess, modifier = Modifier.size(16.dp))
                    Text(text = paidOffText, style = MaterialTheme.typography.labelMedium, color = BsiSuccess)
                }
            }
        }
    }
}
