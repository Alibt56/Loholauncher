package com.bato.loho.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LohoFolderMiniPreview(
    folderApps: List<String>,
    iconLookup: (String) -> ImageBitmap?,
    sizeDp: Dp,
    cornerRadius: Dp
) {
    val previewApps = folderApps.take(4)
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White.copy(0.20f))
            .border(0.8.dp, Color.White.copy(0.32f), RoundedCornerShape(cornerRadius))
            .padding(6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                MiniIconCell(previewApps.getOrNull(0)?.let(iconLookup), Modifier.weight(1f))
                MiniIconCell(previewApps.getOrNull(1)?.let(iconLookup), Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                MiniIconCell(previewApps.getOrNull(2)?.let(iconLookup), Modifier.weight(1f))
                MiniIconCell(previewApps.getOrNull(3)?.let(iconLookup), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniIconCell(bitmap: ImageBitmap?, modifier: Modifier) {
    Box(modifier = modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(5.dp))
            )
        }
    }
}

@Composable
fun LohoFolderDialog(
    folderTitle: String,
    folderApps: List<String>,
    labelLookup: (String) -> String,
    iconLookup: (String) -> ImageBitmap?,
    cornerRadius: Dp,
    onRename: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onAppClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var editingName by remember { mutableStateOf(false) }
    var tempName by remember(folderTitle) { mutableStateOf(folderTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1C1C1E),
        title = {
            if (editingName) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        if (tempName.isNotBlank()) onRename(tempName.trim())
                        editingName = false
                    }) { Text("Kaydet") }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(folderTitle, color = Color.White)
                    IconButton(onClick = { editingName = true }) {
                        Icon(Icons.Rounded.Edit, null, tint = Color(0xFF0A84FF), modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(folderApps) { pkg ->
                    val bmp = iconLookup(pkg)
                    if (bmp != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onAppClick(pkg) }
                        ) {
                            Box {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(cornerRadius))
                                )
                                Icon(
                                    Icons.Rounded.RemoveCircleOutline,
                                    contentDescription = "Çıkar",
                                    tint = Color(0xFFFF453A),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                        .clickable { onRemoveApp(pkg) }
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                labelLookup(pkg),
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}
