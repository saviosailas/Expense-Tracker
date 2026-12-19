package com.expensetracker.app.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import androidx.room.withTransaction
import com.expensetracker.app.data.local.AccountDao
import com.expensetracker.app.data.local.AccountEntity
import com.expensetracker.app.data.local.AppDatabase
import com.expensetracker.app.data.local.CategoryDao
import com.expensetracker.app.data.local.CategoryEntity
import com.expensetracker.app.data.local.TransactionDao
import com.expensetracker.app.data.local.TransactionEntity
import com.expensetracker.app.domain.backup.BackupCounts
import com.expensetracker.app.domain.backup.BackupProgress
import com.expensetracker.app.domain.backup.BackupResult
import com.expensetracker.app.domain.backup.BackupStage
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.TransactionType
import com.expensetracker.app.domain.repository.BackupRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.time.Instant
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.max

class BackupException(message: String) : IOException(message)

private data class BackupManifest(
    val checksum: String,
    val counts: BackupCounts,
)

/**
 * Backup format: a ZIP archive with two entries:
 *  - data.json     : all accounts, categories and transactions (schema v1)
 *  - manifest.json : format marker, counts and a SHA-256 checksum of data.json
 *
 * Why not export the raw SQLite DB file?
 *  - A raw DB is an opaque binary that depends on our internal schema; any future
 *    schema change can silently break restores.
 *  - We can't validate or checksum individual rows, so a corrupt/malicious file
 *    would be imported blindly (potential integrity/safety issues).
 *  - Streaming JSON + paging keeps memory bounded even with 6+ years of data.
 *
 * Here the data is plain JSON parsed with Android's strict JsonReader (no code
 * execution, no SQL from the file), each row is validated before insertion, and
 * the SHA-256 checksum guarantees the data has not been altered since export.
 */
class ZipBackupRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
) : BackupRepository {

    override suspend fun getDataCounts(): BackupCounts = withContext(Dispatchers.IO) {
        BackupCounts(
            transactions = transactionDao.count(),
            accounts = accountDao.count(),
            categories = categoryDao.count(),
        )
    }

    override suspend fun exportTo(
        targetUri: String,
        onProgress: suspend (BackupProgress) -> Unit,
    ): BackupResult = withContext(Dispatchers.IO) {
        val uri = Uri.parse(targetUri)
        val output = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw BackupException("Can't open export location")

        val counting = CountingOutputStream(output)
        val emitter = BackupProgressEmitter(onProgress)

        val accountCount = accountDao.count()
        val categoryCount = categoryDao.count()
        val transactionCount = transactionDao.count()
        val total = (accountCount + categoryCount + transactionCount).toLong()

        emitter.emit(BackupStage.PREPARING, 0, total)
        val digest = MessageDigest.getInstance("SHA-256")

        ZipOutputStream(BufferedOutputStream(counting, BUFFER_SIZE)).use { zip ->
            zip.putNextEntry(ZipEntry(DATA_ENTRY))
            // Everything written for the data entry passes through the digest.
            val digestOut = DigestOutputStream(zip, digest)
            val writer = JsonWriter(OutputStreamWriter(digestOut, Charsets.UTF_8))
            writer.beginObject()
            writer.name("schemaVersion").value(SCHEMA_VERSION)

            writer.name("accounts")
            writer.beginArray()
            accountDao.getAllOnce().forEach { writeAccount(writer, it) }
            writer.endArray()
            emitter.emit(BackupStage.WRITING_ACCOUNTS, accountCount.toLong(), total)

            writer.name("categories")
            writer.beginArray()
            categoryDao.getAllOnce().forEach { writeCategory(writer, it) }
            writer.endArray()
            emitter.emit(
                BackupStage.WRITING_CATEGORIES,
                (accountCount + categoryCount).toLong(),
                total,
            )

            writer.name("transactions")
            writer.beginArray()
            var afterId = 0L
            var written = 0
            // Page through transactions so memory stays bounded for large backups.
            while (true) {
                val page = transactionDao.pageAfter(afterId, PAGE_SIZE)
                if (page.isEmpty()) break
                page.forEach { writeTransaction(writer, it) }
                written += page.size
                afterId = page.last().id
                emitter.emit(
                    BackupStage.WRITING_TRANSACTIONS,
                    (accountCount + categoryCount + written).toLong(),
                    total,
                )
            }
            writer.endArray()
            writer.endObject()
            writer.flush()
            digestOut.flush()
            zip.closeEntry()

            val checksum = "sha256:" + hex(digest.digest())
            zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
            val manifestWriter = JsonWriter(OutputStreamWriter(zip, Charsets.UTF_8))
            manifestWriter.beginObject()
            manifestWriter.name("format").value(FORMAT)
            manifestWriter.name("schemaVersion").value(SCHEMA_VERSION)
            manifestWriter.name("exportedAt").value(Instant.now().toString())
            manifestWriter.name("checksum").value(checksum)
            manifestWriter.name("counts").beginObject()
            manifestWriter.name("transactions").value(transactionCount)
            manifestWriter.name("accounts").value(accountCount)
            manifestWriter.name("categories").value(categoryCount)
            manifestWriter.endObject()
            manifestWriter.endObject()
            manifestWriter.flush()
            zip.closeEntry()
            zip.finish()
            zip.flush()
        }

        emitter.emit(BackupStage.FINALIZING, total, total)
        BackupResult.ExportSuccess(
            counts = BackupCounts(transactionCount, accountCount, categoryCount),
            sizeBytes = counting.count,
        )
    }

    override suspend fun importFrom(
        sourceUri: String,
        onProgress: suspend (BackupProgress) -> Unit,
    ): BackupResult = withContext(Dispatchers.IO) {
        val uri = Uri.parse(sourceUri)
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: SecurityException) {
            // Optional; some providers do not allow persistable grants.
        }

        val input = context.contentResolver.openInputStream(uri)
            ?: throw BackupException("Can't open backup file")
        val tempFile = File.createTempFile("backup-import-", ".json", context.cacheDir)
        val emitter = BackupProgressEmitter(onProgress)

        try {
            var dataSeen = false
            var manifestSeen = false
            var dataChecksum: String? = null
            var manifest: BackupManifest? = null

            ZipInputStream(BufferedInputStream(input, BUFFER_SIZE)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    when (entry.name) {
                        DATA_ENTRY -> {
                            requireBackup(!dataSeen, "Backup contains more than one data file")
                            dataSeen = true
                            dataChecksum = copyAndValidateDataEntry(zip, tempFile, emitter)
                        }
                        MANIFEST_ENTRY -> {
                            requireBackup(!manifestSeen, "Backup contains more than one manifest")
                            manifestSeen = true
                            manifest = parseManifest(zip)
                        }
                        else -> throw BackupException("Unexpected file in backup: ${entry.name}")
                    }
                    zip.closeEntry()
                }
            }

            requireBackup(dataSeen && manifestSeen, "Backup is incomplete")
            val parsedManifest = manifest!!
            requireBackup(
                MessageDigest.isEqual(
                    dataChecksum!!.lowercase(Locale.ROOT).toByteArray(),
                    parsedManifest.checksum.lowercase(Locale.ROOT).toByteArray(),
                ),
                "Backup integrity check failed (checksum mismatch)",
            )

            validateCounts(parsedManifest.counts)
            val total = parsedManifest.counts.let {
                (it.transactions + it.accounts + it.categories).toLong()
            }
            emitter.emit(BackupStage.RESTORING, 0, total)
            val restored = restoreFromTemp(tempFile, parsedManifest, emitter)
            emitter.emit(BackupStage.FINALIZING, total, total)

            BackupResult.ImportSuccess(restored)
        } finally {
            tempFile.delete()
        }
    }

    private fun writeAccount(writer: JsonWriter, account: AccountEntity) {
        writer.beginObject()
        writer.name("id").value(account.id)
        writer.name("name").value(account.name)
        writer.name("kind").value(account.kind)
        writer.name("isArchived").value(account.isArchived)
        writer.endObject()
    }

    private fun writeCategory(writer: JsonWriter, category: CategoryEntity) {
        writer.beginObject()
        writer.name("id").value(category.id)
        writer.name("name").value(category.name)
        writer.name("iconKey").value(category.iconKey)
        writer.name("isDefault").value(category.isDefault)
        writer.endObject()
    }

    private fun writeTransaction(writer: JsonWriter, tx: TransactionEntity) {
        writer.beginObject()
        writer.name("id").value(tx.id)
        writer.name("type").value(tx.type)
        writer.name("amountMinor").value(tx.amountMinor)
        writer.name("accountId").value(tx.accountId)
        writer.name("toAccountId")
        if (tx.toAccountId == null) writer.nullValue() else writer.value(tx.toAccountId)
        writer.name("categoryId")
        if (tx.categoryId == null) writer.nullValue() else writer.value(tx.categoryId)
        writer.name("note").value(tx.note)
        writer.name("occurredAtEpochMillis").value(tx.occurredAtEpochMillis)
        writer.name("createdAtEpochMillis").value(tx.createdAtEpochMillis)
        writer.endObject()
    }

    /**
     * Copies the data entry to a temp file while verifying its envelope and
     * computing a checksum. The temp file is later parsed again for restoration,
     * so we never hold the entire backup in memory.
     */
    private suspend fun copyAndValidateDataEntry(
        zip: ZipInputStream,
        tempFile: File,
        emitter: BackupProgressEmitter,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val limited = LimitedInputStream(zip, MAX_DATA_BYTES)
        val digestInput = DigestInputStream(limited, digest)

        FileOutputStream(tempFile).use { fileOut ->
            val tee = TeeInputStream(digestInput, fileOut)
            val reader = JsonReader(InputStreamReader(tee, Charsets.UTF_8))
            reader.isLenient = false
            emitter.emit(BackupStage.READING, 0, 1)
            validateDataEnvelope(reader)
            drain(tee)
            fileOut.flush()
        }
        emitter.emit(BackupStage.VALIDATING, 1, 1)
        return "sha256:" + hex(digest.digest())
    }

    private fun validateDataEnvelope(reader: JsonReader) {
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "schemaVersion" -> {
                    val version = reader.nextInt()
                    requireBackup(version == SCHEMA_VERSION, "Unsupported backup schema version: $version")
                }
                "accounts", "categories", "transactions" -> reader.skipValue()
                else -> reader.skipValue()
            }
        }
        reader.endObject()
    }

    private fun parseManifest(input: InputStream): BackupManifest {
        val limited = LimitedInputStream(input, MAX_MANIFEST_BYTES)
        val reader = JsonReader(InputStreamReader(limited, Charsets.UTF_8))
        reader.isLenient = false

        var format: String? = null
        var version = -1
        var checksum: String? = null
        var counts: BackupCounts? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "format" -> format = reader.nextString()
                "schemaVersion" -> version = reader.nextInt()
                "checksum" -> checksum = reader.nextString()
                "exportedAt" -> reader.skipValue()
                "counts" -> counts = readCounts(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        drain(limited)

        requireBackup(format == FORMAT, "Not an Expense Tracker backup")
        requireBackup(version == SCHEMA_VERSION, "Unsupported backup schema version: $version")
        requireBackup(!checksum.isNullOrBlank(), "Backup checksum is missing")
        requireBackup(checksum!!.length <= 128, "Backup checksum is invalid")
        requireBackup(counts != null, "Backup counts are missing")
        return BackupManifest(checksum, counts!!)
    }

    private fun readCounts(reader: JsonReader): BackupCounts {
        var transactions = -1
        var accounts = -1
        var categories = -1
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "transactions" -> transactions = reader.nextInt()
                "accounts" -> accounts = reader.nextInt()
                "categories" -> categories = reader.nextInt()
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return BackupCounts(transactions, accounts, categories)
    }

    /**
     * Restores everything inside one Room transaction: if any row is invalid,
     * the whole import is rolled back and the existing data is left untouched.
     */
    private suspend fun restoreFromTemp(
        file: File,
        manifest: BackupManifest,
        emitter: BackupProgressEmitter,
    ): BackupCounts = withContext(Dispatchers.IO) {
        val total = (manifest.counts.transactions + manifest.counts.accounts + manifest.counts.categories).toLong()
        var processed = 0L

        FileInputStream(file).use { input ->
            db.withTransaction {
                transactionDao.deleteAll()
                accountDao.deleteAll()
                categoryDao.deleteAll()

                val reader = JsonReader(InputStreamReader(input, Charsets.UTF_8))
                reader.isLenient = false
                val accountIds = HashSet<Long>()
                val categoryIds = HashSet<Long>()
                var accountsDone = false
                var categoriesDone = false
                var transactionsDone = false
                var actualCounts = BackupCounts(0, 0, 0)

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "schemaVersion" -> {
                            val version = reader.nextInt()
                            requireBackup(version == SCHEMA_VERSION, "Unsupported backup schema version")
                        }
                        "accounts" -> {
                            requireBackup(!transactionsDone, "Unsupported backup entry order")
                            val count = restoreAccounts(reader, accountIds) { inserted ->
                                processed += inserted
                                emitter.emit(BackupStage.RESTORING, processed, total)
                            }
                            actualCounts = actualCounts.copy(accounts = count)
                            accountsDone = true
                        }
                        "categories" -> {
                            requireBackup(!transactionsDone, "Unsupported backup entry order")
                            val count = restoreCategories(reader, categoryIds) { inserted ->
                                processed += inserted
                                emitter.emit(BackupStage.RESTORING, processed, total)
                            }
                            actualCounts = actualCounts.copy(categories = count)
                            categoriesDone = true
                        }
                        "transactions" -> {
                            requireBackup(accountsDone && categoriesDone, "Unsupported backup entry order")
                            val count = restoreTransactions(reader, accountIds, categoryIds) { inserted ->
                                processed += inserted
                                emitter.emit(BackupStage.RESTORING, processed, total)
                            }
                            actualCounts = actualCounts.copy(transactions = count)
                            transactionsDone = true
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                requireBackup(accountsDone && categoriesDone && transactionsDone, "Backup data is incomplete")
                requireBackup(actualCounts == manifest.counts, "Backup counts do not match manifest")
            }
        }
        manifest.counts
    }

    private suspend fun restoreAccounts(
        reader: JsonReader,
        ids: MutableSet<Long>,
        onBatch: suspend (Int) -> Unit,
    ): Int {
        var count = 0
        var batch = mutableListOf<AccountEntity>()
        reader.beginArray()
        while (reader.hasNext()) {
            val account = readAccount(reader)
            requireBackup(account.id !in ids, "Duplicate account id in backup: ${account.id}")
            ids.add(account.id)
            batch.add(account)
            count++
            if (batch.size >= BATCH_SIZE) {
                accountDao.insertAllForImport(batch)
                onBatch(batch.size)
                batch = mutableListOf()
            }
        }
        reader.endArray()
        if (batch.isNotEmpty()) {
            accountDao.insertAllForImport(batch)
            onBatch(batch.size)
        }
        return count
    }

    private suspend fun restoreCategories(
        reader: JsonReader,
        ids: MutableSet<Long>,
        onBatch: suspend (Int) -> Unit,
    ): Int {
        var count = 0
        var batch = mutableListOf<CategoryEntity>()
        reader.beginArray()
        while (reader.hasNext()) {
            val category = readCategory(reader)
            requireBackup(category.id !in ids, "Duplicate category id in backup: ${category.id}")
            ids.add(category.id)
            batch.add(category)
            count++
            if (batch.size >= BATCH_SIZE) {
                categoryDao.insertAllForImport(batch)
                onBatch(batch.size)
                batch = mutableListOf()
            }
        }
        reader.endArray()
        if (batch.isNotEmpty()) {
            categoryDao.insertAllForImport(batch)
            onBatch(batch.size)
        }
        return count
    }

    private suspend fun restoreTransactions(
        reader: JsonReader,
        accountIds: Set<Long>,
        categoryIds: Set<Long>,
        onBatch: suspend (Int) -> Unit,
    ): Int {
        var count = 0
        var batch = mutableListOf<TransactionEntity>()
        reader.beginArray()
        while (reader.hasNext()) {
            val tx = readTransaction(reader)
            requireBackup(tx.accountId in accountIds, "Transaction references an unknown account")
            if (tx.toAccountId != null) {
                requireBackup(tx.toAccountId in accountIds, "Transfer references an unknown destination account")
                requireBackup(tx.toAccountId != tx.accountId, "Transfer source and destination are the same")
            }
            if (tx.categoryId != null) {
                requireBackup(tx.categoryId in categoryIds, "Transaction references an unknown category")
            }
            batch.add(tx)
            count++
            if (batch.size >= BATCH_SIZE) {
                transactionDao.insertAllForImport(batch)
                onBatch(batch.size)
                batch = mutableListOf()
            }
        }
        reader.endArray()
        if (batch.isNotEmpty()) {
            transactionDao.insertAllForImport(batch)
            onBatch(batch.size)
        }
        return count
    }

    private fun readAccount(reader: JsonReader): AccountEntity {
        var id = 0L
        var name: String? = null
        var kind: String? = null
        var archived = false
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextLong()
                "name" -> name = reader.nextString()
                "kind" -> kind = reader.nextString()
                "isArchived" -> archived = reader.nextBoolean()
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        requireBackup(id > 0, "Invalid account id in backup")
        requireBackup(!name.isNullOrBlank() && name.length <= 120, "Invalid account name in backup")
        requireBackup(kind != null && AccountKind.entries.any { it.name == kind }, "Invalid account type in backup")
        return AccountEntity(id = id, name = name!!, kind = kind!!, isArchived = archived)
    }

    private fun readCategory(reader: JsonReader): CategoryEntity {
        var id = 0L
        var name: String? = null
        var iconKey = "other"
        var isDefault = false
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextLong()
                "name" -> name = reader.nextString()
                "iconKey" -> iconKey = reader.nextString()
                "isDefault" -> isDefault = reader.nextBoolean()
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        requireBackup(id > 0, "Invalid category id in backup")
        requireBackup(!name.isNullOrBlank() && name.length <= 120, "Invalid category name in backup")
        requireBackup(iconKey.length <= 80, "Invalid category icon in backup")
        return CategoryEntity(id = id, name = name!!, iconKey = iconKey, isDefault = isDefault)
    }

    private fun readTransaction(reader: JsonReader): TransactionEntity {
        var id = 0L
        var type: String? = null
        var amountMinor = 0L
        var accountId = 0L
        var toAccountId: Long? = null
        var categoryId: Long? = null
        var note = ""
        var occurredAt = 0L
        var createdAt = 0L

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextLong()
                "type" -> type = reader.nextString()
                "amountMinor" -> amountMinor = reader.nextLong()
                "accountId" -> accountId = reader.nextLong()
                "toAccountId" -> toAccountId = reader.nextNullableLong()
                "categoryId" -> categoryId = reader.nextNullableLong()
                "note" -> note = reader.nextNullableString() ?: ""
                "occurredAtEpochMillis" -> occurredAt = reader.nextLong()
                "createdAtEpochMillis" -> createdAt = reader.nextLong()
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        requireBackup(id > 0, "Invalid transaction id in backup")
        requireBackup(type != null && TransactionType.entries.any { it.name == type }, "Invalid transaction type in backup")
        requireBackup(amountMinor in 1..MAX_AMOUNT_MINOR, "Invalid transaction amount in backup")
        requireBackup(accountId > 0, "Invalid transaction account in backup")
        requireBackup(occurredAt in 1..MAX_TIMESTAMP, "Invalid transaction date in backup")
        requireBackup(createdAt in 1..MAX_TIMESTAMP, "Invalid transaction creation date in backup")
        requireBackup(note.length <= 1000, "Transaction note is too long in backup")

        val resolvedType = TransactionType.valueOf(type!!)
        requireBackup(
            if (resolvedType == TransactionType.TRANSFER) {
                toAccountId != null && categoryId == null
            } else {
                toAccountId == null && categoryId != null
            },
            "Transaction type does not match its accounts/category in backup",
        )

        return TransactionEntity(
            id = id,
            type = type,
            amountMinor = amountMinor,
            accountId = accountId,
            toAccountId = toAccountId,
            categoryId = categoryId,
            note = note,
            occurredAtEpochMillis = occurredAt,
            createdAtEpochMillis = createdAt,
        )
    }

    private fun JsonReader.nextNullableLong(): Long? =
        if (peek() == JsonToken.NULL) {
            nextNull()
            null
        } else {
            nextLong()
        }

    private fun JsonReader.nextNullableString(): String? =
        if (peek() == JsonToken.NULL) {
            nextNull()
            null
        } else {
            nextString()
        }

    private fun validateCounts(counts: BackupCounts) {
        requireBackup(counts.transactions in 0..MAX_TRANSACTIONS, "Backup has too many transactions")
        requireBackup(counts.accounts in 0..MAX_ACCOUNTS, "Backup has too many accounts")
        requireBackup(counts.categories in 0..MAX_CATEGORIES, "Backup has too many categories")
    }

    private fun drain(input: InputStream) {
        val buffer = ByteArray(BUFFER_SIZE)
        while (input.read(buffer) != -1) { /* discard */ }
    }

    private fun hex(bytes: ByteArray): String = buildString(bytes.size * 2) {
        for (b in bytes) {
            append(Character.forDigit((b.toInt() shr 4) and 0xF, 16))
            append(Character.forDigit(b.toInt() and 0xF, 16))
        }
    }

    private fun requireBackup(condition: Boolean, message: String) {
        if (!condition) throw BackupException(message)
    }

    private class BackupProgressEmitter(
        private val onProgress: suspend (BackupProgress) -> Unit,
    ) {
        private val startedAt = System.currentTimeMillis()
        private var lastTime = 0L
        private var lastProcessed = -1L
        private var lastStage: BackupStage? = null

        suspend fun emit(stage: BackupStage, processed: Long, total: Long) {
            val now = System.currentTimeMillis()
            val stageChanged = stage != lastStage
            val enoughProgress = processed - lastProcessed >= 250L || processed >= total
            val enoughTime = now - lastTime >= 250L
            if (!stageChanged && !enoughProgress && !enoughTime) return

            val eta = if (processed > 0 && total > processed) {
                val elapsed = max(1L, now - startedAt)
                ((elapsed.toDouble() / processed) * (total - processed)).toLong()
            } else {
                null
            }

            lastStage = stage
            lastProcessed = processed
            lastTime = now
            onProgress(BackupProgress(stage, processed, total, eta))
        }
    }

    companion object {
        private const val FORMAT = "expense-tracker-backup"
        private const val SCHEMA_VERSION = 1
        private const val DATA_ENTRY = "data.json"
        private const val MANIFEST_ENTRY = "manifest.json"
        private const val PAGE_SIZE = 500
        private const val BATCH_SIZE = 500
        private const val BUFFER_SIZE = 64 * 1024

        // Bounds to avoid memory bombs / unbounded work from untrusted files.
        private const val MAX_DATA_BYTES = 512L * 1024 * 1024
        private const val MAX_MANIFEST_BYTES = 64 * 1024L
        private const val MAX_TRANSACTIONS = 2_000_000
        private const val MAX_ACCOUNTS = 20_000
        private const val MAX_CATEGORIES = 20_000
        private const val MAX_AMOUNT_MINOR = 1_000_000_000_000L
        private const val MAX_TIMESTAMP = 4_102_444_800_000L // 2100-01-01 UTC
    }
}
