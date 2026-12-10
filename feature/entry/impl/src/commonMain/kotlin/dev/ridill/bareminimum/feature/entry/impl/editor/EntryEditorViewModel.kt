package dev.ridill.bareminimum.feature.entry.impl.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.domain.calc.EntryProblem
import dev.ridill.bareminimum.core.domain.calc.EntryRules
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.scheduleOn
import dev.ridill.bareminimum.core.domain.calc.validateEntry
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import dev.ridill.bareminimum.feature.entry.api.EntryEditorRoute
import dev.ridill.bareminimum.feature.entry.impl.undo.EntryDeletions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Adds an entry by hand or edits, fixes or deletes one (spec "Entry editor"). The edits are a
 * draft in local date and times of the entry's zone; on every change they are turned into
 * instants and checked with `validateEntry` against the entries around that date.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class EntryEditorViewModel(
    private val route: EntryEditorRoute,
    private val entryRepository: TimeEntryRepository,
    private val scheduleRepository: WorkScheduleRepository,
    private val deletions: EntryDeletions,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    /** The loaded entry (null when adding), its zone, the starting draft and the current draft. */
    private val editor = MutableStateFlow<Editor?>(null)
    private val notFound = MutableStateFlow(false)
    private val isSaving = MutableStateFlow(false)
    private val showDiscardDialog = MutableStateFlow(false)

    private val effectChannel = Channel<EntryEditorEffect>(Channel.BUFFERED)
    val effects: Flow<EntryEditorEffect> = effectChannel.receiveAsFlow()

    /** Entries from the day before to the day after the draft's date: anything it could overlap. */
    private val nearby: Flow<List<TimeEntry>> = editor
        .map { it?.draft?.date }
        .distinctUntilChanged()
        .flatMapLatest { date ->
            if (date == null) {
                flowOf(emptyList())
            } else {
                entryRepository.observeEntriesBetween(
                    date.minus(1, DateTimeUnit.DAY),
                    date.plus(1, DateTimeUnit.DAY),
                )
            }
        }

    val uiState: StateFlow<EntryEditorUiState> = combine(
        editor,
        nearby,
        notFound,
        isSaving,
        showDiscardDialog,
    ) { editor, nearby, notFound, isSaving, showDiscardDialog ->
        when {
            notFound -> EntryEditorUiState(isLoading = false, isNew = false, notFound = true)
            editor == null -> EntryEditorUiState(isNew = route.entryId == null)
            else -> buildState(editor, nearby, isSaving, showDiscardDialog)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EntryEditorUiState(isNew = route.entryId == null))

    init {
        viewModelScope.launch { load() }
    }

    fun onEvent(event: EntryEditorEvent) {
        when (event) {
            is EntryEditorEvent.SetDate -> edit { it.copy(date = event.date) }
            is EntryEditorEvent.SetStart -> edit { it.copy(start = event.time) }
            is EntryEditorEvent.SetEnd -> edit { it.copy(end = event.time) }
            EntryEditorEvent.ClearEnd -> if (editor.value?.canBeRunning == true) {
                edit { it.copy(end = null, endsNextDay = false) }
            }
            is EntryEditorEvent.SetEndsNextDay -> edit { it.copy(endsNextDay = event.endsNextDay) }
            is EntryEditorEvent.NoteChanged -> edit { it.copy(note = event.text.take(EntryRules.MAX_NOTE_LENGTH)) }
            EntryEditorEvent.Save -> save()
            EntryEditorEvent.Delete -> delete()
            EntryEditorEvent.Back -> if (uiState.value.hasChanges) {
                showDiscardDialog.value = true
            } else {
                effectChannel.trySend(EntryEditorEffect.Close)
            }
            EntryEditorEvent.ConfirmDiscard -> {
                showDiscardDialog.value = false
                effectChannel.trySend(EntryEditorEffect.Close)
            }
            EntryEditorEvent.DismissDiscard -> showDiscardDialog.value = false
        }
    }

    private suspend fun load() {
        val id = route.entryId
        if (id != null) {
            val entry = entryRepository.observeEntry(id).first()
            if (entry == null) {
                notFound.value = true
                return
            }
            val zone = TimeZone.of(entry.zoneId)
            val draft = entry.toDraft(zone)
            editor.value = Editor(entry = entry, zone = zone, initial = draft, draft = draft)
        } else {
            val zone = timeProvider.timeZone()
            val date = route.date?.let(LocalDate::parse)
                ?: timeProvider.now().toLocalDateTime(zone).date
            // Start from that weekday's scheduled hours, the usual shape of a missed entry.
            val schedules = scheduleRepository.observeSchedules().first()
            val days = scheduleOn(date, schedules)?.days ?: ScheduleDefaults.days()
            val day = days.getValue(date.dayOfWeek)
            val draft = Draft(date = date, start = day.start, end = day.end, endsNextDay = false, note = "")
            editor.value = Editor(entry = null, zone = zone, initial = draft, draft = draft)
        }
    }

    /** Applies [change] to the draft. "Ends next day" turns off once the end is after the start again. */
    private fun edit(change: (Draft) -> Draft) {
        editor.update { current ->
            current ?: return@update null
            val changed = change(current.draft)
            val normalized = if (changed.end != null && changed.end > changed.start) {
                changed.copy(endsNextDay = false)
            } else {
                changed
            }
            current.copy(draft = normalized)
        }
    }

    private fun buildState(
        editor: Editor,
        nearby: List<TimeEntry>,
        isSaving: Boolean,
        showDiscardDialog: Boolean,
    ): EntryEditorUiState {
        val now = timeProvider.now()
        val draft = editor.draft
        val start = draft.startInstant(editor.zone)
        val end = draft.endInstant(editor.zone)
        val problems = validateEntry(
            start = start,
            end = end,
            note = draft.note,
            now = now,
            others = nearby,
            entryId = editor.entry?.id,
        )
        val byId = nearby.associateBy { it.id }
        return EntryEditorUiState(
            isLoading = false,
            isNew = editor.entry == null,
            date = draft.date,
            start = draft.start,
            end = draft.end,
            endsNextDay = draft.endsNextDay,
            canBeRunning = editor.canBeRunning,
            note = draft.note,
            worked = ((end ?: now) - start).coerceAtLeast(Duration.ZERO),
            isEdited = editor.entry != null &&
                (editor.entry.source == EntrySource.MANUAL || editor.entry.editedAt != null),
            problems = problems.filter { it.blocksSave },
            overlaps = problems
                .filterIsInstance<EntryProblem.Overlaps>()
                .mapNotNull { byId[it.entryId]?.toOverlapUi(draft.date) },
            hasChanges = draft != editor.initial,
            isSaving = isSaving,
            showDiscardDialog = showDiscardDialog,
        )
    }

    private fun save() {
        if (!uiState.value.canSave) return
        val editor = editor.value ?: return
        if (!isSaving.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                val draft = editor.draft
                val start = draft.startInstant(editor.zone)
                val end = draft.endInstant(editor.zone)
                val note = draft.note.trim()
                val now = timeProvider.now()
                if (editor.entry == null) {
                    entryRepository.addManual(start, requireNotNull(end), editor.zone, note, now)
                } else {
                    entryRepository.update(editor.entry.copy(start = start, end = end, note = note), now)
                }
                effectChannel.send(EntryEditorEffect.Close)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Blocking problems disable Save, so this is a storage error or a race with clock in.
                effectChannel.send(EntryEditorEffect.SaveFailed)
            } finally {
                isSaving.value = false
            }
        }
    }

    private fun delete() {
        val entry = editor.value?.entry ?: return
        if (!isSaving.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                entryRepository.delete(entry.id, timeProvider.now())
                deletions.notifyDeleted(entry.id)
                effectChannel.send(EntryEditorEffect.Close)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                effectChannel.send(EntryEditorEffect.DeleteFailed)
            } finally {
                isSaving.value = false
            }
        }
    }

    private data class Editor(
        /** The entry being edited, or null when adding. */
        val entry: TimeEntry?,
        /** The entry's own zone; the device zone for a new entry. */
        val zone: TimeZone,
        val initial: Draft,
        val draft: Draft,
    ) {
        /** Only the entry that is running now may keep an empty end. */
        val canBeRunning: Boolean get() = entry != null && entry.end == null
    }
}

