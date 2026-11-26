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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.model.ConvCustomerAccount
import com.example.model.ConvSavingsProduct
import com.example.model.CustomerAccount
import com.example.model.SavingsProduct
import com.example.ui.BankLabUiState
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiEmeraldLightContainer
import com.example.ui.theme.InbiGold
import com.example.ui.theme.InbiGoldContainer
import com.example.ui.theme.InbiGoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KonvContainer
import com.example.ui.theme.KonvPrimary

@Composable
fun CustomerServiceScreen(
    state: BankLabUiState,
    onOpenAccount: (
        fullName: String,
        nik: String,
        phone: String,
        email: String,
        address: String,
        occupation: String,
        product: SavingsProduct,
        nisbahCustomer: Int,
        initialDeposit: Long
    ) -> String?,
    onOpenConvAccount: (
        fullName: String,
        nik: String,
        phone: String,
        email: String,
        address: String,
        occupation: String,
        product: ConvSavingsProduct,
        annualInterestRatePct: Double,
        initialDeposit: Long
    ) -> String?
) {
    var searchQuery by remember { mutableStateOf("") }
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
                    CsRegistrationFormCard(
                        onOpenAccount = onOpenAccount,
                        modifier = Modifier.weight(1.05f)
                    )
                    CsCustomerDirectoryCard(
                        customers = state.customers,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        modifier = Modifier.weight(0.95f)
                    )
                } else {
                    ConvCsRegistrationFormCard(
                        onOpenConvAccount = onOpenConvAccount,
                        modifier = Modifier.weight(1.05f)
                    )
                    ConvCsCustomerDirectoryCard(
                        customers = state.convCustomers,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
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
                    CsRegistrationFormCard(
                        onOpenAccount = onOpenAccount,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CsCustomerDirectoryCard(
                        customers = state.customers,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    ConvCsRegistrationFormCard(
                        onOpenConvAccount = onOpenConvAccount,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ConvCsCustomerDirectoryCard(
                        customers = state.convCustomers,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CsRegistrationFormCard(
    onOpenAccount: (String, String, String, String, String, String, SavingsProduct, Int, Long) -> String?,
    modifier: Modifier = Modifier
) {
    var fullName by remember { mutableStateOf("") }
    var nik by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var selectedProduct by remember { mutableStateOf(SavingsProduct.EASY_WADIAH) }
    var nisbahCustomer by remember { mutableIntStateOf(60) }
    var initialDepositText by remember { mutableStateOf("500000") }
    var formError by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = BsiEmeraldDeep)
                Column {
                    Text(
                        text = "Pendaftaran CIF & Rekening Syariah",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Unit Bank Syariah • Wadiah, Mudharabah, Haji, Deposito & Giro",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; formError = null },
                label = { Text("Nama Lengkap Sesuai KTP *") },
                placeholder = { Text("Contoh: Nurul Hidayah") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cs_fullname_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nik,
                    onValueChange = { if (it.length <= 16) nik = it.filter(Char::isDigit); formError = null },
                    label = { Text("NIK (16 Digit) *") },
                    placeholder = { Text("367105...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("cs_nik_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; formError = null },
                    label = { Text("No. HP / WA *") },
                    placeholder = { Text("0812...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("cs_phone_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = occupation,
                    onValueChange = { occupation = it },
                    label = { Text("Pekerjaan") },
                    placeholder = { Text("Mahasiswa / Karyawan") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Alamat Domisili") },
                placeholder = { Text("Kota Tangerang, Banten") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Pilih Produk Simpanan Syariah (BSI)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SavingsProduct.entries.forEach { product ->
                    val isSelected = selectedProduct == product
                    Surface(
                        onClick = {
                            selectedProduct = product
                            if ((initialDepositText.toLongOrNull() ?: 0L) < product.minInitialDeposit) {
                                initialDepositText = product.minInitialDeposit.toString()
                            }
                            formError = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) BsiEmeraldLightContainer.copy(alpha = 0.78f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) BsiEmeraldDeep else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("cs_product_${product.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.productName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) BsiEmeraldDeep else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Akad: ${product.akad} • Min. ${BankFormatters.formatRupiah(product.minInitialDeposit)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Produk dipilih", tint = BsiEmeraldDeep)
                            }
                        }
                    }
                }
            }

            if (selectedProduct.supportsNisbah) {
                Surface(
                    color = InbiGoldContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, InbiGold)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Nisbah Bagi Hasil (Mudharabah)",
                                style = MaterialTheme.typography.titleSmall,
                                color = InbiGoldDeep
                            )
                            Text(
                                text = "Nasabah $nisbahCustomer% : Bank ${100 - nisbahCustomer}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = BsiEmeraldDeep
                            )
                        }
                        Slider(
                            value = nisbahCustomer.toFloat(),
                            onValueChange = { nisbahCustomer = it.toInt().coerceIn(10, 90) },
                            valueRange = 10f..90f,
                            steps = 15,
                            colors = SliderDefaults.colors(thumbColor = BsiEmeraldDeep, activeTrackColor = BsiEmeraldDeep)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = initialDepositText,
                onValueChange = { initialDepositText = it.filter(Char::isDigit); formError = null },
                label = { Text("Setoran Awal (Rp) *") },
                prefix = { Text("Rp ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cs_initial_deposit_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(100_000L, 500_000L, 1_000_000L, 5_000_000L).forEach { preset ->
                    FilterChip(
                        selected = initialDepositText == preset.toString(),
                        onClick = { initialDepositText = preset.toString() },
                        label = { Text(BankFormatters.formatRupiah(preset)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BsiEmeraldLightContainer)
                    )
                }
            }

            if (formError != null) {
                Text(text = formError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val deposit = initialDepositText.toLongOrNull() ?: 0L
                    val err = onOpenAccount(
                        fullName, nik, phone, email, address, occupation,
                        selectedProduct, nisbahCustomer, deposit
                    )
                    if (err != null) {
                        formError = err
                    } else {
                        fullName = ""; nik = ""; phone = ""; email = ""; address = ""; occupation = ""
                        initialDepositText = "500000"
                        formError = null
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BsiEmeraldDeep),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cs_submit_button")
            ) {
                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buka CIF & Rekening Syariah")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConvCsRegistrationFormCard(
    onOpenConvAccount: (String, String, String, String, String, String, ConvSavingsProduct, Double, Long) -> String?,
    modifier: Modifier = Modifier
) {
    var fullName by remember { mutableStateOf("") }
    var nik by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var selectedProduct by remember { mutableStateOf(ConvSavingsProduct.TABUNGAN_REGULER) }
    var interestRateText by remember { mutableStateOf(ConvSavingsProduct.TABUNGAN_REGULER.defaultAnnualRatePct.toString()) }
    var initialDepositText by remember { mutableStateOf("500000") }
    var formError by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, KonvPrimary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = KonvPrimary)
                Column {
                    Text(
                        text = "Pendaftaran CIF & Rekening Konvensional",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KonvPrimary
                    )
                    Text(
                        text = "Unit Bank Konvensional • Suku Bunga Simpanan & Jurnal SAK",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; formError = null },
                label = { Text("Nama Lengkap Sesuai KTP *") },
                placeholder = { Text("Contoh: Hendra Kusuma") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("conv_cs_fullname_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nik,
                    onValueChange = { if (it.length <= 16) nik = it.filter(Char::isDigit); formError = null },
                    label = { Text("NIK (16 Digit) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; formError = null },
                    label = { Text("No. HP / WA *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = occupation,
                    onValueChange = { occupation = it },
                    label = { Text("Pekerjaan") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Alamat Domisili") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Pilih Produk Simpanan Konvensional",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ConvSavingsProduct.entries.forEach { product ->
                    val isSelected = selectedProduct == product
                    Surface(
                        onClick = {
                            selectedProduct = product
                            interestRateText = product.defaultAnnualRatePct.toString()
                            if ((initialDepositText.toLongOrNull() ?: 0L) < product.minInitialDeposit) {
                                initialDepositText = product.minInitialDeposit.toString()
                            }
                            formError = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) KonvContainer.copy(alpha = 0.8f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) KonvPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("conv_cs_product_${product.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.productName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) KonvPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${product.scheme} • Min. ${BankFormatters.formatRupiah(product.minInitialDeposit)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Produk dipilih", tint = KonvPrimary)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = interestRateText,
                    onValueChange = {
                        interestRateText = it.filter { c -> c.isDigit() || c == '.' }
                        formError = null
                    },
                    label = { Text("Suku Bunga (% p.a.)") },
                    leadingIcon = { Icon(Icons.Filled.Percent, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.45f)
                )
                OutlinedTextField(
                    value = initialDepositText,
                    onValueChange = { initialDepositText = it.filter(Char::isDigit); formError = null },
                    label = { Text("Setoran Awal (Rp) *") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.55f)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(100_000L, 1_000_000L, 5_000_000L, 10_000_000L).forEach { preset ->
                    FilterChip(
                        selected = initialDepositText == preset.toString(),
                        onClick = { initialDepositText = preset.toString() },
                        label = { Text(BankFormatters.formatRupiah(preset)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = KonvContainer)
                    )
                }
            }

            if (formError != null) {
                Text(text = formError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val deposit = initialDepositText.toLongOrNull() ?: 0L
                    val rate = interestRateText.toDoubleOrNull() ?: selectedProduct.defaultAnnualRatePct
                    val err = onOpenConvAccount(
                        fullName, nik, phone, email, address, occupation,
                        selectedProduct, rate, deposit
                    )
                    if (err != null) {
                        formError = err
                    } else {
                        fullName = ""; nik = ""; phone = ""; email = ""; address = ""; occupation = ""
                        initialDepositText = "500000"
                        formError = null
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = KonvPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("conv_cs_submit_button")
            ) {
                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buka CIF & Rekening Konvensional")
            }
        }
    }
}

@Composable
private fun CsCustomerDirectoryCard(
    customers: List<CustomerAccount>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = customers.filter {
        searchQuery.isBlank() ||
            it.fullName.contains(searchQuery, ignoreCase = true) ||
            it.accountNumber.contains(searchQuery) ||
            it.cif.contains(searchQuery, ignoreCase = true)
    }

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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Group, contentDescription = null, tint = BsiEmeraldDeep)
                Text(
                    text = "Master CIF Syariah (${customers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari nama, CIF, atau nomor rekening...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (filtered.isEmpty()) {
                Text(
                    text = "Tidak ada nasabah syariah yang cocok dengan pencarian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                filtered.forEach { customer ->
                    val nisbahText = if (customer.product.supportsNisbah) {
                        " • Nisbah ${customer.nisbahCustomer}:${customer.nisbahBank}"
                    } else ""
                    CustomerDirectoryRow(
                        fullName = customer.fullName,
                        cif = customer.cif,
                        accountNumber = customer.accountNumber,
                        balance = customer.balance,
                        subtitle = "${customer.product.productName}$nisbahText",
                        accent = BsiEmeraldDeep,
                        badgeBg = BsiEmeraldLightContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun ConvCsCustomerDirectoryCard(
    customers: List<ConvCustomerAccount>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = customers.filter {
        searchQuery.isBlank() ||
            it.fullName.contains(searchQuery, ignoreCase = true) ||
            it.accountNumber.contains(searchQuery) ||
            it.cif.contains(searchQuery, ignoreCase = true)
    }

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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Group, contentDescription = null, tint = KonvPrimary)
                Text(
                    text = "Master CIF Konvensional (${customers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KonvPrimary
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari nama, CIF, atau nomor rekening...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (filtered.isEmpty()) {
                Text(
                    text = "Tidak ada nasabah konvensional yang cocok dengan pencarian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                filtered.forEach { customer ->
                    CustomerDirectoryRow(
                        fullName = customer.fullName,
                        cif = customer.cif,
                        accountNumber = customer.accountNumber,
                        balance = customer.balance,
                        subtitle = "${customer.product.productName} • Bunga ${String.format("%.2f%%", customer.annualInterestRatePct)} p.a.",
                        accent = KonvPrimary,
                        badgeBg = KonvContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerDirectoryRow(
    fullName: String,
    cif: String,
    accountNumber: String,
    balance: Long,
    subtitle: String,
    accent: Color,
    badgeBg: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = cif,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rek: ${BankFormatters.formatAccountNumber(accountNumber)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily
                )
                Text(
                    text = BankFormatters.formatRupiah(balance),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Badge,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
