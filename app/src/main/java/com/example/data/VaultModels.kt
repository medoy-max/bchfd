package com.example.data

import androidx.compose.ui.graphics.Color
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val ROOT_PHOTOS = "root_photos"
const val ROOT_TEXTS = "root_texts"

enum class VaultMode(val storageKey: String) {
    PHOTOS("photos"),
    TEXTS("texts");

    val rootFolderId: String
        get() = if (this == PHOTOS) ROOT_PHOTOS else ROOT_TEXTS
}

@Entity(
    tableName = "folders",
    indices = [
        Index(value = ["mode", "parentId"]),
        Index(value = ["mode"]),
    ],
)
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val parentId: String,
    val mode: String,
    val createdAt: Long,
)

@Entity(
    tableName = "photos",
    indices = [Index(value = ["folderId"])],
)
data class PhotoEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val imagePath: String,
    val thumbPath: String,
    val fileName: String,
    val note: String,
    val createdAt: Long,
)

@Entity(
    tableName = "texts",
    indices = [Index(value = ["folderId"])],
)
data class TextEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class FolderWithCounts(
    @Embedded val folder: FolderEntity,
    val subFolderCount: Int,
    val itemCount: Int,
)

data class BreadcrumbNode(
    val id: String,
    val name: String,
)

data class FolderTreeNode(
    val id: String,
    val name: String,
    val depth: Int,
)

/**
 * Normalized stroke coordinates in [0f..1f] relative to the bitmap dimensions,
 * plus stroke width expressed as fraction of canvas display width for consistent scaling.
 */
data class NormalizedPoint(
    val x: Float,
    val y: Float,
)

data class PenStroke(
    val points: List<NormalizedPoint>,
    val color: Color,
    val strokeWidthDp: Float,
)
