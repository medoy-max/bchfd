package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.VaultMode
import com.example.ui.components.FloatingVaultFabBar
import com.example.ui.components.FolderEditDialog
import com.example.ui.components.FolderOptionsDialog
import com.example.ui.components.ImportProgressOverlay
import com.example.ui.components.MoveDestinationDialog
import com.example.ui.components.PhotoNoteDialog
import com.example.ui.components.PhotoViewerOverlay
import com.example.ui.components.SelectionBottomBar
import com.example.ui.components.TextEditorDialog
import com.example.ui.components.VaultConfirmDialog
import com.example.ui.components.VaultContentGrid
import com.example.ui.components.VaultToastBanner
import com.example.ui.components.VaultTopBar
import com.example.ui.theme.Accent
import com.example.ui.theme.BgDeep
import com.example.ui.theme.Success

@Composable
fun VaultScreen(
    viewModel: VaultViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                viewModel.importPhotos(uris)
            }
        },
    )

    fun copyToClipboard(text: String) {
        if (text.isBlank()) {
            viewModel.showToast("لا يوجد نص لنسخه")
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("معرضي", text))
        viewModel.showToast("تم نسخ النص")
    }

    // Back handling for selection mode and nested folder navigation
    BackHandler(
        enabled = state.selectionMode || state.currentFolderId != state.mode.rootFolderId,
    ) {
        when {
            state.selectionMode -> viewModel.toggleSelectionMode(false)
            else -> viewModel.navigateUpOneFolder()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Accent.copy(alpha = 0.06f), Color.Transparent),
                        center = Offset(size.width * 0.2f, 0f),
                        radius = size.maxDimension * 0.55f,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Success.copy(alpha = 0.04f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height),
                        radius = size.maxDimension * 0.5f,
                    ),
                )
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            VaultTopBar(
                mode = state.mode,
                storageBadge = state.storageBadge,
                selectionMode = state.selectionMode,
                searchQuery = state.searchQuery,
                breadcrumbs = state.breadcrumbs,
                onToggleSelectionMode = { viewModel.toggleSelectionMode() },
                onSwitchMode = { viewModel.switchMode(it) },
                onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                onBreadcrumbClick = { viewModel.openFolder(it) },
            )

            AnimatedContent(
                targetState = state.mode to state.currentFolderId,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "vaultStageTransition",
                modifier = Modifier.weight(1f),
            ) { _ ->
                VaultContentGrid(
                    mode = state.mode,
                    folders = state.folders,
                    photos = state.photos,
                    texts = state.texts,
                    searchQuery = state.searchQuery,
                    selectionMode = state.selectionMode,
                    selectedIds = state.selectedIds,
                    onOpenFolder = { viewModel.openFolder(it) },
                    onOpenFolderOptions = { viewModel.openFolderOptions(it) },
                    onPhotoTap = { index, photo ->
                        if (state.selectionMode) {
                            viewModel.toggleItemSelection(photo.id)
                        } else {
                            viewModel.openPhotoViewer(index)
                        }
                    },
                    onTextTap = { index, textItem ->
                        if (state.selectionMode) {
                            viewModel.toggleItemSelection(textItem.id)
                        } else {
                            viewModel.openTextEditor(textItem, index + 1)
                        }
                    },
                    onQuickCopyText = { copyToClipboard(it) },
                    onLongPressItem = { id ->
                        if (!state.selectionMode) {
                            viewModel.toggleSelectionMode(true)
                        }
                        if (id !in state.selectedIds) {
                            viewModel.toggleItemSelection(id)
                        }
                    },
                )
            }
        }

        // Bottom floating action bar
        FloatingVaultFabBar(
            visible = !state.selectionMode && state.viewerState == null,
            mode = state.mode,
            onCreateFolder = { viewModel.openCreateFolderDialog() },
            onMainAdd = {
                if (state.mode == VaultMode.PHOTOS) {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                } else {
                    viewModel.openNewTextDialog()
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // Multi-select bar
        SelectionBottomBar(
            visible = state.selectionMode && state.viewerState == null,
            selectedCount = state.selectedIds.size,
            onSelectAll = { viewModel.selectAllVisible() },
            onMoveSelected = { viewModel.openMoveDialog() },
            onDeleteSelected = { viewModel.requestDeleteSelected() },
            onCancelSelection = { viewModel.toggleSelectionMode(false) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // Fullscreen Photo Viewer + Pen Annotation
        val viewerState = state.viewerState
        if (viewerState != null && state.photos.isNotEmpty()) {
            PhotoViewerOverlay(
                viewerState = viewerState,
                photos = state.photos,
                onClose = { viewModel.closePhotoViewer() },
                onStepPhoto = { delta -> viewModel.stepViewerPhoto(delta) },
                onTogglePenMode = { enabled -> viewModel.setPenMode(enabled) },
                onSelectPenColor = { color -> viewModel.setPenColor(color) },
                onChangePenSize = { size -> viewModel.setPenSize(size) },
                onSaveDrawing = { photo, strokes, fitWidthPx, onDone ->
                    viewModel.saveDrawingOnCurrentPhoto(photo, strokes, fitWidthPx, onDone)
                },
                onCopyNote = { note -> copyToClipboard(note) },
                onEditNote = { photo -> viewModel.openPhotoNoteEditor(photo) },
                onMovePhoto = { photo -> viewModel.moveCurrentViewedPhoto(photo) },
                onDeletePhoto = { photo -> viewModel.requestDeleteViewedPhoto(photo) },
                onRequestConfirm = { title, message, confirmLabel, onConfirm ->
                    viewModel.showConfirmDialog(
                        title = title,
                        message = message,
                        confirmLabel = confirmLabel,
                        isDestructive = true,
                        onConfirm = onConfirm,
                    )
                },
                onShowToast = { msg -> viewModel.showToast(msg) },
            )
        }

        // Dialogs
        state.folderDialog?.let { dialog ->
            FolderEditDialog(
                state = dialog,
                onDismiss = { viewModel.closeFolderDialog() },
                onSave = { name -> viewModel.saveFolder(name) },
            )
        }

        state.folderOptionsTarget?.let { folder ->
            FolderOptionsDialog(
                folder = folder,
                onDismiss = { viewModel.closeFolderOptions() },
                onRename = { viewModel.startRenameFolder(folder) },
                onDeleteMoveToRoot = { viewModel.requestDeleteFolderSafe(folder, moveContentsToRoot = true) },
                onDeleteEverything = { viewModel.requestDeleteFolderSafe(folder, moveContentsToRoot = false) },
            )
        }

        state.moveDialog?.let { moveState ->
            MoveDestinationDialog(
                state = moveState,
                currentFolderId = state.currentFolderId,
                quickCreateOpen = state.quickCreateFolderInMoveOpen,
                onOpenQuickCreate = { viewModel.openQuickCreateFolderInMove() },
                onDismissQuickCreate = { viewModel.closeQuickCreateFolderInMove() },
                onConfirmQuickCreate = { name -> viewModel.createQuickFolderInMove(name) },
                onPickDestination = { id -> viewModel.pickMoveDestination(id) },
                onConfirmMove = { viewModel.confirmMove() },
                onDismiss = { viewModel.closeMoveDialog() },
            )
        }

        state.textEditor?.let { editorState ->
            TextEditorDialog(
                state = editorState,
                onDismiss = { viewModel.closeTextEditor() },
                onCopy = { content -> copyToClipboard(content) },
                onMove = { title, content -> viewModel.moveCurrentTextFromEditor(title, content) },
                onDelete = { viewModel.requestDeleteTextFromEditor() },
                onSave = { title, content -> viewModel.saveTextItem(title, content) },
            )
        }

        state.photoNoteDialog?.let { noteState ->
            PhotoNoteDialog(
                state = noteState,
                onDismiss = { viewModel.closePhotoNoteEditor() },
                onSave = { note -> viewModel.savePhotoNote(note) },
            )
        }

        state.confirmDialog?.let { confirmState ->
            VaultConfirmDialog(
                state = confirmState,
                onDismiss = { viewModel.dismissConfirmDialog() },
            )
        }

        state.importProgress?.let { progress ->
            ImportProgressOverlay(progress = progress)
        }

        VaultToastBanner(
            message = state.toastMessage,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}
