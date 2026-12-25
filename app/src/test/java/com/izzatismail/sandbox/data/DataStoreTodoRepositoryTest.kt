package com.izzatismail.sandbox.data

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** These tests use a real DataStore on a temporary file. */
class DataStoreTodoRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val jobs = mutableListOf<Job>()
    private val file: File get() = File(folder.root, "todos.json")
    private val serializer = FailingSerializer()

    private val milk = TodoItem(1, "Buy milk", false)
    private val bill = TodoItem(2, "Pay bill", true)

    /** Passes through to the real serializer, failing on demand. */
    private class FailingSerializer : Serializer<TodoDocument> by TodoSerializer {
        var readFailures = 0
        var writeFailures = 0

        override suspend fun readFrom(input: InputStream): TodoDocument {
            if (readFailures > 0) {
                readFailures--
                throw IOException("read failed")
            }
            return TodoSerializer.readFrom(input)
        }

        override suspend fun writeTo(t: TodoDocument, output: OutputStream) {
            if (writeFailures > 0) {
                writeFailures--
                throw IOException("write failed")
            }
            TodoSerializer.writeTo(t, output)
        }
    }

    /** A new DataStore, as after a process restart. */
    private suspend fun openRepository(): DataStoreTodoRepository {
        jobs.forEach { it.cancelAndJoin() }
        jobs.clear()
        val job = SupervisorJob()
        jobs += job
        val scope = CoroutineScope(Dispatchers.IO + job)
        return DataStoreTodoRepository(
            DataStoreFactory.create(serializer = serializer, scope = scope) { file }
        )
    }

    private suspend fun storeItems(vararg items: TodoItem) {
        assertEquals(SaveResult.Saved(), openRepository().save(items.toList()))
    }

    @After
    fun tearDown() = runBlocking { jobs.forEach { it.cancelAndJoin() } }

    @Test
    fun missingFileLoadsAsEmptyList() = runBlocking {
        assertEquals(LoadResult.Loaded(emptyList()), openRepository().load())
    }

    @Test
    fun savedItemsAreThereAfterReopening() = runBlocking {
        storeItems(milk, bill)

        assertEquals(LoadResult.Loaded(listOf(milk, bill)), openRepository().load())
    }

    @Test
    fun toggleAndDeleteSurviveReopening() = runBlocking {
        storeItems(milk, bill)
        val repository = openRepository()
        repository.save(listOf(milk.copy(done = true)))

        assertEquals(
            LoadResult.Loaded(listOf(milk.copy(done = true))),
            openRepository().load()
        )
    }

    @Test
    fun markupAndUnicodeAreStoredLiterally() = runBlocking {
        val item = TodoItem(1, "<b>x</b> \"quoted\" \\ café 🥛", false)
        storeItems(item)

        assertEquals(LoadResult.Loaded(listOf(item)), openRepository().load())
    }

    private fun assertCorruptedUntilFirstSave(content: ByteArray) = runBlocking {
        file.writeBytes(content)
        val repository = openRepository()

        assertEquals(LoadResult.Corrupted, repository.load())
        assertArrayEquals(content, file.readBytes())
        assertEquals(LoadResult.Corrupted, openRepository().load())

        assertEquals(SaveResult.Saved(), openRepository().save(listOf(milk)))
        assertEquals(LoadResult.Loaded(listOf(milk)), openRepository().load())
    }

    @Test
    fun invalidJsonIsCorrupted() = assertCorruptedUntilFirstSave("{not json".toByteArray())

    @Test
    fun emptyFileIsCorrupted() = assertCorruptedUntilFirstSave(ByteArray(0))

    @Test
    fun wrongShapeIsCorrupted() = assertCorruptedUntilFirstSave("[1,2]".toByteArray())

    @Test
    fun missingFieldsAreCorrupted() = assertCorruptedUntilFirstSave("{}".toByteArray())

    @Test
    fun olderUnknownVersionIsCorrupted() =
        assertCorruptedUntilFirstSave("""{"version":0,"items":[]}""".toByteArray())

    @Test
    fun versionAsTextIsCorrupted() =
        assertCorruptedUntilFirstSave("""{"version":"2","items":[]}""".toByteArray())

    private fun assertNeverOverwritten(content: String) = runBlocking {
        file.writeText(content)
        val repository = openRepository()

        assertEquals(LoadResult.Unsupported, repository.load())
        assertEquals(SaveResult.Failed, repository.save(listOf(milk)))
        assertEquals(SaveResult.Failed, repository.save(emptyList()))
        assertEquals(LoadResult.Unsupported, openRepository().load())
        assertEquals(SaveResult.Failed, openRepository().save(listOf(milk)))
        assertArrayEquals(content.toByteArray(), file.readBytes())
    }

    @Test
    fun newerVersionIsNeverOverwritten() = assertNeverOverwritten("""{"version":2,"items":[]}""")

    @Test
    fun newerVersionWithAnotherShapeIsNeverOverwritten() =
        assertNeverOverwritten("""{"version":3,"lists":{"home":["a"]}}""")

    @Test
    fun newerVersionFoundAfterAFailedReadIsNotOverwritten() = runBlocking {
        val content = """{"version":2,"items":[]}"""
        file.writeText(content)
        val repository = openRepository()
        serializer.readFailures = 1
        assertEquals(LoadResult.Unavailable, repository.load())

        assertEquals(SaveResult.Failed, repository.save(listOf(milk)))
        assertArrayEquals(content.toByteArray(), file.readBytes())
    }

    @Test
    fun highestPossibleStoredIdDoesNotProduceDuplicates() = runBlocking {
        val last = TodoItem(Long.MAX_VALUE, "last", false)
        storeItems(last)
        val repository = openRepository()
        serializer.readFailures = 1
        repository.load()

        repository.save(listOf(milk, bill))

        assertEquals(
            LoadResult.Loaded(listOf(last, milk, bill)),
            openRepository().load()
        )
    }

    @Test
    fun invalidUtf8IsCorrupted() = assertCorruptedUntilFirstSave(byteArrayOf(0xC3.toByte(), 0x28))

    @Test
    fun duplicateIdsAreCorrupted() = assertCorruptedUntilFirstSave(
        (
            """{"version":1,"items":[{"id":1,"text":"a","done":false},""" +
                """{"id":1,"text":"b","done":false}]}"""
            ).toByteArray()
    )

    @Test
    fun savingAfterACorruptedLoadOfAnEmptyListStillReplacesTheFile() = runBlocking {
        file.writeText("broken")
        val repository = openRepository()
        repository.load()

        repository.save(emptyList())

        assertFalse(file.readText() == "broken")
        assertEquals(LoadResult.Loaded(emptyList()), openRepository().load())
    }

    @Test
    fun failedReadOnceThenNextSaveKeepsStoredItems() = runBlocking {
        storeItems(milk, bill)
        val repository = openRepository()
        serializer.readFailures = 1
        assertEquals(LoadResult.Unavailable, repository.load())

        // Added while the list could not be read, so its id starts again at 1.
        val added = TodoItem(1, "Call mum", false)
        val result = repository.save(listOf(added))

        assertEquals(SaveResult.Saved(listOf(milk, bill)), result)
        assertEquals(
            LoadResult.Loaded(listOf(milk, bill, added.copy(id = 3))),
            openRepository().load()
        )
    }

    @Test
    fun savesAfterARecoveryDoNotMergeAgain() = runBlocking {
        storeItems(milk)
        val repository = openRepository()
        serializer.readFailures = 1
        repository.load()
        repository.save(emptyList())

        assertEquals(SaveResult.Saved(), repository.save(listOf(bill)))
        assertEquals(LoadResult.Loaded(listOf(bill)), openRepository().load())
    }

    @Test
    fun readThatKeepsFailingWritesNothing() = runBlocking {
        storeItems(milk)
        val before = file.readBytes()
        val repository = openRepository()
        serializer.readFailures = Int.MAX_VALUE

        assertEquals(LoadResult.Unavailable, repository.load())
        assertEquals(SaveResult.Failed, repository.save(listOf(bill)))
        assertEquals(SaveResult.Failed, repository.save(listOf(bill)))
        assertArrayEquals(before, file.readBytes())

        serializer.readFailures = 0
        assertEquals(SaveResult.Saved(listOf(milk)), repository.save(listOf(bill)))
    }

    @Test
    fun corruptedFileFoundAfterAFailedReadIsReplaced() = runBlocking {
        file.writeText("broken")
        val repository = openRepository()
        serializer.readFailures = 1
        assertEquals(LoadResult.Unavailable, repository.load())

        assertEquals(SaveResult.Saved(), repository.save(listOf(milk)))
        assertEquals(LoadResult.Loaded(listOf(milk)), openRepository().load())
    }

    @Test
    fun failedWriteIsReportedAndTheNextOneWorks() = runBlocking {
        storeItems(milk)
        val repository = openRepository()
        repository.load()
        serializer.writeFailures = 1

        assertEquals(SaveResult.Failed, repository.save(listOf(milk, bill)))
        assertEquals(SaveResult.Saved(), repository.save(listOf(milk, bill)))
        assertEquals(LoadResult.Loaded(listOf(milk, bill)), openRepository().load())
    }

    @Test
    fun failedWriteDuringRecoveryStillMergesNextTime() = runBlocking {
        storeItems(milk)
        val repository = openRepository()
        serializer.readFailures = 1
        repository.load()
        serializer.writeFailures = 1
        val added = TodoItem(1, "Call mum", false)

        assertEquals(SaveResult.Failed, repository.save(listOf(added)))
        assertEquals(SaveResult.Saved(listOf(milk)), repository.save(listOf(added)))
        assertEquals(
            LoadResult.Loaded(listOf(milk, added.copy(id = 2))),
            openRepository().load()
        )
    }
}
