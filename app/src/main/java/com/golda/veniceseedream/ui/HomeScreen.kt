package com.golda.veniceseedream.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.golda.veniceseedream.ui.theme.OnVeniceGold
import com.golda.veniceseedream.ui.theme.VeniceGold
import com.golda.veniceseedream.ui.theme.VeniceGoldContainer

private val HOME_ASPECTS = listOf("1:1", "9:16", "16:9", Options.AUTO)

/**
 * Beranda gaya BananaGen: satu kotak prompt terpadu (referensi maks 2
 * di dalamnya), chip aspek rasio, pilihan model, tombol Generate
 * menempel di bawah. Tidak ada tab Text2Image/Img2Img dan tidak ada
 * pilihan resolusi (dikunci 1K) — ada referensi berarti edit gambar.
 */
@Composable
fun HomeScreen(
    vm: MainViewModel,
    onOpenApiKeySheet: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) vm.addReferencesFromUris(uris)
    }
    var showAspectInfo by remember { mutableStateOf(false) }
    var showAspectSheet by remember { mutableStateOf(false) }
    val aspects = Options.aspectsFor(vm.textModel, vm.isEditing)

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Kotak prompt terpadu
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Thumbnail referensi bernomor 1-2
                    if (vm.references.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, top = 14.dp)
                        ) {
                            vm.references.forEachIndexed { index, reference ->
                                val bitmap = remember(reference) {
                                    BitmapFactory.decodeByteArray(
                                        reference.jpegBytes, 0, reference.jpegBytes.size
                                    )
                                }
                                Box(modifier = Modifier.size(60.dp)) {
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Gambar referensi ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(3.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(VeniceGold)
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnVeniceGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .clickable { vm.removeReference(index) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Hapus gambar referensi ${index + 1}",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    TextField(
                        value = vm.prompt,
                        onValueChange = { vm.prompt = it },
                        placeholder = {
                            Text(
                                text = if (vm.isEditing) {
                                    "Tulis instruksi edit gambar…"
                                } else {
                                    "kucing oren makan ikan di meja kayu, claymation, cahaya hangat…"
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        minLines = 5,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Toolbar: + gambar (kiri bawah) & jumlah karakter (kanan bawah)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 14.dp, bottom = 10.dp)
                    ) {
                        Surface(
                            onClick = { picker.launch("image/*") },
                            enabled = !vm.isCompressing &&
                                vm.references.size < MainViewModel.MAX_REFERENCES,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (vm.isEditing) {
                                    VeniceGold.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (vm.isCompressing) {
                                    CircularProgressIndicator(
                                        color = VeniceGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = "Tambah gambar referensi",
                                        tint = VeniceGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "(${vm.references.size}/${MainViewModel.MAX_REFERENCES})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = "${vm.prompt.length} Karakter",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            vm.referenceMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Aspek rasio: chip ringkas + Lainnya (bottom sheet grid)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Aspek Rasio",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(
                        onClick = { showAspectInfo = !showAspectInfo },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Info aspek rasio",
                            tint = if (showAspectInfo) {
                                VeniceGold
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = showAspectInfo) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (vm.aspectLabel == Options.AUTO && vm.isEditing) {
                                "Auto: hasil edit mengikuti aspek rasio gambar referensi pertama. " +
                                    "Resolusi dikunci 1K biar irit credits."
                            } else {
                                "Rasio dikirim ke Venice sebagai aspect_ratio. " +
                                    "Resolusi dikunci 1K biar irit credits."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HOME_ASPECTS.forEach { option ->
                        AspectChip(
                            option = option,
                            selected = vm.aspectLabel == option,
                            onClick = { vm.aspectLabel = option }
                        )
                    }
                    val otherSelected = vm.aspectLabel !in HOME_ASPECTS
                    FilterChip(
                        selected = otherSelected,
                        onClick = { showAspectSheet = true },
                        label = {
                            Text(
                                text = if (otherSelected) vm.aspectLabel else "Lainnya",
                                fontWeight = if (otherSelected) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                }
                            )
                        },
                        leadingIcon = {
                            if (otherSelected) {
                                AspectRatioIcon(ratio = vm.aspectLabel, selected = true)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = chipColors(),
                        border = chipBorder(otherSelected)
                    )
                }
            }

            // Model: dua pilihan untuk teks; terkunci ke model edit
            // begitu ada gambar referensi.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Model",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (vm.isEditing) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VeniceGoldContainer,
                        border = BorderStroke(1.dp, VeniceGold.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = VeniceGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = Options.MODEL_EDIT,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = VeniceGold
                            )
                        }
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Options.TEXT_MODELS.forEach { model ->
                            val selected = vm.textModel == model
                            Surface(
                                onClick = { vm.selectTextModel(model) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    VeniceGoldContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) {
                                        VeniceGold.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = model,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    color = if (selected) {
                                        VeniceGold
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showAspectSheet) {
            AspectSheet(
                aspects = aspects,
                selected = vm.aspectLabel,
                onSelect = { option ->
                    vm.aspectLabel = option
                    showAspectSheet = false
                },
                onDismiss = { showAspectSheet = false }
            )
        }

        // Tombol Generate menempel di bawah, gaya BananaGen
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = {
                        if (!vm.hasApiKey) onOpenApiKeySheet() else vm.generate()
                    },
                    enabled = if (vm.hasApiKey) vm.prompt.isNotBlank() else true,
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VeniceGold,
                        contentColor = OnVeniceGold,
                        disabledContainerColor = VeniceGold.copy(alpha = 0.28f),
                        disabledContentColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            !vm.hasApiKey -> "Isi API Key dulu untuk Generate"
                            vm.isEditing -> "Edit Gambar"
                            else -> "Generate"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = VeniceGoldContainer,
    selectedLabelColor = VeniceGold,
    selectedLeadingIconColor = VeniceGold
)

@Composable
private fun chipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = MaterialTheme.colorScheme.outline,
    selectedBorderColor = VeniceGold.copy(alpha = 0.8f)
)

@Composable
private fun AspectChip(option: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = option,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        leadingIcon = { AspectRatioIcon(ratio = option, selected = selected) },
        shape = RoundedCornerShape(12.dp),
        colors = chipColors(),
        border = chipBorder(selected)
    )
}

/** Bottom sheet berisi semua aspek rasio yang didukung model aktif. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AspectSheet(
    aspects: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Aspek Rasio",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            aspects.chunked(4).forEach { rowOptions ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowOptions.forEach { option ->
                        val isSelected = option == selected
                        Surface(
                            onClick = { onSelect(option) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                VeniceGoldContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    VeniceGold.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.height(22.dp)
                                ) {
                                    AspectRatioIcon(ratio = option, selected = isSelected)
                                }
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    color = if (isSelected) {
                                        VeniceGold
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                    repeat(4 - rowOptions.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AspectRatioIcon(ratio: String, selected: Boolean) {
    val tint = if (selected) VeniceGold else MaterialTheme.colorScheme.onSurfaceVariant
    if (ratio == Options.AUTO) {
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        return
    }
    val parts = ratio.split(":").mapNotNull { it.toFloatOrNull() }
    val (w, h) = if (parts.size == 2 && parts[0] > 0f && parts[1] > 0f) {
        val maxSide = 16f
        if (parts[0] >= parts[1]) {
            maxSide.dp to (maxSide * parts[1] / parts[0]).dp
        } else {
            (maxSide * parts[0] / parts[1]).dp to maxSide.dp
        }
    } else {
        13.dp to 13.dp
    }
    Box(
        modifier = Modifier
            .size(width = w, height = h)
            .border(1.5.dp, tint, RoundedCornerShape(3.dp))
    )
}
