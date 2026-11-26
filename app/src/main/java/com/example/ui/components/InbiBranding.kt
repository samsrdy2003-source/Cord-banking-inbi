package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.INBI_HEADER_TEXT
import com.example.ui.theme.BsiEmeraldBright
import com.example.ui.theme.BsiEmeraldDarkContainer
import com.example.ui.theme.BsiEmeraldDeep
import com.example.ui.theme.BsiEmeraldLightContainer
import com.example.ui.theme.BsiSurfaceCardLight
import com.example.ui.theme.BsiSurfaceLight
import com.example.ui.theme.InbiGold
import com.example.ui.theme.InbiGoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.cos
import kotlin.math.sin

/**
 * Logo Resmi Khusus Kampus Institut Binamadani Indonesia (INBI) Tangerang.
 * Menampilkan bingkai perisai segilima akademik putih tulang & hijau pudar segar,
 * bintang delapan ilmu syariah, kubah institusi, buku terbuka pengetahuan perbankan,
 * untaian daun kehormatan kampus, serta pita resmi "INBI".
 */
@Composable
fun InbiEmblemLogo(
    modifier: Modifier = Modifier,
    size: Dp = 60.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Logo Resmi Kampus Institut Binamadani Indonesia (INBI)"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) / 2f

            // 1. Medali luar Putih Tulang dengan bingkai Hijau Pudar Segar & Emas Kampus
            drawCircle(
                color = BsiSurfaceCardLight,
                radius = r * 0.96f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = BsiEmeraldDeep,
                radius = r * 0.93f,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.07f)
            )
            drawCircle(
                color = InbiGold,
                radius = r * 0.85f,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.035f)
            )

            // 2. Perisai Resmi Kampus (Segilima Akademik Hijau Pudar Segar)
            val shieldCenterY = cy - r * 0.04f
            val shieldPath = Path().apply {
                moveTo(cx, shieldCenterY - r * 0.62f)
                lineTo(cx + r * 0.50f, shieldCenterY - r * 0.42f)
                lineTo(cx + r * 0.43f, shieldCenterY + r * 0.16f)
                quadraticTo(cx + r * 0.24f, shieldCenterY + r * 0.44f, cx, shieldCenterY + r * 0.56f)
                quadraticTo(cx - r * 0.24f, shieldCenterY + r * 0.44f, cx - r * 0.43f, shieldCenterY + r * 0.16f)
                lineTo(cx - r * 0.50f, shieldCenterY - r * 0.42f)
                close()
            }
            drawPath(
                path = shieldPath,
                brush = Brush.verticalGradient(
                    colors = listOf(BsiEmeraldDeep, BsiEmeraldBright),
                    startY = shieldCenterY - r * 0.62f,
                    endY = shieldCenterY + r * 0.56f
                )
            )
            drawPath(
                path = shieldPath,
                color = InbiGold,
                style = Stroke(width = r * 0.045f, join = StrokeJoin.Round)
            )

            // 3. Bintang 8 Pengetahuan Islam di bagian atas perisai
            val starSize = r * 0.36f
            val halfStar = starSize / 2f
            val starY = shieldCenterY - r * 0.14f
            drawRect(
                color = InbiGold,
                topLeft = Offset(cx - halfStar, starY - halfStar),
                size = Size(starSize, starSize),
                style = Stroke(width = r * 0.032f, join = StrokeJoin.Round)
            )
            rotate(degrees = 45f, pivot = Offset(cx, starY)) {
                drawRect(
                    color = InbiGold,
                    topLeft = Offset(cx - halfStar, starY - halfStar),
                    size = Size(starSize, starSize),
                    style = Stroke(width = r * 0.032f, join = StrokeJoin.Round)
                )
            }

            // 4. Kubah Bina Madani di tengah bintang
            val domePath = Path().apply {
                moveTo(cx - r * 0.12f, starY + r * 0.08f)
                lineTo(cx - r * 0.12f, starY - r * 0.01f)
                quadraticTo(cx, starY - r * 0.17f, cx + r * 0.12f, starY - r * 0.01f)
                lineTo(cx + r * 0.12f, starY + r * 0.08f)
                close()
            }
            drawPath(path = domePath, color = BsiSurfaceCardLight)

            // 5. Kitab / Buku Terbuka Keilmuan Ekonomi & Perbankan
            val bookY = shieldCenterY + r * 0.20f
            val leftPage = Path().apply {
                moveTo(cx, bookY - r * 0.06f)
                quadraticTo(cx - r * 0.16f, bookY - r * 0.13f, cx - r * 0.27f, bookY - r * 0.05f)
                lineTo(cx - r * 0.27f, bookY + r * 0.10f)
                quadraticTo(cx - r * 0.15f, bookY + r * 0.03f, cx, bookY + r * 0.10f)
                close()
            }
            val rightPage = Path().apply {
                moveTo(cx, bookY - r * 0.06f)
                quadraticTo(cx + r * 0.16f, bookY - r * 0.13f, cx + r * 0.27f, bookY - r * 0.05f)
                lineTo(cx + r * 0.27f, bookY + r * 0.10f)
                quadraticTo(cx + r * 0.15f, bookY + r * 0.03f, cx, bookY + r * 0.10f)
                close()
            }
            drawPath(path = leftPage, color = BsiSurfaceCardLight)
            drawPath(path = rightPage, color = BsiSurfaceLight)
            drawLine(
                color = InbiGold,
                start = Offset(cx, bookY - r * 0.07f),
                end = Offset(cx, bookY + r * 0.12f),
                strokeWidth = r * 0.035f,
                cap = StrokeCap.Round
            )

            // 6. Untaian Daun Kehormatan Kampus kiri & kanan
            for (deg in listOf(140f, 165f, 190f, 215f)) {
                val rad = Math.toRadians(deg.toDouble())
                val lx = cx + (r * 0.70f * cos(rad)).toFloat()
                val ly = cy + (r * 0.70f * sin(rad)).toFloat()
                drawCircle(color = BsiEmeraldBright, radius = r * 0.045f, center = Offset(lx, ly))
            }
            for (deg in listOf(40f, 15f, -10f, -35f)) {
                val rad = Math.toRadians(deg.toDouble())
                val rx = cx + (r * 0.70f * cos(rad)).toFloat()
                val ry = cy + (r * 0.70f * sin(rad)).toFloat()
                drawCircle(color = BsiEmeraldBright, radius = r * 0.045f, center = Offset(rx, ry))
            }

            // 7. Pita Resmi Kampus INBI di bagian bawah
            val pillW = r * 1.08f
            val pillH = r * 0.34f
            drawRoundRect(
                color = InbiGold,
                topLeft = Offset(cx - pillW / 2f, h - pillH * 1.08f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
            )
            drawRoundRect(
                color = BsiSurfaceCardLight,
                topLeft = Offset(cx - pillW / 2f, h - pillH * 1.08f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                style = Stroke(width = r * 0.03f)
            )
        }

        Text(
            text = "INBI",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.145f).sp,
            color = Color(0xFF281900),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = size * 0.025f)
        )
    }
}

/**
 * Header Institusi Resmi Institut Binamadani Indonesia (INBI) dengan nuansa Putih Tulang & Hijau Pudar Segar.
 */
@Composable
fun InbiCampusHeaderBanner(
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, InbiGold.copy(alpha = 0.55f)),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            BsiEmeraldDeep,
                            Color(0xFF497D6A),
                            BsiEmeraldBright
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InbiEmblemLogo(size = 52.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = BsiSurfaceCardLight,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, InbiGold.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "DUAL CORE BANKING LAB • INBI",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BsiEmeraldDarkContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFBEE7D2))
                        )
                        Text(
                            text = "ONLINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = BsiEmeraldLightContainer,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = INBI_HEADER_TEXT,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BsiSurfaceCardLight,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (trailingContent != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    trailingContent()
                }
            }
        }
    }
}
