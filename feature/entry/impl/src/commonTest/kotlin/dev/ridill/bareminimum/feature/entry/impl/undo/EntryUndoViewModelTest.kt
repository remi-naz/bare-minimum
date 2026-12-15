package dev.ridill.bareminimum.feature.entry.impl.undo

import dev.ridill.bareminimum.feature.entry.impl.FakeTimeEntryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class EntryUndoViewModelTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val entries = FakeTimeEntryRepository()
    private val deletions = EntryDeletions()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun reportsDeletionsAndRestoresOnUndo() = runTest {
        val viewModel = EntryUndoViewModel(deletions, entries)
        val messages = mutableListOf<EntryUndoMessage>()
        backgroundScope.launch { viewModel.messages.collect { messages += it } }
        runCurrent()
        val id = entries.add(Instant.fromEpochSeconds(1_000), Instant.fromEpochSeconds(4_600), zone)
        entries.delete(id, Instant.fromEpochSeconds(5_000))

        deletions.notifyDeleted(id)
        runCurrent()
        assertEquals(listOf<EntryUndoMessage>(EntryUndoMessage.Deleted(id)), messages)

        viewModel.undo(id)
        runCurrent()
        assertNotNull(entries.get(id))
    }

    @Test
    fun undoFailsWhenAnotherEntryIsRunning() = runTest {
        val viewModel = EntryUndoViewModel(deletions, entries)
        val messages = mutableListOf<EntryUndoMessage>()
        backgroundScope.launch { viewModel.messages.collect { messages += it } }
        runCurrent()
        val id = entries.add(Instant.fromEpochSeconds(1_000), null, zone)
        entries.delete(id, Instant.fromEpochSeconds(5_000))
        entries.add(Instant.fromEpochSeconds(6_000), null, zone)

        viewModel.undo(id)
        runCurrent()

        assertEquals(listOf<EntryUndoMessage>(EntryUndoMessage.RestoreFailed), messages)
    }
}
