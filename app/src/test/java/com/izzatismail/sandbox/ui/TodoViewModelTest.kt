package com.izzatismail.sandbox.ui

import com.izzatismail.sandbox.data.LoadResult
import com.izzatismail.sandbox.data.SaveResult
import com.izzatismail.sandbox.data.TodoItem
import com.izzatismail.sandbox.data.TodoRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModelTest {
    private class FakeRepository : TodoRepository {
        var loadResult: LoadResult = LoadResult.Loaded(emptyList())
        var loadGate: CompletableDeferred<Unit>? = null
        var saveGate: CompletableDeferred<Unit>? = null
        val results = ArrayDeque<SaveResult>()
        val saves = mutableListOf<List<TodoItem>>()

        override suspend fun load(): LoadResult {
            loadGate?.await()
            return loadResult
        }

        override suspend fun save(items: List<TodoItem>): SaveResult {
            saves += items
            saveGate?.await()
            return results.removeFirstOrNull() ?: SaveResult.Saved()
        }
    }

    private val repository = FakeRepository()
    private val milk = TodoItem(1, "Buy milk", false)
    private val bill = TodoItem(2, "Pay bill", false)

    private fun TestScope.viewModel(): TodoViewModel {
        val viewModel = TodoViewModel(repository, backgroundScope)
        runCurrent()
        return viewModel
    }

    private val TodoViewModel.texts get() = state.value.items.map { it.text }

    @Test
    fun loadsStoredItems() = runTest {
        repository.loadResult = LoadResult.Loaded(listOf(milk, bill))

        val viewModel = viewModel()

        assertEquals(listOf(milk, bill), viewModel.state.value.items)
        assertTrue(viewModel.state.value.isLoaded)
        assertFalse(viewModel.state.value.loadFailed)
    }

    @Test
    fun addTrimsAppendsInOrderAndSaves() = runTest {
        val viewModel = viewModel()

        assertTrue(viewModel.add("  Buy milk \n"))
        assertTrue(viewModel.add("Pay bill"))
        runCurrent()

        assertEquals(listOf(milk, bill), viewModel.state.value.items)
        assertEquals(listOf(milk, bill), repository.saves.last())
    }

    @Test
    fun blankTextAddsNothing() = runTest {
        val viewModel = viewModel()

        for (text in listOf("", "   ", "\n\n", " \t ")) assertFalse(viewModel.add(text))
        runCurrent()

        assertEquals(emptyList<TodoItem>(), viewModel.state.value.items)
        assertEquals(0, repository.saves.size)
    }

    @Test
    fun accepts200CharactersAndRejects201() = runTest {
        val viewModel = viewModel()

        assertTrue(viewModel.add("a".repeat(200)))
        assertFalse(viewModel.add("b".repeat(201)))

        assertEquals(listOf("a".repeat(200)), viewModel.texts)
    }

    @Test
    fun markupIsKeptAsText() = runTest {
        val viewModel = viewModel()

        viewModel.add("<b>x</b>")

        assertEquals(listOf("<b>x</b>"), viewModel.texts)
    }

    @Test
    fun toggleTwiceRevertsAndUpdatesTheCount() = runTest {
        repository.loadResult = LoadResult.Loaded(listOf(milk, bill))
        val viewModel = viewModel()

        viewModel.toggle(1)
        assertTrue(viewModel.state.value.items.first().done)
        assertEquals(1, viewModel.state.value.remaining)

        viewModel.toggle(1)
        assertFalse(viewModel.state.value.items.first().done)
        assertEquals(2, viewModel.state.value.remaining)
        runCurrent()
        assertEquals(listOf(milk, bill), repository.saves.last())
    }

    @Test
    fun deleteRemovesOnlyThatItem() = runTest {
        repository.loadResult = LoadResult.Loaded(listOf(milk, bill))
        val viewModel = viewModel()

        viewModel.delete(1)
        runCurrent()

        assertEquals(listOf(bill), viewModel.state.value.items)
        assertEquals(listOf(bill), repository.saves.last())
    }

    @Test
    fun newItemsGetIdsAfterTheStoredOnes() = runTest {
        repository.loadResult = LoadResult.Loaded(listOf(milk.copy(id = 7)))
        val viewModel = viewModel()

        viewModel.add("Pay bill")

        assertEquals(listOf(7L, 8L), viewModel.state.value.items.map { it.id })
    }

    @Test
    fun earlyAddWaitsForTheLoad() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.loadGate = gate
        repository.loadResult = LoadResult.Loaded(listOf(milk))
        val viewModel = viewModel()

        assertTrue(viewModel.add("Pay bill"))
        runCurrent()
        assertEquals(0, repository.saves.size)

        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf(milk, bill), viewModel.state.value.items)
        assertEquals(listOf(listOf(milk, bill)), repository.saves)
    }

    @Test
    fun savesRunOneAtATimeAndWriteTheLatestList() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        val viewModel = viewModel()

        viewModel.add("a")
        runCurrent()
        viewModel.add("b")
        viewModel.add("c")
        runCurrent()
        assertEquals(1, repository.saves.size)

        gate.complete(Unit)
        runCurrent()

        assertEquals(2, repository.saves.size)
        assertEquals(listOf("a", "b", "c"), repository.saves.last().map { it.text })
    }

    @Test
    fun corruptedAndUnavailableLoadsShowTheNotice() = runTest {
        for (result in listOf(LoadResult.Corrupted, LoadResult.Unavailable)) {
            repository.loadResult = result

            val viewModel = viewModel()

            assertTrue(viewModel.state.value.loadFailed)
            assertEquals(emptyList<TodoItem>(), viewModel.state.value.items)
        }
    }

    @Test
    fun nextSuccessfulSaveClearsBothNotices() = runTest {
        repository.loadResult = LoadResult.Corrupted
        repository.results += SaveResult.Failed
        val viewModel = viewModel()

        viewModel.add("a")
        runCurrent()
        assertTrue(viewModel.state.value.saveFailed)
        assertTrue(viewModel.state.value.loadFailed)
        assertEquals(listOf("a"), viewModel.texts)

        viewModel.add("b")
        runCurrent()
        assertFalse(viewModel.state.value.saveFailed)
        assertFalse(viewModel.state.value.loadFailed)
        assertEquals(listOf("a", "b"), viewModel.texts)
    }

    @Test
    fun recoveredItemsAreShownFirstAndSurviveChangesMadeWhileSaving() = runTest {
        repository.loadResult = LoadResult.Unavailable
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        repository.results += SaveResult.Saved(listOf(milk, bill), idOffset = 2)

        viewModel.add("c")
        runCurrent()
        viewModel.add("d")
        viewModel.toggle(1)
        gate.complete(Unit)
        runCurrent()

        val expected = listOf(
            milk,
            bill,
            TodoItem(3, "c", true),
            TodoItem(4, "d", false)
        )
        assertEquals(expected, viewModel.state.value.items)
        assertEquals(expected, repository.saves.last())

        viewModel.add("e")
        assertEquals(5L, viewModel.state.value.items.last().id)
    }
}
