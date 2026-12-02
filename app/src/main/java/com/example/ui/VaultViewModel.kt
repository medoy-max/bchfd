package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BreadcrumbNode
import com.example.data.FolderEntity
import com.example.data.FolderTreeNode
import com.example.data.FolderWithCounts
import com.example.data.ImageStorageManager
import com.example.data.PenStroke
import com.example.data.PhotoEntity
import com.example.data.ROOT_PHOTOS
import com.example.data.ROOT_TEXTS
import com.example.data.TextEntity
import com.example.data.VaultDatabase
import com.example.data.VaultMode
import com.example.data.VaultRepository
import com.example.ui.theme.PenSwatches
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class FolderDialogState(
    val editingFolderId: String? = null,
    val initialName: String = "",
)

data class MoveDialogState(
    val targetIds: List<String>,
    val treeNodes: List<FolderTreeNode>,
    val pickedFolderId: String? = null,
)

data class TextEditorState(
    val editingId: String? = null,
    val title: String = "",
    val content: String = "",
    val displayNumber: Int? = null,
)

data class ViewerState(
    val currentIndex: Int,
    val isPenMode: Boolean = false,
    val penColor: Color = PenSwatches.first(),
    val penSize: Float = 8f,
)

data class PhotoNoteDialogState(
    val photoId: String,
    val initialNote: String,
)

data class ConfirmDialogState(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val isDestructive: Boolean = true,
    val onConfirm: () -> Unit,
)

data class ImportProgressState(
    val current: Int,
    val total: Int,
)

