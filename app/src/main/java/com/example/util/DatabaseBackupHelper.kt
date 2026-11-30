package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.database.AppDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupFileInfo(
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val createdAt: Long
)

data class BackupSaveResult(
    val backupInfo: BackupFileInfo,
    val savedLocationLabel: String,
    val savedToCustomFolder: Boolean,
    val fallbackReason: String? = null
)

object DatabaseBackupHelper {

    private const val BACKUP_DIR_NAME = "backups"
    private const val PUBLIC_BACKUP_SUBDIR = "Qilo/Backup"
    private const val BACKUP_MIME_TYPE = "application/x-sqlite3"
    private val SQLITE_MAGIC = "SQLite format 3".toByteArray(Charsets.US_ASCII)

    private fun getBackupDir(context: Context): File {
        return File(context.filesDir, BACKUP_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    private fun canWriteDirectRootBackupDir(): Boolean {
        return runCatching {
            @Suppress("DEPRECATION")
            val rootDir = Environment.getExternalStorageDirectory() ?: return false
            val targetDir = File(rootDir, PUBLIC_BACKUP_SUBDIR)
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }
            targetDir.exists() && targetDir.isDirectory && targetDir.canWrite()
        }.getOrDefault(false)
    }

    fun getDefaultInternalStorageLabel(): String {
        return when {
            canWriteDirectRootBackupDir() -> "Internal HP / $PUBLIC_BACKUP_SUBDIR"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> "Internal HP / Documents/$PUBLIC_BACKUP_SUBDIR"
            else -> "Internal HP / Android/data/.../$PUBLIC_BACKUP_SUBDIR"
        }
    }

    fun formatTreeUriLabel(treeUri: Uri): String {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val colonIndex = docId.indexOf(':')
            if (colonIndex >= 0) {
                val volume = docId.substring(0, colonIndex)
                val relativePath = docId.substring(colonIndex + 1).trim('/')
                val storagePrefix = if (volume.equals("primary", ignoreCase = true)) {
                    "Internal HP"
                } else {
                    "Penyimpanan ($volume)"
                }
                if (relativePath.isBlank()) {
                    "$storagePrefix (Root)"
                } else {
                    "$storagePrefix / $relativePath"
                }
            } else {
                docId.ifBlank { treeUri.lastPathSegment ?: "Folder Pilihan" }
            }
        }.getOrElse {
            treeUri.lastPathSegment ?: "Folder Pilihan"
        }
    }

    fun createBackup(
        context: Context,
        customFolderUri: String = "",
        customFolderLabel: String = ""
    ): Result<BackupSaveResult> {
        return try {
            val db = AppDatabase.getInstance(context)
            db.checkpointWal()

            val dbFile = context.getDatabasePath(AppDatabase.DB_NAME)
            if (!dbFile.exists()) {
                return Result.failure(IllegalStateException("File database belum tersedia."))
            }

            val now = System.currentTimeMillis()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date(now))
            val fileName = "Qilo_Backup_$stamp.db"
            val outFile = File(getBackupDir(context), fileName)

            FileInputStream(dbFile).use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }

            val info = BackupFileInfo(
                fileName = outFile.name,
                filePath = outFile.absolutePath,
                sizeBytes = outFile.length(),
                createdAt = outFile.lastModified()
            )

            // 1. Jika pengguna memilih lokasi folder manual (SAF)
            if (customFolderUri.isNotBlank()) {
                val treeUri = runCatching { Uri.parse(customFolderUri) }.getOrNull()
                if (treeUri != null) {
                    val safResult = writeBackupToSafTree(context, outFile, fileName, treeUri)
                    if (safResult.isSuccess) {
                        val label = customFolderLabel.ifBlank { formatTreeUriLabel(treeUri) }
                        return Result.success(
                            BackupSaveResult(
                                backupInfo = info,
                                savedLocationLabel = label,
                                savedToCustomFolder = true
                            )
                        )
                    }
                }
                val defaultLoc = writeBackupToDefaultInternalStorage(context, outFile, fileName)
                return Result.success(
                    BackupSaveResult(
                        backupInfo = info,
                        savedLocationLabel = defaultLoc,
                        savedToCustomFolder = false,
                        fallbackReason = "Folder pilihan tidak dapat diakses, disimpan ke lokasi default."
                    )
                )
            }

