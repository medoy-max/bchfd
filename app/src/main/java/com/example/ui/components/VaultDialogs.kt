package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.FolderEntity
import com.example.ui.ConfirmDialogState
import com.example.ui.FolderDialogState
import com.example.ui.ImportProgressState
import com.example.ui.MoveDialogState
import com.example.ui.PhotoNoteDialogState
import com.example.ui.TextEditorState
import com.example.ui.theme.Accent
import com.example.ui.theme.AccentDeep
import com.example.ui.theme.AccentSoft
import com.example.ui.theme.AccentStrong
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BorderFocus
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.Danger
import com.example.ui.theme.DangerSoft
import com.example.ui.theme.DangerText
import com.example.ui.theme.ModalBackdrop
import com.example.ui.theme.Success
import com.example.ui.theme.SuccessSoft
import com.example.ui.theme.SuccessText
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@Composable
private fun vaultFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextMain,
    unfocusedTextColor = TextMain,
    focusedContainerColor = BgDeep,
    unfocusedContainerColor = BgDeep,
    focusedBorderColor = BorderFocus,
    unfocusedBorderColor = BorderSubtle,
    cursorColor = Accent,
)

@Composable
private fun VaultDialogContainer(
    onDismiss: () -> Unit,
    maxWidthDp: Int = 460,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = maxWidthDp.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BgElevated)
                .border(1.dp, BorderSoft, RoundedCornerShape(16.dp))
                .padding(18.dp),
        ) {
            content()
        }
    }
}

@Composable
fun VaultButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    isDanger: Boolean = false,
    isCopy: Boolean = false,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val bgBrush = if (isPrimary) {
        Brush.verticalGradient(listOf(AccentStrong, AccentDeep))
    } else null
    val bgColor = when {
        isDanger -> DangerSoft
        isCopy -> SuccessSoft
        else -> BgCard
    }
    val borderColor = when {
        isPrimary -> Color.Transparent
        isDanger -> Danger.copy(alpha = 0.34f)
        isCopy -> Success.copy(alpha = 0.32f)
        else -> BorderSubtle
    }
    val textColor = when {
        isPrimary -> BgDeep
        isDanger -> DangerText
        isCopy -> SuccessText
        else -> TextMain
    }

    val shape = RoundedCornerShape(9.dp)
    val baseModifier = modifier
        .clip(shape)
        .then(
            if (bgBrush != null) Modifier.background(bgBrush)
            else Modifier.background(bgColor),
        )
        .border(1.dp, borderColor, shape)
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp)

    Row(
        modifier = baseModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
fun FolderEditDialog(
    state: FolderDialogState,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember(state) { mutableStateOf(state.initialName) }

    VaultDialogContainer(onDismiss = onDismiss) {
        Column {
            Text(
                text = if (state.editingFolderId != null) "إعادة تسمية القسم" else "إنشاء قسم / جزء جديد",
                style = MaterialTheme.typography.titleMedium,
                color = TextMain,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "اسم القسم أو الجزء",
                style = MaterialTheme.typography.labelMedium,
                color = TextDim,
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("مثلاً: محاضرات، مفضلة، الجزء الأول…", color = TextMuted) },
                colors = vaultFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("folder_name_input"),
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                VaultButton(
                    label = stringResource(R.string.cancel_action),
                    onClick = onDismiss,
                )
                Spacer(Modifier.width(8.dp))
                VaultButton(
                    label = stringResource(R.string.save_action),
                    onClick = { onSave(name) },
                    isPrimary = true,
                    modifier = Modifier.testTag("save_folder_button"),
                )
            }
        }
    }
}

