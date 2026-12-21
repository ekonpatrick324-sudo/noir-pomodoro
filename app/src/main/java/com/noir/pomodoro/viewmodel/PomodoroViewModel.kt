package com.noir.pomodoro.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.noir.pomodoro.data.PersistedTimerState
import com.noir.pomodoro.data.PomodoroPhase
import com.noir.pomodoro.data.StatsRange
import com.noir.pomodoro.data.StudyDashboardData
import com.noir.pomodoro.data.StudyDatabaseHelper
import com.noir.pomodoro.data.StudySession
import com.noir.pomodoro.data.StudyStatsCalculator
import com.noir.pomodoro.data.TimerStateStore
import com.noir.pomodoro.timer.FeedbackHelper
import com.noir.pomodoro.timer.PomodoroEngine
import com.noir.pomodoro.ui.components.AppTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val timer: PersistedTimerState = PersistedTimerState(),
    val selectedTab: AppTab = AppTab.TIMER,
    val selectedRange: StatsRange = StatsRange.DAY,
    val keepScreenOn: Boolean = true,
    val soundEnabled: Boolean = true,
    val dashboard: StudyDashboardData = StudyStatsCalculator.compute(
        sessions = emptyList(),
        recentSessions = emptyList(),
        nowMs = System.currentTimeMillis()
    ),
    val nowMs: Long = System.currentTimeMillis()
) {
    val countdownText: String
        get() = PomodoroEngine.formatCountdown(timer.remainingMs)

    val progressFraction: Float
        get() {
            val total = timer.phase.durationMs.toFloat().coerceAtLeast(1f)
            return ((total - timer.remainingMs.toFloat()) / total).coerceIn(0f, 1f)
        }

    val isLiveWorkActive: Boolean
        get() = timer.isRunning && timer.phase == PomodoroPhase.WORK
}

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {
    private val db = StudyDatabaseHelper(application)
    private val stateStore = TimerStateStore(application)
    private val feedback = FeedbackHelper(application)

    private var cachedSessions: List<StudySession> = emptyList()
    private var cachedRecentSessions: List<StudySession> = emptyList()
    private var tickJob: Job? = null

    private val _uiState = MutableStateFlow(
        MainUiState(
            timer = stateStore.load(),
            keepScreenOn = stateStore.isKeepScreenOn(),
            soundEnabled = stateStore.isSoundEnabled(),
            nowMs = System.currentTimeMillis()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            reloadSessionsFromDisk()
            syncClock(notifyTransitions = false)
            if (_uiState.value.timer.isRunning) {
                startTickLoop()
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.value = _uiState.value.copy(selectedTab = tab)
        if (tab == AppTab.STATS) {
            refreshDashboardSnapshot()
        }
    }

    fun selectRange(range: StatsRange) {
        _uiState.value = _uiState.value.copy(selectedRange = range)
    }

    fun toggleKeepScreenOn() {
        val next = !_uiState.value.keepScreenOn
        stateStore.setKeepScreenOn(next)
        _uiState.value = _uiState.value.copy(keepScreenOn = next)
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        stateStore.setSoundEnabled(next)
        _uiState.value = _uiState.value.copy(soundEnabled = next)
    }

    fun toggleStartPause() {
        val now = System.currentTimeMillis()
        val current = _uiState.value.timer
        if (current.isRunning) {
            val result = PomodoroEngine.pause(current, now)
            stateStore.save(result.state)
            _uiState.value = _uiState.value.copy(timer = result.state, nowMs = now)
            stopTickLoop()
            handleSessionsAndTransitions(result.newSessions, result.transitions, now)
        } else {
            val started = PomodoroEngine.start(current, now)
            stateStore.save(started)
            _uiState.value = _uiState.value.copy(timer = started, nowMs = now)
            startTickLoop()
        }
        refreshDashboardSnapshot(now)
    }

    fun resetTimer() {
        val now = System.currentTimeMillis()
        stopTickLoop()
        val (fresh, partialSession) = PomodoroEngine.reset(_uiState.value.timer, now)
        stateStore.save(fresh)
        _uiState.value = _uiState.value.copy(timer = fresh, nowMs = now)
        if (partialSession != null) {
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    db.insertSession(partialSession)
                }
                reloadSessionsFromDisk(now)
            }
        } else {
            refreshDashboardSnapshot(now)
        }
    }

    fun skipPhase() {
        val now = System.currentTimeMillis()
        val (nextState, partialSession) = PomodoroEngine.skipPhase(_uiState.value.timer, now)
        stateStore.save(nextState)
        _uiState.value = _uiState.value.copy(timer = nextState, nowMs = now)
        if (partialSession != null) {
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    db.insertSession(partialSession)
                }
                reloadSessionsFromDisk(now)
            }
        } else {
            refreshDashboardSnapshot(now)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.clearAll()
            }
            reloadSessionsFromDisk()
        }
    }

    fun syncClock(notifyTransitions: Boolean = true) {
        val now = System.currentTimeMillis()
        val current = _uiState.value.timer
        if (!current.isRunning) {
            refreshDashboardSnapshot(now)
            return
        }

        val result = PomodoroEngine.advance(current, now)
        if (result.state != current) {
            stateStore.save(result.state)
            _uiState.value = _uiState.value.copy(timer = result.state, nowMs = now)
        }
        if (result.newSessions.isNotEmpty() || result.transitions.isNotEmpty()) {
            handleSessionsAndTransitions(
                result.newSessions,
                if (notifyTransitions) result.transitions else emptyList(),
                now
            )
        } else {
            refreshDashboardSnapshot(now)
        }

        if (result.state.isRunning && tickJob?.isActive != true) {
            startTickLoop()
        }
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                delay(200L)
                val now = System.currentTimeMillis()
                val current = _uiState.value.timer
                if (!current.isRunning) break

                val result = PomodoroEngine.advance(current, now)
                if (result.newSessions.isNotEmpty() || result.transitions.isNotEmpty()) {
                    stateStore.save(result.state)
                    _uiState.value = _uiState.value.copy(timer = result.state, nowMs = now)
                    handleSessionsAndTransitions(result.newSessions, result.transitions, now)
                } else {
                    val liveSeconds = PomodoroEngine.liveWorkElapsedSeconds(result.state, now)
                    val previousLive = PomodoroEngine.liveWorkElapsedSeconds(current, _uiState.value.nowMs)
                    val updatedDashboard = if (liveSeconds != previousLive) {
                        StudyStatsCalculator.compute(
                            sessions = cachedSessions,
                            recentSessions = cachedRecentSessions,
                            nowMs = now,
                            liveWorkSeconds = liveSeconds
                        )
                    } else {
                        _uiState.value.dashboard
                    }
                    _uiState.value = _uiState.value.copy(
                        timer = result.state,
                        nowMs = now,
                        dashboard = updatedDashboard
                    )
                }
            }
        }
    }

    private fun stopTickLoop() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun handleSessionsAndTransitions(
        newSessions: List<StudySession>,
        transitions: List<com.noir.pomodoro.timer.PhaseTransition>,
        nowMs: Long
    ) {
        if (transitions.isNotEmpty()) {
            // Play only the most recent transition alert to avoid stacking chimes after long sleep
            feedback.notifyPhaseTransition(transitions.last(), _uiState.value.soundEnabled)
        }
        if (newSessions.isNotEmpty()) {
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    newSessions.forEach { db.insertSession(it) }
                }
                reloadSessionsFromDisk(nowMs)
            }
        } else {
            refreshDashboardSnapshot(nowMs)
        }
    }

    private suspend fun reloadSessionsFromDisk(nowMs: Long = System.currentTimeMillis()) {
        val earliest = StudyStatsCalculator.earliestQueryStartMs(nowMs)
        val (sessions, recent) = withContext(Dispatchers.IO) {
            db.getAllSessionsSince(earliest) to db.getRecentSessions(limit = 30)
        }
        cachedSessions = sessions
        cachedRecentSessions = recent
        refreshDashboardSnapshot(nowMs)
    }

    private fun refreshDashboardSnapshot(nowMs: Long = System.currentTimeMillis()) {
        val liveWork = PomodoroEngine.liveWorkElapsedSeconds(_uiState.value.timer, nowMs)
        val computed = StudyStatsCalculator.compute(
            sessions = cachedSessions,
            recentSessions = cachedRecentSessions,
            nowMs = nowMs,
            liveWorkSeconds = liveWork
        )
        _uiState.value = _uiState.value.copy(dashboard = computed, nowMs = nowMs)
    }

    override fun onCleared() {
        stopTickLoop()
        db.close()
        super.onCleared()
    }
}