            // 2. Default: langsung simpan ke penyimpanan internal handphone (/Qilo/Backup atau Documents/Qilo/Backup)
            val savedLoc = writeBackupToDefaultInternalStorage(context, outFile, fileName)
            Result.success(
                BackupSaveResult(
                    backupInfo = info,
                    savedLocationLabel = savedLoc,
                    savedToCustomFolder = false
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writeBackupToSafTree(
        context: Context,
        sourceFile: File,
        fileName: String,
        treeUri: Uri
    ): Result<Uri> {
        return try {
            val resolver = context.contentResolver
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val targetUri = DocumentsContract.createDocument(
                resolver,
                parentDocUri,
                BACKUP_MIME_TYPE,
                fileName
            ) ?: return Result.failure(IllegalStateException("Gagal membuat file di folder tujuan."))

            resolver.openOutputStream(targetUri)?.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(IllegalStateException("Tidak dapat menulis ke folder tujuan."))

            Result.success(targetUri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writeBackupToDefaultInternalStorage(
        context: Context,
        sourceFile: File,
        fileName: String
    ): String {
        // Coba simpan langsung ke /Qilo/Backup di penyimpanan internal jika sistem mengizinkan
        val directWritten = runCatching {
            @Suppress("DEPRECATION")
            val rootDir = Environment.getExternalStorageDirectory()
            if (rootDir != null) {
                val targetDir = File(rootDir, PUBLIC_BACKUP_SUBDIR).apply { mkdirs() }
                if (targetDir.exists() && targetDir.canWrite()) {
                    val destFile = File(targetDir, fileName)
                    FileInputStream(sourceFile).use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    return@runCatching true
                }
            }
            false
        }.getOrDefault(false)

        if (directWritten) {
            return "Internal HP / $PUBLIC_BACKUP_SUBDIR"
        }

        // Android 10+ Scoped Storage: simpan ke Documents/Qilo/Backup (bukan folder Download)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relativePath = "${Environment.DIRECTORY_DOCUMENTS}/$PUBLIC_BACKUP_SUBDIR"
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, BACKUP_MIME_TYPE)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val collectionUri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val insertedUri = runCatching {
                resolver.insert(collectionUri, values)
            }.getOrNull()

            if (insertedUri != null) {
                val wrote = runCatching {
                    resolver.openOutputStream(insertedUri)?.use { output ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(output)
                        }
                    } ?: error("Output stream null")
                    val doneValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(insertedUri, doneValues, null, null)
                    true
                }.getOrDefault(false)

                if (wrote) {
                    return "Internal HP / Documents/$PUBLIC_BACKUP_SUBDIR"
                } else {
                    runCatching { resolver.delete(insertedUri, null, null) }
                }
            }
        }

        val appExtDir = context.getExternalFilesDir(null)
        if (appExtDir != null) {
            val backupSubDir = File(appExtDir, PUBLIC_BACKUP_SUBDIR).apply { mkdirs() }
            val extOutFile = File(backupSubDir, fileName)
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(extOutFile).use { output ->
                    input.copyTo(output)
                }
            }
            return extOutFile.parent ?: "Internal HP / $PUBLIC_BACKUP_SUBDIR"
        }

        return sourceFile.parent ?: "Penyimpanan Aplikasi"
    }

    fun listBackups(context: Context): List<BackupFileInfo> {
        val dir = getBackupDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".db") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                BackupFileInfo(
                    fileName = file.name,
                    filePath = file.absolutePath,
                    sizeBytes = file.length(),
                    createdAt = file.lastModified()
                )
            }
            ?: emptyList()
    }

    fun deleteBackup(filePath: String): Boolean {
        return runCatching {
            File(filePath).delete()
        }.getOrDefault(false)
    }

    fun shareBackup(context: Context, filePath: String): Result<Unit> {
        return try {
            val file = File(filePath)
            if (!file.exists()) {
                return Result.failure(IllegalStateException("File backup tidak ditemukan."))
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Backup Database KopiKasir (${file.name})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Simpan / Bagikan File Backup").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun restoreFromFile(context: Context, backupFilePath: String): Result<Unit> {
        val sourceFile = File(backupFilePath)
        if (!sourceFile.exists() || !isValidSqliteFile(sourceFile)) {
            return Result.failure(IllegalArgumentException("File backup tidak valid atau rusak."))
        }
        return replaceDatabaseWith(context, sourceFile)
    }

    fun restoreFromUri(context: Context, uri: Uri): Result<Unit> {
        return try {
            val tempFile = File(context.cacheDir, "restore_temp_${System.currentTimeMillis()}.db")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(IllegalStateException("Tidak dapat membuka file backup yang dipilih."))

            if (!isValidSqliteFile(tempFile)) {
                tempFile.delete()
                return Result.failure(IllegalArgumentException("File bukan database SQLite KopiKasir yang valid."))
            }

            val result = replaceDatabaseWith(context, tempFile)
            tempFile.delete()
            result
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun replaceDatabaseWith(context: Context, sourceFile: File): Result<Unit> {
        return try {
            AppDatabase.checkpointAndCloseIfOpen()

            val dbFile = context.getDatabasePath(AppDatabase.DB_NAME)
            dbFile.parentFile?.mkdirs()

            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()

            FileInputStream(sourceFile).use { input ->
                FileOutputStream(dbFile, false).use { output ->
                    input.copyTo(output)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun isValidSqliteFile(file: File): Boolean {
        if (!file.exists() || file.length() < SQLITE_MAGIC.size) return false
        return try {
            val header = ByteArray(SQLITE_MAGIC.size)
            FileInputStream(file).use { it.read(header) }
            header.contentEquals(SQLITE_MAGIC)
        } catch (_: Exception) {
            false
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
            else -> String.format(Locale("id", "ID"), "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
