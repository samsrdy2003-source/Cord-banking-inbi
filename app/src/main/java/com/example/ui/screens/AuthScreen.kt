package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.firebase.GoogleSignInButton
import com.example.model.INBI_HEADER_TEXT
import com.example.model.PRIMARY_DOSEN_EMAIL
import com.example.ui.components.InbiEmblemLogo
import com.example.ui.theme.BsiEmeraldBright
import com.example.ui.theme.BsiEmeraldDarkContainer
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiEmeraldLightContainer
import com.example.ui.theme.BsiSurfaceCardLight
import com.example.ui.theme.BsiSurfaceLight
import com.example.ui.theme.InbiGold
import com.example.ui.theme.InbiGoldContainer
import com.example.ui.theme.InbiGoldDeep

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    var authError by remember { mutableStateOf<String?>(null) }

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
            val isWide = maxWidth >= 840.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1080.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuthCampusHero(modifier = Modifier.weight(1f))
                    AuthSignInCard(
                        authError = authError,
                        onAuthSuccess = {
                            authError = null
                            onAuthSuccess()
                        },
                        onAuthError = { authError = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AuthCampusHero(modifier = Modifier.fillMaxWidth())
                    AuthSignInCard(
                        authError = authError,
                        onAuthSuccess = {
                            authError = null
                            onAuthSuccess()
                        },
                        onAuthError = { authError = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthCampusHero(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = BsiEmeraldDeep),
        border = BorderStroke(1.5.dp, InbiGold)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            InbiEmblemLogo(size = 92.dp)
            Surface(
                color = BsiSurfaceCardLight,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, InbiGold)
            ) {
                Text(
                    text = "DUAL CORE BANKING ROLEPLAY LAB",
                    style = MaterialTheme.typography.labelMedium,
                    color = BsiEmeraldDarkContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = INBI_HEADER_TEXT,
                style = MaterialTheme.typography.titleMedium,
                color = BsiSurfaceCardLight,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            HorizontalDivider(color = InbiGold.copy(alpha = 0.45f))

            AuthFeatureRow(
                icon = Icons.Filled.AccountBalance,
                title = "Bank Syariah & Konvensional Terpisah",
                subtitle = "Praktik lengkap CS, Teller, Kredit/Pembiayaan, & Jurnal PSAK Syariah vs SAK Konvensional dalam dua unit terpisah."
            )
            AuthFeatureRow(
                icon = Icons.Filled.Lock,
                title = "Kunci Aplikasi & Sandi Dipegang Dosen",
                subtitle = "Mahasiswa di laptop, komputer, maupun HP hanya dapat masuk setelah Dosen membuka kunci dan membagikan sandi kelas."
            )
            AuthFeatureRow(
                icon = Icons.Filled.Groups,
                title = "Roleplay Pegawai Bank Multi-Perangkat",
                subtitle = "Otorisasi Supervisor (BOSM/Kacab), ZISWAF & Bagi Hasil, Kliring/BI-FAST, Posting Bunga & PPh 20%, serta Struk Cetak."
            )
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            color = BsiEmeraldBright.copy(alpha = 0.35f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = InbiGold, modifier = Modifier.size(20.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = BsiSurfaceCardLight,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = BsiEmeraldLightContainer
            )
        }
    }
}

@Composable
private fun AuthSignInCard(
    authError: String?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = BsiSurfaceCardLight),
        border = BorderStroke(1.dp, BsiEmeraldDeep.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = InbiGoldContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, InbiGold)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.LaptopMac, contentDescription = null, tint = InbiGoldDeep)
                    Text(
                        text = "Masuk menggunakan Akun Google masing-masing dari HP, Laptop, atau Komputer Lab untuk verifikasi perangkat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InbiGoldDeep,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Text(
                text = "Autentikasi Peserta Praktikum",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = BsiEmeraldDarkContainer
            )
            Text(
                text = "• Mahasiswa: login Google, masukkan Kode Kelas & Sandi Kunci dari Dosen, lalu tunggu ACC Dosen.\n• Dosen ($PRIMARY_DOSEN_EMAIL): memegang penuh kunci aplikasi, sandi akses mahasiswa, dan antrean ACC.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (authError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            GoogleSignInButton(
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )
        }
    }
}