@Composable
fun FolderOptionsDialog(
    folder: FolderEntity,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDeleteMoveToRoot: () -> Unit,
    onDeleteEverything: () -> Unit,
) {
    VaultDialogContainer(onDismiss = onDismiss) {
        Column {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleMedium,
                color = TextMain,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "يمكنك إعادة تسمية القسم أو حذفه بأمان دون فقدان ملفاتك.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextDim,
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VaultButton(
                    label = "إعادة تسمية القسم",
                    onClick = onRename,
                    modifier = Modifier.fillMaxWidth(),
                )
                VaultButton(
                    label = "حذف القسم ونقل محتوياته إلى العامة",
                    onClick = onDeleteMoveToRoot,
                    isCopy = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                VaultButton(
                    label = "حذف القسم بكل ما بداخله نهائياً",
                    onClick = onDeleteEverything,
                    isDanger = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                VaultButton(
                    label = stringResource(R.string.close_action),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun MoveDestinationDialog(
    state: MoveDialogState,
    currentFolderId: String,
    quickCreateOpen: Boolean,
    onOpenQuickCreate: () -> Unit,
    onDismissQuickCreate: () -> Unit,
    onConfirmQuickCreate: (String) -> Unit,
    onPickDestination: (String) -> Unit,
    onConfirmMove: () -> Unit,
    onDismiss: () -> Unit,
) {
    VaultDialogContainer(onDismiss = onDismiss) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "اختر القسم للنقل إليه",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BgCard)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenQuickCreate)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("quick_new_folder_in_move"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = AccentStrong,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "جديد",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMain,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "سيتم نقل العناصر المحددة وإزالتها من مكانها الحالي تماماً.",
                style = MaterialTheme.typography.bodySmall,
                color = TextDim,
            )
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                items(state.treeNodes, key = { it.id }) { node ->
                    val isCurrent = node.id == currentFolderId
                    val isPicked = node.id == state.pickedFolderId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isPicked) AccentSoft else BgCard)
                            .border(
                                1.dp,
                                if (isPicked) BorderFocus else BorderSubtle,
                                RoundedCornerShape(9.dp),
                            )
                            .clickable(enabled = !isCurrent) { onPickDestination(node.id) }
                            .padding(
                                start = (12 + node.depth * 16).dp,
                                end = 12.dp,
                                top = 10.dp,
                                bottom = 10.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = node.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isCurrent) TextMuted else TextMain,
                            fontWeight = FontWeight.Medium,
                        )
                        if (isCurrent) {
                            Text(
                                text = "مكانك الحالي",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        } else if (isPicked) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = AccentStrong,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                VaultButton(
                    label = stringResource(R.string.cancel_action),
                    onClick = onDismiss,
                )
                Spacer(Modifier.width(8.dp))
                VaultButton(
                    label = "نقل هنا",
                    onClick = onConfirmMove,
                    isPrimary = true,
                    modifier = Modifier.testTag("confirm_move_button"),
                )
            }
        }
    }

    if (quickCreateOpen) {
        var newName by remember { mutableStateOf("") }
        VaultDialogContainer(onDismiss = onDismissQuickCreate, maxWidthDp = 380) {
            Column {
                Text(
                    text = "اسم القسم الجديد",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text("أدخل الاسم…", color = TextMuted) },
                    colors = vaultFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    VaultButton(label = stringResource(R.string.cancel_action), onClick = onDismissQuickCreate)
                    Spacer(Modifier.width(8.dp))
                    VaultButton(
                        label = stringResource(R.string.save_action),
                        onClick = { onConfirmQuickCreate(newName) },
                        isPrimary = true,
                    )
                }
            }
        }
    }
}

