package com.golda.veniceseedream.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.golda.veniceseedream.ui.theme.OnVeniceGold
import com.golda.veniceseedream.ui.theme.VeniceGold
import com.golda.veniceseedream.ui.theme.VeniceGoldContainer

/**
 * Bottom sheet API key, meniru sheet akun BananaGen:
 * baris akun (avatar + email) menjadi kotak API key beravatar V,
 * tombol "Tambah Akun Google" menjadi Simpan & Hapus Key berjejer.
 * Key hanya disimpan lokal di HP (DataStore, lihat SettingsStore).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeySheet(
    savedApiKey: String,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fieldValue by remember { mutableStateOf(savedApiKey) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(savedApiKey) { fieldValue = savedApiKey }
    val isSaved = savedApiKey.isNotBlank() && fieldValue.trim() == savedApiKey

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "API Key Venice",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (savedApiKey.isNotBlank()) "Tersimpan" else "Belum diisi",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (savedApiKey.isNotBlank()) {
                        VeniceGold
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            // Kotak API key: avatar V + kolom key + mata + centang tersimpan
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isSaved) {
                    VeniceGoldContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                },
                border = if (isSaved) {
                    BorderStroke(1.dp, VeniceGold.copy(alpha = 0.6f))
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    VeniceAvatar()
                    Spacer(Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (fieldValue.isEmpty()) {
                            Text(
                                text = "Paste API key Venice di sini",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = fieldValue,
                            onValueChange = { fieldValue = it },
                            singleLine = true,
                            visualTransformation = if (visible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = MaterialTheme.typography.bodyMedium.fontSize
                            ),
                            cursorBrush = SolidColor(VeniceGold),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (isSaved) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "API key tersimpan",
                            tint = VeniceGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    IconButton(
                        onClick = { visible = !visible },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (visible) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = if (visible) "Sembunyikan" else "Tampilkan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Simpan & Hapus Key berjejer
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        onSave(fieldValue)
                        Toast.makeText(context, "API key disimpan", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    enabled = fieldValue.isNotBlank(),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VeniceGold,
                        contentColor = OnVeniceGold,
                        disabledContainerColor = VeniceGold.copy(alpha = 0.28f),
                        disabledContentColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Simpan", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        onClear()
                        fieldValue = ""
                        Toast.makeText(context, "API key dihapus", Toast.LENGTH_SHORT).show()
                    },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Hapus Key", color = MaterialTheme.colorScheme.error)
                }
            }

            Text(
                text = "Key cuma disimpan di HP ini, nggak dikirim ke mana-mana selain ke Venice pas generate.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = { uriHandler.openUri("https://venice.ai/settings/api") },
                shape = CircleShape
            ) {
                Text("Buka venice.ai/settings/api", color = VeniceGold)
            }
        }
    }
}
