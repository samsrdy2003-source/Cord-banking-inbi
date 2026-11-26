package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.BankSystemMode
import com.example.model.DEFAULT_SYARIAH_REGULATIONS
import com.example.model.RegulationCategory
import com.example.model.SyariahRegulationDoc
import com.example.ui.AiChatMessage
import com.example.ui.AiUiState
import com.example.ui.BankLabUiState
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiEmeraldLightContainer
import com.example.ui.theme.BsiSurfaceCardLight
import com.example.ui.theme.InbiGold
import com.example.ui.theme.InbiGoldContainer
import com.example.ui.theme.InbiGoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KonvContainer
import com.example.ui.theme.KonvPrimary

@Composable
fun ShariaAiScreen(
    state: BankLabUiState,
    onSendQuery: (question: String, includeLiveLabMetrics: Boolean) -> Unit,
    onDismissError: () -> Unit,
    onUpdateRegulationSearch: (String) -> Unit,
    onSelectRegulationCategory: (RegulationCategory) -> Unit,
    onSaveRegulation: (
        regId: String,
        code: String,
        title: String,
        category: RegulationCategory,
        relatedModule: String,
        summary: String,
        journalGuide: String,
        keywordsRaw: String
    ) -> String?
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val isSyariah = state.selectedBankMode == BankSystemMode.SYARIAH
    val accentColor = if (isSyariah) BsiEmeraldDeep else KonvPrimary
    val bannerBg = if (isSyariah) BsiEmeraldLightContainer else KonvContainer

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = BsiSurfaceCardLight,
            contentColor = accentColor,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = accentColor
                    )
                }
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Pustaka PSAK & Regulasi", maxLines = 1) },
                icon = { Icon(Icons.Filled.LibraryBooks, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("tab_kb_regulations")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Asisten AI Gemini", maxLines = 1) },
                icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("tab_ai_chat")
            )
        }

        if (selectedTab == 0) {
            KnowledgeBaseTab(
                state = state,
                accentColor = accentColor,
                bannerBg = bannerBg,
                onUpdateSearch = onUpdateRegulationSearch,
                onSelectCategory = onSelectRegulationCategory,
                onSaveRegulation = onSaveRegulation,
                onAskAiForRegulation = { reg ->
                    selectedTab = 1
                    onSendQuery(
                        "Jelaskan penerapan ${reg.code} (${reg.title}) pada modul ${reg.relatedModule} dalam simulasi Mini Bank INBI, beserta panduan jurnal akuntansinya.",
                        false
                    )
                }
            )
        } else {
            AiAssistantTab(
                state = state,
                isSyariah = isSyariah,
                accentColor = accentColor,
                bannerBg = bannerBg,
                onSendQuery = onSendQuery,
                onDismissError = onDismissError
            )
        }
    }
}