@Composable
fun TextEditorDialog(
    state: TextEditorState,
    onDismiss: () -> Unit,
    onCopy: (String) -> Unit,
    onMove: (title: String, content: String) -> Unit,
    onDelete: () -> Unit,
    onSave: (title: String, content: String) -> Unit,
) {
    var title by remember(state) { mutableStateOf(state.title) }
    var content by remember(state) { mutableStateOf(state.content) }
    val isEditing = state.editingId != null

    VaultDialogContainer(onDismiss = onDismiss) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isEditing) "عرض وتعديل النص" else "نص جديد",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain,
                )
                if (state.displayNumber != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentSoft)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "#${state.displayNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentStrong,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(text = "العنوان (اختياري)", style = MaterialTheme.typography.labelMedium, color = TextDim)
            Spacer(Modifier.height(5.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                placeholder = { Text("عنوان قصير للنص…", color = TextMuted) },
                colors = vaultFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("text_title_input"),
            )

            Spacer(Modifier.height(10.dp))
            Text(text = "محتوى النص", style = MaterialTheme.typography.labelMedium, color = TextDim)
            Spacer(Modifier.height(5.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("اكتب النص أو الصقه هنا…", color = TextMuted) },
                colors = vaultFieldColors(),
                shape = RoundedCornerShape(10.dp),
                minLines = 6,
                maxLines = 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("text_body_input"),
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VaultButton(
                        label = stringResource(R.string.copy_action),
                        onClick = { onCopy(content) },
                        isCopy = true,
                        leadingIcon = Icons.Rounded.ContentCopy,
                    )
                    if (isEditing) {
                        VaultButton(
                            label = stringResource(R.string.move_action),
                            onClick = { onMove(title, content) },
                        )
                        VaultButton(
                            label = stringResource(R.string.delete_action),
                            onClick = onDelete,
                            isDanger = true,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                VaultButton(
                    label = stringResource(R.string.close_action),
                    onClick = onDismiss,
                )
                Spacer(Modifier.width(8.dp))
                VaultButton(
                    label = stringResource(R.string.save_action),
                    onClick = { onSave(title, content) },
                    isPrimary = true,
                    modifier = Modifier.testTag("save_text_button"),
                )
            }
        }
    }
}

@Composable
fun PhotoNoteDialog(
    state: PhotoNoteDialogState,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var note by remember(state) { mutableStateOf(state.initialNote) }

    VaultDialogContainer(onDismiss = onDismiss) {
        Column {
            Text(
                text = "نص / ملاحظة الصورة",
                style = MaterialTheme.typography.titleMedium,
                color = TextMain,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("اكتب النص الخاص بهذه الصورة هنا…", color = TextMuted) },
                colors = vaultFieldColors(),
                shape = RoundedCornerShape(10.dp),
                minLines = 5,
                maxLines = 9,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("photo_note_input"),
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                VaultButton(
                    label = stringResource(R.string.cancel_action),
                    onClick = onDismiss,
                )
                Spacer(Modifier.width(8.dp))
                VaultButton(
                    label = "حفظ النص",
                    onClick = { onSave(note) },
                    isPrimary = true,
                    modifier = Modifier.testTag("save_photo_note_button"),
                )
            }
        }
    }
}

@Composable
fun VaultConfirmDialog(
    state: ConfirmDialogState,
    onDismiss: () -> Unit,
) {
    VaultDialogContainer(onDismiss = onDismiss, maxWidthDp = 380) {
        Column {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextMain,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextDim,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                VaultButton(
                    label = stringResource(R.string.cancel_action),
                    onClick = onDismiss,
                )
                Spacer(Modifier.width(8.dp))
                VaultButton(
                    label = state.confirmLabel,
                    onClick = {
                        onDismiss()
                        state.onConfirm()
                    },
                    isDanger = state.isDestructive,
                    isPrimary = !state.isDestructive,
                    modifier = Modifier.testTag("confirm_dialog_action"),
                )
            }
        }
    }
}

@Composable
fun ImportProgressOverlay(progress: ImportProgressState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ModalBackdrop),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(BgElevated)
                .border(1.dp, BorderSoft, RoundedCornerShape(14.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.importing_photos),
                style = MaterialTheme.typography.titleSmall,
                color = TextMain,
            )
            Spacer(Modifier.height(14.dp))
            val fraction = if (progress.total > 0) {
                progress.current.toFloat() / progress.total.toFloat()
            } else 0f
            LinearProgressIndicator(
                progress = { fraction },
                color = AccentStrong,
                trackColor = Color.White.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "${progress.current} / ${progress.total}",
                style = MaterialTheme.typography.bodySmall,
                color = TextDim,
            )
        }
    }
}

@Composable
fun VaultToastBanner(
    message: String?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 18.dp),
    ) {
        Box(
            modifier = Modifier
                .shadow(16.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(BgElevated)
                .border(1.dp, BorderSoft, RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 9.dp),
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                color = TextMain,
            )
        }
    }
}