/** The entry as edited, in local date and times. Times keep their seconds until changed. */
internal data class Draft(
    val date: LocalDate,
    val start: LocalTime,
    val end: LocalTime?,
    val endsNextDay: Boolean,
    val note: String,
)

private fun TimeEntry.toDraft(zone: TimeZone): Draft {
    val startLocal = start.toLocalDateTime(zone)
    val endLocal = end?.toLocalDateTime(zone)
    return Draft(
        date = startLocal.date,
        start = startLocal.time,
        end = endLocal?.time,
        endsNextDay = endLocal != null && endLocal.date > startLocal.date,
        note = note,
    )
}

private fun Draft.startInstant(zone: TimeZone): Instant = LocalDateTime(date, start).toInstant(zone)

private fun Draft.endInstant(zone: TimeZone): Instant? = end?.let { time ->
    val endDate = if (endsNextDay) date.plus(1, DateTimeUnit.DAY) else date
    LocalDateTime(endDate, time).toInstant(zone)
}

private fun TimeEntry.toOverlapUi(draftDate: LocalDate): OverlapUi {
    val zone = TimeZone.of(zoneId)
    val startLocal = start.toLocalDateTime(zone)
    return OverlapUi(
        id = id,
        start = startLocal.time,
        end = end?.toLocalDateTime(zone)?.time,
        date = startLocal.date.takeIf { it != draftDate },
    )
}
