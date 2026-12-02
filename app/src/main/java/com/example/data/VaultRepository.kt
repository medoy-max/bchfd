package com.example.data

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class VaultRepository(
    private val dao: VaultDao,
    private val imageStorage: ImageStorageManager,
) {
    fun observeFolders(mode: VaultMode, parentId: String): Flow<List<FolderWithCounts>> =
        dao.observeFoldersWithCounts(mode.storageKey, parentId)

    fun observeAllFolders(mode: VaultMode): Flow<List<FolderEntity>> =
        dao.observeAllFoldersByMode(mode.storageKey)

    fun observePhotos(folderId: String): Flow<List<PhotoEntity>> =
        dao.observePhotosByFolder(folderId)

    fun observeTexts(folderId: String): Flow<List<TextEntity>> =
        dao.observeTextsByFolder(folderId)

    suspend fun getBreadcrumbChain(mode: VaultMode, folderId: String): List<BreadcrumbNode> {
        val rootId = mode.rootFolderId
        val chain = mutableListOf<BreadcrumbNode>()
        var curId = folderId
        var guard = 0
        while (curId != rootId && guard < 40) {
            val folder = dao.getFolderById(curId) ?: break
            chain.add(0, BreadcrumbNode(id = folder.id, name = folder.name))
            curId = folder.parentId
            guard++
        }
        chain.add(0, BreadcrumbNode(id = rootId, name = "العامة"))
        return chain
    }

    suspend fun createFolder(mode: VaultMode, parentId: String, name: String): FolderEntity {
        val folder = FolderEntity(
            id = newUid(),
            name = name.trim(),
            parentId = parentId,
            mode = mode.storageKey,
            createdAt = System.currentTimeMillis(),
        )
        dao.insertFolder(folder)
        return folder
    }

    suspend fun renameFolder(folderId: String, newName: String) {
        val existing = dao.getFolderById(folderId) ?: return
        dao.updateFolder(existing.copy(name = newName.trim()))
    }

    suspend fun deleteFolderSafe(
        folderId: String,
        mode: VaultMode,
        moveContentsToRoot: Boolean,
    ): Set<String> {
        val all = dao.getAllFoldersByMode(mode.storageKey)
        val descendantIds = collectDescendantIds(folderId, all)
        val rootId = mode.rootFolderId

        if (mode == VaultMode.PHOTOS) {
            if (moveContentsToRoot) {
                dao.movePhotosFromFolders(descendantIds, rootId)
            } else {
                val doomedPhotos = dao.getPhotosByFolderIds(descendantIds)
                imageStorage.deleteFiles(doomedPhotos.flatMap { listOf(it.imagePath, it.thumbPath) })
                dao.deletePhotosByFolderIds(descendantIds)
            }
        } else {
            if (moveContentsToRoot) {
                dao.moveTextsFromFolders(descendantIds, rootId)
            } else {
                dao.deleteTextsByFolderIds(descendantIds)
            }
        }
        dao.deleteFoldersByIds(descendantIds)
        return descendantIds.toSet()
    }

    suspend fun importPhotos(
        uris: List<Uri>,
        folderId: String,
        onProgress: (current: Int, total: Int) -> Unit,
    ): Int {
        var imported = 0
        val baseTime = System.currentTimeMillis()
        uris.forEachIndexed { index, uri ->
            onProgress(index + 1, uris.size)
            val id = newUid()
            val saved = imageStorage.importFromUri(id, uri)
            if (saved != null) {
                dao.insertPhoto(
                    PhotoEntity(
                        id = id,
                        folderId = folderId,
                        imagePath = saved.imagePath,
                        thumbPath = saved.thumbPath,
                        fileName = saved.fileName,
                        note = "",
                        createdAt = baseTime + index,
                    )
                )
                imported++
            }
        }
        return imported
    }

    suspend fun updatePhotoNote(photoId: String, note: String) {
        val existing = dao.getPhotoById(photoId) ?: return
        dao.updatePhoto(existing.copy(note = note))
    }

    suspend fun savePhotoDrawing(
        photoId: String,
        strokes: List<PenStroke>,
        displayViewportWidthPx: Float,
    ): PhotoEntity? {
        val existing = dao.getPhotoById(photoId) ?: return null
        val saved = imageStorage.renderStrokesAndSave(
            photoId = photoId,
            oldImagePath = existing.imagePath,
            oldThumbPath = existing.thumbPath,
            strokes = strokes,
            displayViewportWidthPx = displayViewportWidthPx,
        ) ?: return null
        val updated = existing.copy(
            imagePath = saved.imagePath,
            thumbPath = saved.thumbPath,
        )
        dao.updatePhoto(updated)
        return updated
    }

    suspend fun saveText(
        id: String?,
        folderId: String,
        title: String,
        content: String,
    ) {
        val now = System.currentTimeMillis()
        if (id != null) {
            val existing = dao.getTextById(id)
            if (existing != null) {
                dao.updateText(
                    existing.copy(
                        title = title.trim(),
                        content = content,
                        updatedAt = now,
                    )
                )
                return
            }
        }
        dao.insertText(
            TextEntity(
                id = newUid(),
                folderId = folderId,
                title = title.trim(),
                content = content,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    suspend fun deleteText(id: String) {
        dao.deleteTextsByIds(listOf(id))
    }

    suspend fun moveItems(mode: VaultMode, ids: List<String>, targetFolderId: String) {
        if (ids.isEmpty()) return
        if (mode == VaultMode.PHOTOS) {
            dao.movePhotosToFolder(ids, targetFolderId)
        } else {
            dao.moveTextsToFolder(ids, targetFolderId)
        }
    }

    suspend fun deleteItems(mode: VaultMode, ids: List<String>) {
        if (ids.isEmpty()) return
        if (mode == VaultMode.PHOTOS) {
            val photos = dao.getPhotosByIds(ids)
            imageStorage.deleteFiles(photos.flatMap { listOf(it.imagePath, it.thumbPath) })
            dao.deletePhotosByIds(ids)
        } else {
            dao.deleteTextsByIds(ids)
        }
    }

    suspend fun getFlatFolderTree(mode: VaultMode): List<FolderTreeNode> {
        val all = dao.getAllFoldersByMode(mode.storageKey)
        val result = mutableListOf(FolderTreeNode(id = mode.rootFolderId, name = "العامة", depth = 0))
        fun walk(parentId: String, depth: Int) {
            all.filter { it.parentId == parentId }.forEach { child ->
                result.add(FolderTreeNode(id = child.id, name = child.name, depth = depth))
                walk(child.id, depth + 1)
            }
        }
        walk(mode.rootFolderId, 1)
        return result
    }

    suspend fun calculateStorageBytes(): Long = imageStorage.calculateTotalStorageBytes()

    private fun collectDescendantIds(rootId: String, all: List<FolderEntity>): List<String> {
        val result = mutableListOf(rootId)
        val queue = ArrayDeque<String>()
        queue.add(rootId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (f in all) {
                if (f.parentId == cur) {
                    result.add(f.id)
                    queue.add(f.id)
                }
            }
        }
        return result
    }

    private fun newUid(): String =
        System.currentTimeMillis().toString(36) + "_" + UUID.randomUUID().toString().take(8)
}