@Composable
private fun KnowledgeBaseTab(
    state: BankLabUiState,
    accentColor: Color,
    bannerBg: Color,
    onUpdateSearch: (String) -> Unit,
    onSelectCategory: (RegulationCategory) -> Unit,
    onSaveRegulation: (
        regId: String,
        code: String,
        title: String,
        category: RegulationCategory,
        relatedModule: String,
        summary: String,
        journalGuide: String,
        keywordsRaw: String
    ) -> String?,
    onAskAiForRegulation: (SyariahRegulationDoc) -> Unit
) {
    var editingReg by remember { mutableStateOf<SyariahRegulationDoc?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val sourceRegulations = remember(state.regulations, state.isLoadingRegulations) {
        if (state.regulations.isNotEmpty() || state.isLoadingRegulations) {
            state.regulations
        } else {
            DEFAULT_SYARIAH_REGULATIONS
        }
    }

    val filteredRegulations by remember(
        sourceRegulations,
        state.regulationSearchQuery,
        state.regulationCategoryFilter
    ) {
        derivedStateOf {
            sourceRegulations.filter {
                it.matchesSearch(state.regulationSearchQuery, state.regulationCategoryFilter)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = bannerBg.copy(alpha = 0.72f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.MenuBook, contentDescription = null, tint = accentColor)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pustaka PSAK Syariah, Fatwa DSN-MUI & Regulasi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = "${filteredRegulations.size} dari ${sourceRegulations.size} dokumen acuan praktikum (tersinkron Firestore).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.isClassDosen) {
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_regulation_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Tambah regulasi", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        OutlinedTextField(
            value = state.regulationSearchQuery,
            onValueChange = onUpdateSearch,
            placeholder = { Text("Cari PSAK 102, Murabahah, Wadiah, BOSM, PPh 20%...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Cari regulasi") },
            trailingIcon = {
                if (state.regulationSearchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onUpdateSearch("") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Clear, contentDescription = "Hapus pencarian")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("kb_search_input")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(RegulationCategory.entries) { category ->
                val selected = state.regulationCategoryFilter == category
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(category) },
                    label = { Text(category.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentColor,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("kb_cat_${category.name}")
                )
            }
        }

        if (state.isLoadingRegulations && state.regulations.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = accentColor)
                    Text(
                        text = "Memuat pustaka PSAK & regulasi dari Firestore...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (filteredRegulations.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = BsiSurfaceCardLight,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Regulasi tidak ditemukan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Coba kata kunci lain (mis. PSAK 102, Mudharabah, ZISWAF, BOSM) atau tampilkan semua kategori.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                onUpdateSearch("")
                                onSelectCategory(RegulationCategory.SEMUA)
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Tampilkan Semua Regulasi")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(
                    items = filteredRegulations,
                    key = { it.regId.ifBlank { it.id.ifBlank { it.code } } }
                ) { reg ->
                    RegulationCard(
                        regulation = reg,
                        accentColor = accentColor,
                        canEdit = state.isClassDosen,
                        onEdit = { editingReg = reg },
                        onAskAi = { onAskAiForRegulation(reg) }
                    )
                }
            }
        }
    }

    if (showCreateDialog || editingReg != null) {
        RegulationEditorDialog(
            initial = editingReg,
            accentColor = accentColor,
            onDismiss = {
                showCreateDialog = false
                editingReg = null
            },
            onSave = { regId, code, title, category, module, summary, journalGuide, keywords ->
                val err = onSaveRegulation(regId, code, title, category, module, summary, journalGuide, keywords)
                if (err == null) {
                    showCreateDialog = false
                    editingReg = null
                }
                err
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegulationCard(
    regulation: SyariahRegulationDoc,
    accentColor: Color,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onAskAi: () -> Unit
) {
    val isKonv = regulation.category == RegulationCategory.SAK_KONV.label
    val cardAccent = if (isKonv) KonvPrimary else accentColor
    val badgeBg = if (isKonv) KonvContainer else BsiEmeraldLightContainer

    Surface(
        color = BsiSurfaceCardLight,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.25f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reg_card_${regulation.regId.ifBlank { regulation.code }}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = cardAccent,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = regulation.code,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = regulation.category,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cardAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (canEdit) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit ${regulation.code}",
                            tint = cardAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = regulation.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Filled.Bookmark,
                    contentDescription = null,
                    tint = InbiGoldDeep,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Simulasi Terkait: ${regulation.relatedModule}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InbiGoldDeep
                )
            }

            Text(
                text = regulation.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (regulation.journalGuide.isNotBlank()) {
                Surface(
                    color = InbiGoldContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, InbiGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Panduan Jurnal Simulasi:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InbiGoldDeep
                        )
                        Text(
                            text = regulation.journalGuide,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (regulation.keywords.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    regulation.keywords.take(6).forEach { kw ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "#$kw",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onAskAi,
                border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("kb_ask_ai_${regulation.regId.ifBlank { regulation.code }}")
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = cardAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tanyakan Detail ke Asisten AI", color = cardAccent)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegulationEditorDialog(
    initial: SyariahRegulationDoc?,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (
        regId: String,
        code: String,
        title: String,
        category: RegulationCategory,
        relatedModule: String,
        summary: String,
        journalGuide: String,
        keywordsRaw: String
    ) -> String?
) {
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var selectedCategory by remember {
        mutableStateOf(
            RegulationCategory.entries.firstOrNull {
                it != RegulationCategory.SEMUA && it.label == initial?.category
            } ?: RegulationCategory.PSAK_SYARIAH
        )
    }
    var relatedModule by remember { mutableStateOf(initial?.relatedModule ?: "") }
    var summary by remember { mutableStateOf(initial?.summary ?: "") }
    var journalGuide by remember { mutableStateOf(initial?.journalGuide ?: "") }
    var keywords by remember { mutableStateOf(initial?.keywords?.joinToString(", ") ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = BsiSurfaceCardLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initial == null) "Tambah PSAK / Regulasi Baru" else "Edit ${initial.code}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Kode PSAK / Fatwa") },
                    placeholder = { Text("Cth: PSAK 106") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Regulasi") },
                    placeholder = { Text("Cth: Akuntansi Musyarakah") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RegulationCategory.entries.filter { it != RegulationCategory.SEMUA }.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = relatedModule,
                    onValueChange = { relatedModule = it },
                    label = { Text("Modul Praktikum Terkait") },
                    placeholder = { Text("Cth: AO • Pembiayaan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Ringkasan Ketentuan") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = journalGuide,
                    onValueChange = { journalGuide = it },
                    label = { Text("Panduan Ayat Jurnal") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it },
                    label = { Text("Kata Kunci (pisahkan dengan koma)") },
                    placeholder = { Text("musyarakah, syirkah, bagi hasil") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Batal")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            errorMessage = onSave(
                                initial?.regId.orEmpty(),
                                code,
                                title,
                                selectedCategory,
                                relatedModule,
                                summary,
                                journalGuide,
                                keywords
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Simpan ke Firestore")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAssistantTab(
    state: BankLabUiState,
    isSyariah: Boolean,
    accentColor: Color,
    bannerBg: Color,
    onSendQuery: (question: String, includeLiveLabMetrics: Boolean) -> Unit,
    onDismissError: () -> Unit
) {
    var inputQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.aiMessages.size) {
        if (state.aiMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.aiMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = bannerBg.copy(alpha = 0.72f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = accentColor)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Asisten Dual Core Banking Gemini + Google Search",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = if (isSyariah) {
                            "Konsultasi Akad Syariah, PSAK 101–109, Fatwa DSN-MUI & SOP BSI terkini."
                        } else {
                            "Konsultasi Perbankan Konvensional, Bunga/PPh 20%, Kliring/RTGS, Kredit & SAK."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AssistChip(
                onClick = {
                    onSendQuery(
                        "Analisis kondisi DPK, penyaluran pembiayaan/kredit, dan keseimbangan jurnal unit Bank Syariah maupun Bank Konvensional Mini Bank INBI saat ini.",
                        true
                    )
                },
                label = { Text("Analisis Dual Lab") },
                leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            if (isSyariah) {
                AssistChip(
                    onClick = {
                        onSendQuery(
                            "Jelaskan perbedaan perlakuan akuntansi PSAK 102 (Murabahah), PSAK 105 (Mudharabah), dan PSAK 107 (Ijarah) beserta contoh ayat jurnalnya.",
                            false
                        )
                    },
                    label = { Text("PSAK 102 / 105 / 107") }
                )
            } else {
                AssistChip(
                    onClick = {
                        onSendQuery(
                            "Jelaskan perhitungan bunga tabungan/deposito bank konvensional, pemotongan PPh Pasal 4(2) 20%, provisi kredit KMK/KPR, dan ayat jurnal SAK-nya.",
                            false
                        )
                    },
                    label = { Text("Bunga, PPh 20% & Kredit SAK") }
                )
            }
            AssistChip(
                onClick = {
                    onSendQuery(
                        "Cari informasi terbaru mengenai perkembangan regulasi OJK dan BI-FAST untuk bank syariah dan bank umum konvensional tahun 2025-2026.",
                        false
                    )
                },
                label = { Text("Regulasi OJK & BI-FAST") },
                leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.aiMessages, key = { it.id }) { msg ->
                AiChatBubble(message = msg, accentColor = accentColor)
            }

            if (state.aiUiState is AiUiState.Loading) {
                item {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accentColor)
                            Text(text = "Menganalisis dengan Gemini & referensi perbankan...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (state.aiUiState is AiUiState.Error) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(text = state.aiUiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = onDismissError, modifier = Modifier.heightIn(min = 48.dp)) { Text("Tutup") }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputQuery,
                onValueChange = { inputQuery = it },
                placeholder = { Text("Tanya akad Syariah, bunga Konvensional, atau PSAK/SAK...") },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_query_input")
            )
            IconButton(
                onClick = {
                    val q = inputQuery.trim()
                    if (q.isNotBlank()) {
                        onSendQuery(q, false)
                        inputQuery = ""
                    }
                },
                enabled = state.aiUiState !is AiUiState.Loading && inputQuery.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = accentColor, contentColor = Color.White),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("ai_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim pertanyaan")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiChatBubble(message: AiChatMessage, accentColor: Color) {
    val uriHandler = LocalUriHandler.current

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            color = if (message.isUser) accentColor else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                )

                if (message.sources.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Sumber Google Search Grounding:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InbiGoldDeep
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            message.sources.take(4).forEach { source ->
                                Surface(
                                    onClick = { runCatching { uriHandler.openUri(source.uri) } },
                                    color = InbiGoldContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, InbiGold.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Public, contentDescription = null, tint = InbiGoldDeep, modifier = Modifier.size(12.dp))
                                        Text(text = source.title, style = MaterialTheme.typography.labelSmall, color = InbiGoldDeep)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
