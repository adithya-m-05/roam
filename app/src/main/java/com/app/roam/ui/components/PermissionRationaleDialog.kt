package com.app.roam.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.app.roam.ui.theme.AccentTeal
import com.app.roam.ui.theme.TextSecondary

@Composable
fun GlassPermissionDialog(
    icon: ImageVector,
    title: String,
    message: String,
    confirmLabel: String = "Allow",
    dismissLabel: String = "Not now",
    accentColor: Color = AccentTeal,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth(0.88f),
            shape = RoundedCornerShape(28.dp),
            fillColor = Color(0xE60E1219),
            tint = accentColor,
            borderTopAlpha = 0.34f,
            borderBottomAlpha = 0.08f,
            elevation = 24.dp,
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .glassSurface(
                            shape = CircleShape,
                            fillColor = accentColor.copy(alpha = 0.16f),
                            tint = accentColor,
                            borderTopAlpha = 0.45f,
                            borderBottomAlpha = 0.10f
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassActionButton(
                        label = dismissLabel,
                        isPrimary = false,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        height = 46.dp
                    )
                    GlassActionButton(
                        label = confirmLabel,
                        accentColor = accentColor,
                        isPrimary = true,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        height = 46.dp
                    )
                }
            }
        }
    }
}

@Composable
fun GlassConfirmDialog(
    icon: ImageVector,
    title: String,
    message: String,
    confirmLabel: String,
    accentColor: Color,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel"
) {
    GlassPermissionDialog(
        icon = icon,
        title = title,
        message = message,
        confirmLabel = confirmLabel,
        dismissLabel = dismissLabel,
        accentColor = accentColor,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