data class VaultUiState(
    val mode: VaultMode = VaultMode.PHOTOS,
    val currentFolderId: String = ROOT_PHOTOS,
    val breadcrumbs: List<BreadcrumbNode> = listOf(BreadcrumbNode(ROOT_PHOTOS, "العامة")),
    val folders: List<FolderWithCounts> = emptyList(),
    val photos: List<PhotoEntity> = emptyList(),
    val texts: List<TextEntity> = emptyList(),
    val searchQuery: String = "",
    val selectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val storageBadge: String = "حفظ محلي آمن",
    val folderDialog: FolderDialogState? = null,
    val folderOptionsTarget: FolderEntity? = null,
    val moveDialog: MoveDialogState? = null,
    val quickCreateFolderInMoveOpen: Boolean = false,
    val textEditor: TextEditorState? = null,
    val viewerState: ViewerState? = null,
    val photoNoteDialog: PhotoNoteDialogState? = null,
    val confirmDialog: ConfirmDialogState? = null,
    val importProgress: ImportProgressState? = null,
    val toastMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VaultRepository by lazy {
        val db = VaultDatabase.getInstance(application)
        VaultRepository(db.vaultDao(), ImageStorageManager(application))
    }

    private val modeFlow = MutableStateFlow(VaultMode.PHOTOS)
    private val folderByModeFlow = MutableStateFlow(
        mapOf(
            VaultMode.PHOTOS to ROOT_PHOTOS,
            VaultMode.TEXTS to ROOT_TEXTS,
        )
    )
    private val searchFlow = MutableStateFlow("")
    private val selectionModeFlow = MutableStateFlow(false)
    private val selectedIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    private val storageBadgeFlow = MutableStateFlow("حفظ محلي آمن")

    private val folderDialogFlow = MutableStateFlow<FolderDialogState?>(null)
    private val folderOptionsFlow = MutableStateFlow<FolderEntity?>(null)
    private val moveDialogFlow = MutableStateFlow<MoveDialogState?>(null)
    private val quickCreateInMoveFlow = MutableStateFlow(false)
    private val textEditorFlow = MutableStateFlow<TextEditorState?>(null)
    private val viewerFlow = MutableStateFlow<ViewerState?>(null)
    private val photoNoteDialogFlow = MutableStateFlow<PhotoNoteDialogState?>(null)
    private val confirmDialogFlow = MutableStateFlow<ConfirmDialogState?>(null)
    private val importProgressFlow = MutableStateFlow<ImportProgressState?>(null)
    private val toastFlow = MutableStateFlow<String?>(null)

    private var toastJob: Job? = null

    private val locationFlow = combine(modeFlow, folderByModeFlow) { mode, folderMap ->
        mode to (folderMap[mode] ?: mode.rootFolderId)
    }

    private val foldersFlow = locationFlow.flatMapLatest { (mode, folderId) ->
        repository.observeFolders(mode, folderId)
    }

    private val photosFlow = locationFlow.flatMapLatest { (mode, folderId) ->
        if (mode == VaultMode.PHOTOS) repository.observePhotos(folderId) else flowOf(emptyList())
    }

    private val textsFlow = locationFlow.flatMapLatest { (mode, folderId) ->
        if (mode == VaultMode.TEXTS) repository.observeTexts(folderId) else flowOf(emptyList())
    }

    private val breadcrumbsFlow = locationFlow.flatMapLatest { (mode, folderId) ->
        repository.observeAllFolders(mode).map {
            repository.getBreadcrumbChain(mode, folderId)
        }
    }

    private val dataSliceFlow = combine(
        locationFlow,
        breadcrumbsFlow,
        foldersFlow,
        photosFlow,
        textsFlow,
    ) { (mode, folderId), breadcrumbs, folders, photos, texts ->
        DataSlice(mode, folderId, breadcrumbs, folders, photos, texts)
    }

    private val interactionSliceFlow = combine(
        searchFlow,
        selectionModeFlow,
        selectedIdsFlow,
        storageBadgeFlow,
        importProgressFlow,
        toastFlow,
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        InteractionSlice(
            searchQuery = arr[0] as String,
            selectionMode = arr[1] as Boolean,
            selectedIds = arr[2] as Set<String>,
            storageBadge = arr[3] as String,
            importProgress = arr[4] as ImportProgressState?,
            toastMessage = arr[5] as String?,
        )
    }

    private val modalSliceFlow = combine(
        folderDialogFlow,
        folderOptionsFlow,
        moveDialogFlow,
        quickCreateInMoveFlow,
        textEditorFlow,
        viewerFlow,
        photoNoteDialogFlow,
        confirmDialogFlow,
    ) { arr ->
        ModalSlice(
            folderDialog = arr[0] as FolderDialogState?,
            folderOptionsTarget = arr[1] as FolderEntity?,
            moveDialog = arr[2] as MoveDialogState?,
            quickCreateInMoveOpen = arr[3] as Boolean,
            textEditor = arr[4] as TextEditorState?,
            viewerState = arr[5] as ViewerState?,
            photoNoteDialog = arr[6] as PhotoNoteDialogState?,
            confirmDialog = arr[7] as ConfirmDialogState?,
        )
    }

    val uiState: StateFlow<VaultUiState> = combine(
        dataSliceFlow,
        interactionSliceFlow,
        modalSliceFlow,
    ) { data, inter, modals ->
        val q = inter.searchQuery.trim().lowercase()
        val filteredPhotos = if (q.isEmpty()) {
            data.photos
        } else {
            data.photos.filter { p ->
                p.note.lowercase().contains(q) || p.fileName.lowercase().contains(q)
            }
        }
        val filteredTexts = if (q.isEmpty()) {
            data.texts
        } else {
            data.texts.filter { t ->
                t.title.lowercase().contains(q) || t.content.lowercase().contains(q)
            }
        }

        val safeViewer = modals.viewerState?.let { v ->
            if (filteredPhotos.isEmpty()) null
            else v.copy(currentIndex = v.currentIndex.coerceIn(0, filteredPhotos.lastIndex))
        }

        VaultUiState(
            mode = data.mode,
            currentFolderId = data.folderId,
            breadcrumbs = data.breadcrumbs,
            folders = data.folders,
            photos = filteredPhotos,
            texts = filteredTexts,
            searchQuery = inter.searchQuery,
            selectionMode = inter.selectionMode,
            selectedIds = inter.selectedIds,
            storageBadge = inter.storageBadge,
            folderDialog = modals.folderDialog,
            folderOptionsTarget = modals.folderOptionsTarget,
            moveDialog = modals.moveDialog,
            quickCreateFolderInMoveOpen = modals.quickCreateInMoveOpen,
            textEditor = modals.textEditor,
            viewerState = safeViewer,
            photoNoteDialog = modals.photoNoteDialog,
            confirmDialog = modals.confirmDialog,
            importProgress = inter.importProgress,
            toastMessage = inter.toastMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState(),
    )

    init {
        refreshStorageBadge()
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        toastFlow.value = message
        toastJob = viewModelScope.launch {
            delay(2_200)
            toastFlow.value = null
        }
    }

    fun switchMode(newMode: VaultMode) {
        if (modeFlow.value == newMode) return
        toggleSelectionMode(false)
        searchFlow.value = ""
        modeFlow.value = newMode
    }

    fun openFolder(folderId: String) {
        toggleSelectionMode(false)
        searchFlow.value = ""
        val mode = modeFlow.value
        folderByModeFlow.update { it + (mode to folderId) }
    }

    fun navigateUpOneFolder(): Boolean {
        val state = uiState.value
        val rootId = state.mode.rootFolderId
        if (state.currentFolderId == rootId) return false
        val parentBreadcrumb = state.breadcrumbs.dropLast(1).lastOrNull()
        openFolder(parentBreadcrumb?.id ?: rootId)
        return true
    }

    fun onSearchQueryChange(query: String) {
        searchFlow.value = query
    }

    fun toggleSelectionMode(force: Boolean? = null) {
        val next = force ?: !selectionModeFlow.value
        selectionModeFlow.value = next
        if (!next) {
            selectedIdsFlow.value = emptySet()
        }
    }

    fun toggleItemSelection(id: String) {
        if (!selectionModeFlow.value) {
            selectionModeFlow.value = true
        }
        selectedIdsFlow.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun selectAllVisible() {
        val state = uiState.value
        val visibleIds = if (state.mode == VaultMode.PHOTOS) {
            state.photos.map { it.id }
        } else {
            state.texts.map { it.id }
        }
        if (visibleIds.isEmpty()) return
        val current = selectedIdsFlow.value
        selectedIdsFlow.value = if (current.size == visibleIds.size && visibleIds.all { it in current }) {
            emptySet()
        } else {
            visibleIds.toSet()
        }
    }

    /* ================= Folders ================= */

    fun openCreateFolderDialog() {
        folderDialogFlow.value = FolderDialogState(editingFolderId = null, initialName = "")
    }

    fun openFolderOptions(folder: FolderEntity) {
        folderOptionsFlow.value = folder
    }

    fun closeFolderOptions() {
        folderOptionsFlow.value = null
    }

    fun startRenameFolder(folder: FolderEntity) {
        folderOptionsFlow.value = null
        folderDialogFlow.value = FolderDialogState(editingFolderId = folder.id, initialName = folder.name)
    }

    fun closeFolderDialog() {
        folderDialogFlow.value = null
    }

    fun saveFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            showToast("أدخل اسم القسم أولاً")
            return
        }
        val dialog = folderDialogFlow.value ?: return
        val mode = modeFlow.value
        val parentId = folderByModeFlow.value[mode] ?: mode.rootFolderId
        viewModelScope.launch {
            if (dialog.editingFolderId != null) {
                repository.renameFolder(dialog.editingFolderId, trimmed)
                showToast("تم تغيير الاسم")
            } else {
                repository.createFolder(mode, parentId, trimmed)
                showToast("تم إنشاء \"$trimmed\"")
            }
            folderDialogFlow.value = null
            refreshStorageBadge()
        }
    }

    fun requestDeleteFolderSafe(folder: FolderEntity, moveContentsToRoot: Boolean) {
        folderOptionsFlow.value = null
        if (moveContentsToRoot) {
            performDeleteFolder(folder.id, moveContentsToRoot = true)
        } else {
            confirmDialogFlow.value = ConfirmDialogState(
                title = "حذف القسم نهائياً",
                message = "سيتم حذف قسم \"${folder.name}\" وكل ما بداخله نهائياً. هل أنت متأكد؟",
                confirmLabel = "حذف نهائياً",
                isDestructive = true,
                onConfirm = { performDeleteFolder(folder.id, moveContentsToRoot = false) },
            )
        }
    }

    private fun performDeleteFolder(folderId: String, moveContentsToRoot: Boolean) {
        val mode = modeFlow.value
        viewModelScope.launch {
            val removedIds = repository.deleteFolderSafe(folderId, mode, moveContentsToRoot)
            val currentFolder = folderByModeFlow.value[mode] ?: mode.rootFolderId
            if (currentFolder in removedIds) {
                folderByModeFlow.update { it + (mode to mode.rootFolderId) }
            }
            refreshStorageBadge()
            showToast(if (moveContentsToRoot) "تم نقل المحتويات إلى العامة" else "تم حذف القسم")
        }
    }

    /* ================= Import Photos ================= */

    fun importPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val targetFolder = folderByModeFlow.value[VaultMode.PHOTOS] ?: ROOT_PHOTOS
        viewModelScope.launch {
            importProgressFlow.value = ImportProgressState(0, uris.size)
            val count = repository.importPhotos(uris, targetFolder) { cur, total ->
                importProgressFlow.value = ImportProgressState(cur, total)
            }
            importProgressFlow.value = null
            refreshStorageBadge()
            if (count > 0) {
                showToast("تم حفظ $count صورة محلياً")
            } else {
                showToast("تعذر استيراد الصور")
            }
        }
    }

    /* ================= Texts ================= */

    fun openNewTextDialog() {
        textEditorFlow.value = TextEditorState()
    }

    fun openTextEditor(item: TextEntity, displayNumber: Int) {
        textEditorFlow.value = TextEditorState(
            editingId = item.id,
            title = item.title,
            content = item.content,
            displayNumber = displayNumber,
        )
    }

    fun closeTextEditor() {
        textEditorFlow.value = null
    }

    fun saveTextItem(title: String, content: String) {
        if (content.trim().isEmpty() && title.trim().isEmpty()) {
            showToast("اكتب النص أولاً")
            return
        }
        val current = textEditorFlow.value ?: return
        val folderId = folderByModeFlow.value[VaultMode.TEXTS] ?: ROOT_TEXTS
        viewModelScope.launch {
            repository.saveText(
                id = current.editingId,
                folderId = folderId,
                title = title,
                content = content,
            )
            textEditorFlow.value = null
            refreshStorageBadge()
            showToast(if (current.editingId != null) "تم حفظ التعديلات" else "تم حفظ النص محلياً")
        }
    }

    fun moveCurrentTextFromEditor(title: String, content: String) {
        val current = textEditorFlow.value ?: return
        val editingId = current.editingId ?: return
        val folderId = folderByModeFlow.value[VaultMode.TEXTS] ?: ROOT_TEXTS
        viewModelScope.launch {
            if (content.trim().isNotEmpty() || title.trim().isNotEmpty()) {
                repository.saveText(editingId, folderId, title, content)
            }
            textEditorFlow.value = null
            openMoveDialog(listOf(editingId))
        }
    }

    fun requestDeleteTextFromEditor() {
        val current = textEditorFlow.value ?: return
        val editingId = current.editingId ?: return
        confirmDialogFlow.value = ConfirmDialogState(
            title = "حذف النص",
            message = "هل تريد حذف هذا النص نهائياً؟",
            confirmLabel = "حذف",
            isDestructive = true,
            onConfirm = {
                viewModelScope.launch {
                    repository.deleteText(editingId)
                    textEditorFlow.value = null
                    refreshStorageBadge()
                    showToast("تم حذف النص")
                }
            },
        )
    }

    /* ================= Move ================= */

    fun openMoveDialog(explicitIds: List<String>? = null) {
        val ids = explicitIds ?: selectedIdsFlow.value.toList()
        if (ids.isEmpty()) {
            showToast("حدد عنصراً واحداً على الأقل")
            return
        }
        val mode = modeFlow.value
        viewModelScope.launch {
            val tree = repository.getFlatFolderTree(mode)
            moveDialogFlow.value = MoveDialogState(
                targetIds = ids,
                treeNodes = tree,
                pickedFolderId = null,
            )
        }
    }

    fun closeMoveDialog() {
        moveDialogFlow.value = null
        quickCreateInMoveFlow.value = false
    }

    fun pickMoveDestination(folderId: String) {
        val currentFolder = folderByModeFlow.value[modeFlow.value] ?: modeFlow.value.rootFolderId
        if (folderId == currentFolder) {
            showToast("العناصر موجودة بالفعل هنا")
            return
        }
        moveDialogFlow.update { it?.copy(pickedFolderId = folderId) }
    }

    fun openQuickCreateFolderInMove() {
        quickCreateInMoveFlow.value = true
    }

    fun closeQuickCreateFolderInMove() {
        quickCreateInMoveFlow.value = false
    }

    fun createQuickFolderInMove(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            showToast("أدخل اسم القسم أولاً")
            return
        }
        val mode = modeFlow.value
        val currentMove = moveDialogFlow.value ?: return
        val parentId = currentMove.pickedFolderId ?: mode.rootFolderId
        viewModelScope.launch {
            val created = repository.createFolder(mode, parentId, trimmed)
            val updatedTree = repository.getFlatFolderTree(mode)
            moveDialogFlow.value = currentMove.copy(
                treeNodes = updatedTree,
                pickedFolderId = created.id,
            )
            quickCreateInMoveFlow.value = false
            showToast("تم إنشاء \"$trimmed\"")
        }
    }

    fun confirmMove() {
        val moveState = moveDialogFlow.value ?: return
        val picked = moveState.pickedFolderId
        if (picked == null) {
            showToast("اختر القسم الذي تريد النقل إليه")
            return
        }
        val mode = modeFlow.value
        val currentFolder = folderByModeFlow.value[mode] ?: mode.rootFolderId
        if (picked == currentFolder) {
            showToast("العناصر موجودة بالفعل هنا")
            return
        }
        val count = moveState.targetIds.size
        viewModelScope.launch {
            repository.moveItems(mode, moveState.targetIds, picked)
            moveDialogFlow.value = null
            toggleSelectionMode(false)
            showToast("تم نقل $count عنصر بنجاح")
        }
    }

    fun requestDeleteSelected() {
        val ids = selectedIdsFlow.value.toList()
        if (ids.isEmpty()) {
            showToast("حدد عناصر أولاً")
            return
        }
        val mode = modeFlow.value
        confirmDialogFlow.value = ConfirmDialogState(
            title = "حذف المحدد",
            message = "هل تريد حذف ${ids.size} عنصر نهائياً؟",
            confirmLabel = "حذف",
            isDestructive = true,
            onConfirm = {
                viewModelScope.launch {
                    repository.deleteItems(mode, ids)
                    toggleSelectionMode(false)
                    refreshStorageBadge()
                    showToast("تم حذف ${ids.size} عنصر")
                }
            },
        )
    }

    /* ================= Photo Viewer & Pen ================= */

    fun openPhotoViewer(index: Int) {
        viewerFlow.value = ViewerState(currentIndex = index)
    }

    fun closePhotoViewer() {
        viewerFlow.value = null
    }

    fun stepViewerPhoto(delta: Int) {
        val photos = uiState.value.photos
        val current = viewerFlow.value ?: return
        val next = current.currentIndex + delta
        if (next in photos.indices) {
            viewerFlow.value = current.copy(currentIndex = next, isPenMode = false)
        }
    }

    fun setPenMode(enabled: Boolean) {
        viewerFlow.update { it?.copy(isPenMode = enabled) }
    }

    fun setPenColor(color: Color) {
        viewerFlow.update { it?.copy(penColor = color) }
    }

    fun setPenSize(size: Float) {
        viewerFlow.update { it?.copy(penSize = size) }
    }

    fun saveDrawingOnCurrentPhoto(
        photo: PhotoEntity,
        strokes: List<PenStroke>,
        displayViewportWidthPx: Float,
        onComplete: () -> Unit,
    ) {
        if (strokes.isEmpty()) {
            showToast("لم ترسم شيئاً")
            setPenMode(false)
            onComplete()
            return
        }
        viewModelScope.launch {
            val updated = repository.savePhotoDrawing(photo.id, strokes, displayViewportWidthPx)
            setPenMode(false)
            refreshStorageBadge()
            if (updated != null) {
                showToast("تم حفظ التعديل على الصورة")
            } else {
                showToast("تعذر الحفظ")
            }
            onComplete()
        }
    }

    fun openPhotoNoteEditor(photo: PhotoEntity) {
        photoNoteDialogFlow.value = PhotoNoteDialogState(photo.id, photo.note)
    }

    fun closePhotoNoteEditor() {
        photoNoteDialogFlow.value = null
    }

    fun savePhotoNote(note: String) {
        val dialog = photoNoteDialogFlow.value ?: return
        viewModelScope.launch {
            repository.updatePhotoNote(dialog.photoId, note)
            photoNoteDialogFlow.value = null
            showToast("تم حفظ نص الصورة")
        }
    }

    fun moveCurrentViewedPhoto(photo: PhotoEntity) {
        viewerFlow.value = null
        openMoveDialog(listOf(photo.id))
    }

    fun requestDeleteViewedPhoto(photo: PhotoEntity) {
        confirmDialogFlow.value = ConfirmDialogState(
            title = "حذف الصورة",
            message = "هل تريد حذف هذه الصورة نهائياً؟",
            confirmLabel = "حذف",
            isDestructive = true,
            onConfirm = {
                viewModelScope.launch {
                    repository.deleteItems(VaultMode.PHOTOS, listOf(photo.id))
                    viewerFlow.value = null
                    refreshStorageBadge()
                    showToast("تم حذف الصورة")
                }
            },
        )
    }

    fun showConfirmDialog(
        title: String,
        message: String,
        confirmLabel: String,
        isDestructive: Boolean = true,
        onConfirm: () -> Unit,
    ) {
        confirmDialogFlow.value = ConfirmDialogState(title, message, confirmLabel, isDestructive, onConfirm)
    }

    fun dismissConfirmDialog() {
        confirmDialogFlow.value = null
    }

    private fun refreshStorageBadge() {
        viewModelScope.launch {
            val bytes = repository.calculateStorageBytes()
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            val formatted = String.format(Locale.US, "%.1f", mb)
            storageBadgeFlow.value = "حفظ محمي • $formatted MB"
        }
    }

    private data class DataSlice(
        val mode: VaultMode,
        val folderId: String,
        val breadcrumbs: List<BreadcrumbNode>,
        val folders: List<FolderWithCounts>,
        val photos: List<PhotoEntity>,
        val texts: List<TextEntity>,
    )

    private data class InteractionSlice(
        val searchQuery: String,
        val selectionMode: Boolean,
        val selectedIds: Set<String>,
        val storageBadge: String,
        val importProgress: ImportProgressState?,
        val toastMessage: String?,
    )

    private data class ModalSlice(
        val folderDialog: FolderDialogState?,
        val folderOptionsTarget: FolderEntity?,
        val moveDialog: MoveDialogState?,
        val quickCreateInMoveOpen: Boolean,
        val textEditor: TextEditorState?,
        val viewerState: ViewerState?,
        val photoNoteDialog: PhotoNoteDialogState?,
        val confirmDialog: ConfirmDialogState?,
    )
}
