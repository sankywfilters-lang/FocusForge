package com.example

import com.example.data.local.CustomTimerPresetEntity
import com.example.data.local.FocusDao
import com.example.data.local.FocusSessionEntity
import com.example.data.local.PresetDao
import com.example.data.local.SessionMode
import com.example.data.repository.FocusRepository
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class FocusForgeLogicTest {

    private val fakeFocusDao = object : FocusDao {
        override fun getAllSessions(): Flow<List<FocusSessionEntity>> = flowOf(emptyList())
        override fun getSessionsForDate(dateKey: String): Flow<List<FocusSessionEntity>> = flowOf(emptyList())
        override fun getSessionsSince(startDateKey: String): Flow<List<FocusSessionEntity>> = flowOf(emptyList())
        override suspend fun insertSession(session: FocusSessionEntity): Long = 1L
        override suspend fun deleteSession(id: Long) {}
        override suspend fun clearAllSessions() {}
    }

    private val fakePresetDao = object : PresetDao {
        override fun getAllPresets(): Flow<List<CustomTimerPresetEntity>> = flowOf(emptyList())
        override suspend fun insertPreset(preset: CustomTimerPresetEntity): Long = 1L
        override suspend fun deletePreset(preset: CustomTimerPresetEntity) {}
    }

    private val repository = FocusRepository(fakeFocusDao, fakePresetDao)

    @Test
    fun productivityScore_reflectsRealGoalProgress() {
        assertEquals(0, repository.computeProductivityScore(0, 120, 0, 4))
        assertEquals(100, repository.computeProductivityScore(120, 120, 4, 4))
        assertEquals(50, repository.computeProductivityScore(60, 120, 2, 4))
    }

    @Test
    fun computeStreaks_countsConsecutiveFocusDays() {
        val fmt = DateTimeFormatter.ISO_LOCAL_DATE
        val today = LocalDate.now()
        val sessions = listOf(
            FocusSessionEntity(
                mode = SessionMode.FOCUS.name,
                plannedMinutes = 25,
                actualSeconds = 1500,
                completedAtEpochMs = 1L,
                dateKey = today.format(fmt)
            ),
            FocusSessionEntity(
                mode = SessionMode.CUSTOM.name,
                plannedMinutes = 30,
                actualSeconds = 1800,
                completedAtEpochMs = 2L,
                dateKey = today.minusDays(1).format(fmt)
            ),
            // Break session should not count toward focus streak
            FocusSessionEntity(
                mode = SessionMode.SHORT_BREAK.name,
                plannedMinutes = 5,
                actualSeconds = 300,
                completedAtEpochMs = 3L,
                dateKey = today.minusDays(2).format(fmt)
            )
        )

        val summary = repository.computeStreaks(sessions)
        assertEquals(2, summary.currentStreak)
        assertEquals(2, summary.longestStreak)
    }

    @Test
    fun dateUtils_formatsClocksAndDurations() {
        assertEquals("25:00", DateUtils.formatTimerClock(1500))
        assertEquals("00:05", DateUtils.formatTimerClock(5))
        assertEquals("1h 30m", DateUtils.formatDurationMinutes(90))
        assertEquals("45m", DateUtils.formatDurationMinutes(45))
    }
}
