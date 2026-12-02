package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SnippetFolder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FolderEntity
import com.example.data.FolderWithCounts
import com.example.data.PhotoEntity
import com.example.data.TextEntity
import com.example.data.VaultMode
import com.example.ui.theme.Accent
import com.example.ui.theme.AccentSoft
import com.example.ui.theme.AccentStrong
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BgSurface
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.PillOverlayBg
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted
import java.io.File

@Composable
fun VaultContentGrid(
    mode: VaultMode,
    folders: List<FolderWithCounts>,
    photos: List<PhotoEntity>,
    texts: List<TextEntity>,
    searchQuery: String,
    selectionMode: Boolean,
    selectedIds: Set<String>,
    onOpenFolder: (String) -> Unit,
    onOpenFolderOptions: (FolderEntity) -> Unit,
    onPhotoTap: (index: Int, photo: PhotoEntity) -> Unit,
    onTextTap: (index: Int, text: TextEntity) -> Unit,
    onQuickCopyText: (String) -> Unit,
    onLongPressItem: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val gridCols = when {
            maxWidth >= 860.dp -> if (mode == VaultMode.PHOTOS) 5 else 2
            maxWidth >= 600.dp -> if (mode == VaultMode.PHOTOS) 4 else 2
            else -> if (mode == VaultMode.PHOTOS) 3 else 1
        }
        val folderCols = when {
            maxWidth >= 860.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        // Common grid uses LCM or a simple unified grid:
        // For clean alignment across folders & items, use 6 or 12 sub-columns, or use gridCols for items and nested rows for folders!
        // Using a 6-unit or 12-unit span grid or rendering folders inside a full-span Flow/Row grid works smoothly without nested scrollables.
        val totalSpan = if (mode == VaultMode.PHOTOS) gridCols * folderCols else folderCols * gridCols

        LazyVerticalGrid(
            columns = GridCells.Fixed(totalSpan),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 8.dp, bottom = 110.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (folders.isNotEmpty()) {
                item(span = { GridItemSpan(totalSpan) }) {
                    SectionHeaderRow(
                        title = stringResource(R.string.section_folders),
                        count = folders.size,
                    )
                }

                val folderSpan = totalSpan / folderCols
                itemsIndexed(
                    items = folders,
                    key = { _, item -> "folder_${item.folder.id}" },
                    span = { _, _ -> GridItemSpan(folderSpan) },
                ) { _, item ->
                    FolderCard(
                        item = item,
                        mode = mode,
                        onClick = { onOpenFolder(item.folder.id) },
                        onOptionsClick = { onOpenFolderOptions(item.folder) },
                    )
                }

                item(span = { GridItemSpan(totalSpan) }) {
                    Spacer(Modifier.height(6.dp))
                }
            }

            val itemCount = if (mode == VaultMode.PHOTOS) photos.size else texts.size
            item(span = { GridItemSpan(totalSpan) }) {
                SectionHeaderRow(
                    title = stringResource(if (mode == VaultMode.PHOTOS) R.string.tab_photos else R.string.tab_texts),
                    count = itemCount,
                )
            }

            if (itemCount == 0) {
                item(span = { GridItemSpan(totalSpan) }) {
                    EmptyVaultState(
                        mode = mode,
                        isSearching = searchQuery.isNotBlank(),
                    )
                }
            } else if (mode == VaultMode.PHOTOS) {
                val photoSpan = totalSpan / gridCols
                itemsIndexed(
                    items = photos,
                    key = { _, p -> "photo_${p.id}" },
                    span = { _, _ -> GridItemSpan(photoSpan) },
                ) { index, photo ->
                    PhotoCard(
                        photo = photo,
                        displayNumber = index + 1,
                        selectionMode = selectionMode,
                        selected = photo.id in selectedIds,
                        onClick = { onPhotoTap(index, photo) },
                        onLongClick = { onLongPressItem(photo.id) },
                    )
                }
            } else {
                val textSpan = totalSpan / gridCols
                itemsIndexed(
                    items = texts,
                    key = { _, t -> "text_${t.id}" },
                    span = { _, _ -> GridItemSpan(textSpan) },
                ) { index, textItem ->
                    TextCard(
                        item = textItem,
                        displayNumber = index + 1,
                        selectionMode = selectionMode,
                        selected = textItem.id in selectedIds,
                        onClick = { onTextTap(index, textItem) },
                        onLongClick = { onLongPressItem(textItem.id) },
                        onQuickCopy = { onQuickCopyText(textItem.content) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    count: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextDim,
            fontWeight = FontWeight.SemiBold,
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(BgCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(50))
                .padding(horizontal = 9.dp, vertical = 2.dp),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = TextDim,
            )
        }
    }
}

@Composable
private fun FolderCard(
    item: FolderWithCounts,
    mode: VaultMode,
    onClick: () -> Unit,
    onOptionsClick: () -> Unit,
) {
    val folder = item.folder
    val metaParts = buildList {
        add(if (mode == VaultMode.PHOTOS) "${item.itemCount} صورة" else "${item.itemCount} نص")
        if (item.subFolderCount > 0) add("${item.subFolderCount} قسم")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BgCard)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(start = 13.dp, end = 6.dp, top = 8.dp, bottom = 12.dp)
            .testTag("folder_card_${folder.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(AccentSoft)
                    .border(1.dp, Accent.copy(alpha = 0.18f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (mode == VaultMode.PHOTOS) Icons.Rounded.Folder else Icons.Rounded.SnippetFolder,
                    contentDescription = null,
                    tint = AccentStrong,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onOptionsClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("folder_options_${folder.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = folder.name,
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = folder.name,
            style = MaterialTheme.typography.titleSmall,
            color = TextMain,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 6.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = metaParts.joinToString(" • "),
            style = MaterialTheme.typography.bodySmall,
            color = TextDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 6.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoCard(
    photo: PhotoEntity,
    displayNumber: Int,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val thumbFile = File(photo.thumbPath).takeIf { it.exists() } ?: File(photo.imagePath)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(BgCard)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Accent else BorderSubtle,
                shape = RoundedCornerShape(10.dp),
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .testTag("photo_card_${photo.id}"),
    ) {
        AsyncImage(
            model = thumbFile,
            contentDescription = photo.note.ifBlank { photo.fileName.ifBlank { "صورة $displayNumber" } },
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Number pill (top-start in RTL = top-right visually)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(5.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(PillOverlayBg)
                .padding(horizontal = 5.dp, vertical = 2.dp),
        ) {
            Text(
                text = displayNumber.toString(),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMain.copy(alpha = 0.92f),
            )
        }

        // Selection circle (top-end in RTL = top-left visually)
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) Accent else PillOverlayBg)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) Accent else Color.White.copy(alpha = 0.65f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = BgDeep,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        // Optional note pill at bottom
        if (photo.note.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(PillOverlayBg)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(
                    text = photo.note.trim(),
                    fontSize = 9.5.sp,
                    color = TextMain.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TextCard(
    item: TextEntity,
    displayNumber: Int,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onQuickCopy: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val title = item.title.trim().ifEmpty { "نص بدون عنوان" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BgCard)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Accent else BorderSubtle,
                shape = RoundedCornerShape(14.dp),
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(horizontal = 13.dp, vertical = 11.dp)
            .testTag("text_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(AccentSoft)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = displayNumber.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentStrong,
                    )
                }
                Spacer(Modifier.width(7.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))

            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (selected) Accent else PillOverlayBg)
                        .border(
                            width = 1.5.dp,
                            color = if (selected) Accent else Color.White.copy(alpha = 0.55f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = BgDeep,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(BgSurface)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(7.dp))
                        .clickable(onClick = onQuickCopy)
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                        .testTag("quick_copy_${item.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.copy_action),
                        tint = TextDim,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.copy_action),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextDim,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        if (item.content.isNotBlank()) {
            Spacer(Modifier.height(7.dp))
            Text(
                text = item.content,
                style = MaterialTheme.typography.bodyMedium,
                color = TextDim,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyVaultState(
    mode: VaultMode,
    isSearching: Boolean,
) {
    val dashColor = BorderSoft
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                    ),
                )
            }
            .padding(horizontal = 24.dp, vertical = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = if (mode == VaultMode.PHOTOS) Icons.Rounded.PhotoLibrary else Icons.Rounded.Description,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(34.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = when {
                isSearching -> stringResource(R.string.empty_search)
                mode == VaultMode.PHOTOS -> stringResource(R.string.empty_photos)
                else -> stringResource(R.string.empty_texts)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextDim,
            textAlign = TextAlign.Center,
        )
    }
}
