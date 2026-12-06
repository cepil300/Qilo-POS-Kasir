package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed

@Composable
fun NetworkStatusBadge(
    isOnline: Boolean,
    isSyncingCloud: Boolean = false,
    isCloudAccountLinked: Boolean = true,
    isOnDarkHero: Boolean = false,
    showDetailedLabel: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val labelText = when {
        !isOnline -> if (showDetailedLabel) "Offline • Data Lokal" else "Offline"
        isSyncingCloud -> if (showDetailedLabel) "Online • Menyinkronkan..." else "Sinkron..."
        !isCloudAccountLinked -> if (showDetailedLabel) "Online • Mode Lokal" else "Online"
        else -> if (showDetailedLabel) "Online • Cloud Siap" else "Online"
    }

    val toastDetailText = when {
        !isOnline -> "Offline • Tidak ada koneksi internet. Transaksi disimpan lokal & akan disinkronkan saat online."
        isSyncingCloud -> "Online • Sedang menyinkronkan data dengan database cloud..."
        !isCloudAccountLinked -> "Online • Akun cloud belum terhubung. Masuk akun di Pengaturan untuk sinkronisasi."
        else -> "Online • Terhubung ke database cloud untuk sinkronisasi."
    }

    val accessibilityLabel = if (isOnline) {
        "Status koneksi: Online"
    } else {
        "Status koneksi: Offline"
    }

    val containerColor: Color
    val borderColor: Color
    val contentColor: Color
    val dotColor: Color

    if (isOnDarkHero) {
        when {
            !isOnline -> {
                containerColor = Color(0xFF991B1B).copy(alpha = 0.90f)
                borderColor = Color.White.copy(alpha = 0.35f)
                contentColor = Color.White
                dotColor = Color(0xFFFCA5A5)
            }
            !isCloudAccountLinked -> {
                containerColor = Color.White.copy(alpha = 0.18f)
                borderColor = Color.White.copy(alpha = 0.35f)
                contentColor = Color.White
                dotColor = Color(0xFFFCD34D)
            }
            else -> {
                containerColor = Color.White.copy(alpha = 0.18f)
                borderColor = Color.White.copy(alpha = 0.35f)
                contentColor = Color.White
                dotColor = Color(0xFF4ADE80)
            }
        }
    } else {
        when {
            !isOnline -> {
                containerColor = TerracottaContainer
                borderColor = TerracottaRed.copy(alpha = 0.40f)
                contentColor = TerracottaRed
                dotColor = TerracottaRed
            }
            !isCloudAccountLinked -> {
                containerColor = AmberWarningContainer
                borderColor = AmberWarning.copy(alpha = 0.45f)
                contentColor = AmberWarning
                dotColor = AmberWarning
            }
            else -> {
                containerColor = MintContainer
                borderColor = EmeraldPrimary.copy(alpha = 0.35f)
                contentColor = EmeraldDeep
                dotColor = EmeraldPrimary
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable {
                Toast.makeText(context, toastDetailText, Toast.LENGTH_SHORT).show()
            }
            .semantics { contentDescription = accessibilityLabel }
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (showDetailedLabel) 10.dp else 8.dp,
                vertical = if (showDetailedLabel) 5.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isOnline && isSyncingCloud) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.8.dp,
                    color = contentColor
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Icon(
                    imageVector = if (isOnline) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }

            Text(
                text = labelText,
                color = contentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NetworkCloudSyncButton(
    isOnline: Boolean,
    isSyncingCloud: Boolean = false,
    isCloudAccountLinked: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
    buttonSize: androidx.compose.ui.unit.Dp = 40.dp,
    cornerRadius: androidx.compose.ui.unit.Dp = 12.dp,
    iconSize: androidx.compose.ui.unit.Dp = 19.dp,
    modifier: Modifier = Modifier
) {
    val containerColor: Color
    val borderColor: Color
    val contentColor: Color

    when {
        isSyncingCloud -> {
            containerColor = MintContainer
            borderColor = EmeraldPrimary.copy(alpha = 0.45f)
            contentColor = EmeraldDeep
        }
        !isOnline -> {
            containerColor = TerracottaContainer
            borderColor = TerracottaRed.copy(alpha = 0.40f)
            contentColor = TerracottaRed
        }
        !isCloudAccountLinked -> {
            containerColor = AmberWarningContainer
            borderColor = AmberWarning.copy(alpha = 0.45f)
            contentColor = AmberWarning
        }
        else -> {
            containerColor = MintContainer
            borderColor = EmeraldPrimary.copy(alpha = 0.35f)
            contentColor = EmeraldDeep
        }
    }

    val accessibilityLabel = when {
        isSyncingCloud -> "Menyinkronkan data cloud"
        !isOnline -> "Status koneksi: Offline, ketuk untuk sinkronisasi manual"
        !isCloudAccountLinked -> "Akun cloud belum terhubung, ketuk untuk sinkronisasi"
        else -> "Status koneksi: Online, ketuk untuk sinkronisasi manual"
    }

    Surface(
        onClick = onClick,
        enabled = enabled && !isSyncingCloud,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(buttonSize)
            .semantics { contentDescription = accessibilityLabel }
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isSyncingCloud) {
                CircularProgressIndicator(
                    modifier = Modifier.size((iconSize - 1.dp).coerceAtLeast(14.dp)),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
            } else {
                Icon(
                    imageVector = if (isOnline) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

