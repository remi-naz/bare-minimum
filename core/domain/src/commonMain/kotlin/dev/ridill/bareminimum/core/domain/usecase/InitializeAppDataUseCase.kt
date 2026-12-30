package dev.ridill.bareminimum.core.domain.usecase

import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository

/**
 * Launch-time housekeeping: inserts the default schedule on first launch and purges entries that
 * were soft-deleted in an earlier session.
 */
public class InitializeAppDataUseCase(
    private val scheduleRepository: WorkScheduleRepository,
    private val entryRepository: TimeEntryRepository,
) {
    public suspend operator fun invoke() {
        scheduleRepository.ensureDefaultSchedule()
        entryRepository.purgeDeleted()
    }
}
