package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {

    @Query(
        """
        SELECT f.*,
          (SELECT COUNT(*) FROM folders sub WHERE sub.mode = f.mode AND sub.parentId = f.id) AS subFolderCount,
          CASE WHEN f.mode = 'photos'
            THEN (SELECT COUNT(*) FROM photos p WHERE p.folderId = f.id)
            ELSE (SELECT COUNT(*) FROM texts t WHERE t.folderId = f.id)
          END AS itemCount
        FROM folders f
        WHERE f.mode = :mode AND f.parentId = :parentId
        ORDER BY f.createdAt ASC, f.name ASC
        """
    )
    fun observeFoldersWithCounts(mode: String, parentId: String): Flow<List<FolderWithCounts>>

    @Query("SELECT * FROM folders WHERE mode = :mode ORDER BY createdAt ASC, name ASC")
    fun observeAllFoldersByMode(mode: String): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE mode = :mode ORDER BY createdAt ASC, name ASC")
    suspend fun getAllFoldersByMode(mode: String): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    suspend fun getFolderById(id: String): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id IN (:ids)")
    suspend fun deleteFoldersByIds(ids: List<String>)

    @Query("SELECT * FROM photos WHERE folderId = :folderId ORDER BY createdAt ASC")
    fun observePhotosByFolder(folderId: String): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE folderId IN (:folderIds)")
    suspend fun getPhotosByFolderIds(folderIds: List<String>): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE id IN (:ids)")
    suspend fun getPhotosByIds(ids: List<String>): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE id = :id LIMIT 1")
    suspend fun getPhotoById(id: String): PhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PhotoEntity)

    @Update
    suspend fun updatePhoto(photo: PhotoEntity)

    @Query("UPDATE photos SET folderId = :targetFolderId WHERE id IN (:ids)")
    suspend fun movePhotosToFolder(ids: List<String>, targetFolderId: String)

    @Query("UPDATE photos SET folderId = :targetFolderId WHERE folderId IN (:sourceFolderIds)")
    suspend fun movePhotosFromFolders(sourceFolderIds: List<String>, targetFolderId: String)

    @Query("DELETE FROM photos WHERE id IN (:ids)")
    suspend fun deletePhotosByIds(ids: List<String>)

    @Query("DELETE FROM photos WHERE folderId IN (:folderIds)")
    suspend fun deletePhotosByFolderIds(folderIds: List<String>)

    @Query("SELECT * FROM texts WHERE folderId = :folderId ORDER BY createdAt ASC")
    fun observeTextsByFolder(folderId: String): Flow<List<TextEntity>>

    @Query("SELECT * FROM texts WHERE id = :id LIMIT 1")
    suspend fun getTextById(id: String): TextEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertText(text: TextEntity)

    @Update
    suspend fun updateText(text: TextEntity)

    @Query("UPDATE texts SET folderId = :targetFolderId WHERE id IN (:ids)")
    suspend fun moveTextsToFolder(ids: List<String>, targetFolderId: String)

    @Query("UPDATE texts SET folderId = :targetFolderId WHERE folderId IN (:sourceFolderIds)")
    suspend fun moveTextsFromFolders(sourceFolderIds: List<String>, targetFolderId: String)

    @Query("DELETE FROM texts WHERE id IN (:ids)")
    suspend fun deleteTextsByIds(ids: List<String>)

    @Query("DELETE FROM texts WHERE folderId IN (:folderIds)")
    suspend fun deleteTextsByFolderIds(folderIds: List<String>)
}
