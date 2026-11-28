package com.streetdom.frontend.domain.manager

import com.streetdom.frontend.domain.model.GpsPosition
import com.streetdom.frontend.domain.model.GpsSignalQuality
import com.streetdom.frontend.domain.result.SendMovementsResult
import com.streetdom.frontend.domain.useCase.GameUseCase
import com.streetdom.frontend.domain.useCase.LocationUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeSource

class GpsTrackerManager(
    private val locationUseCase: LocationUseCase,
    private val gameUseCase: GameUseCase,
) {
    companion object {
        const val MAX_GAMEPLAY_ACCURACY_METERS = 15.0
        const val WEAK_ACCURACY_THRESHOLD = 10.0
        private const val MAX_BATCH_SIZE = 50
        private const val MAX_BUFFER_CAPACITY = 200
        private const val MAX_TRACE_GAP_METERS = 30.0
        private val MAX_TRACE_GAP = 4.seconds
        private val SEND_INTERVAL = 5.seconds
        private val LOST_SIGNAL_DELAY = 10.seconds
        private val SEND_TIMEOUT = 10.seconds
    }

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val lifecycleMutex = Mutex()
    private var trackerJob: Job? = null
    private var stopRequest: CompletableDeferred<Unit>? = null

    private val _isTracking = MutableStateFlow(false)
    val isTracking: StateFlow<Boolean> = _isTracking.asStateFlow()

    private val _currentLocation = MutableStateFlow<GpsPosition?>(null)
    val currentLocation: StateFlow<GpsPosition?> = _currentLocation.asStateFlow()

    private val _lastRejectedLocation = MutableStateFlow<GpsPosition?>(null)
    val lastRejectedLocation: StateFlow<GpsPosition?> = _lastRejectedLocation.asStateFlow()

    private val _signalQuality = MutableStateFlow(GpsSignalQuality.GOOD)
    val signalQuality: StateFlow<GpsSignalQuality> = _signalQuality.asStateFlow()

    fun toggleTracking() {
        scope.launch {
            lifecycleMutex.withLock {
                if (trackerJob?.isActive == true) {
                    stopSession()
                } else {
                    startSession()
                }
            }
        }
    }

    private fun startSession() {
        val gameId = gameUseCase.currentGame.value?.gameId?.takeIf { it.isNotBlank() } ?: return
        val stop = CompletableDeferred<Unit>()
        stopRequest = stop
        _signalQuality.value = GpsSignalQuality.GOOD
        _lastRejectedLocation.value = null
        _isTracking.value = true
        trackerJob = scope.launch {
            try {
                track(gameId, stop)
            } finally {
                _isTracking.value = false
            }
        }
    }

    private suspend fun stopSession() {
        stopRequest?.complete(Unit)
        trackerJob?.join()
        trackerJob = null
        stopRequest = null
    }

    private suspend fun track(gameId: String, stop: CompletableDeferred<Unit>) = coroutineScope {
        val buffer = TraceBuffer()
        val capture = launch {
            locationUseCase.locationUpdates()
                .catch {
                    _signalQuality.value = GpsSignalQuality.LOST
                    stop.complete(Unit)
                }
                .collect { position ->
                    _currentLocation.value = position
                    val accuracy = position.accuracyMeters
                    val time = position.recordedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
                    if (accuracy == null || !accuracy.isFinite() || accuracy <= 0 ||
                        accuracy > MAX_GAMEPLAY_ACCURACY_METERS || time == null
                    ) {
                        _lastRejectedLocation.value = position
                        buffer.breakTrace()
                    } else if (buffer.add(position, time)) {
                        _signalQuality.value = if (accuracy > WEAK_ACCURACY_THRESHOLD) {
                            GpsSignalQuality.WEAK
                        } else {
                            GpsSignalQuality.GOOD
                        }
                    }
                }
        }
        val sender = launch {
            var nextSend = TimeSource.Monotonic.markNow() + SEND_INTERVAL
            while (withTimeoutOrNull(-nextSend.elapsedNow()) { stop.await() } == null && !stop.isCompleted) {
                nextSend = TimeSource.Monotonic.markNow() + SEND_INTERVAL
                sendSnapshot(gameId, buffer.takeBatches())
            }
        }
        val signalMonitor = launch {
            while (!stop.isCompleted) {
                delay(1.seconds)
                if (buffer.isSignalLost()) {
                    _signalQuality.value = GpsSignalQuality.LOST
                }
            }
        }
        val gameMonitor = launch {
            gameUseCase.currentGame.first { it?.gameId != gameId }
            stop.complete(Unit)
        }

        stop.await()
        gameMonitor.cancelAndJoin()
        capture.cancelAndJoin()
        signalMonitor.cancelAndJoin()
        sender.join()
        withTimeoutOrNull(SEND_TIMEOUT) {
            sendSnapshot(gameId, buffer.takeBatches())
        }
    }

    private suspend fun sendSnapshot(gameId: String, batches: List<List<GpsPosition>>) {
        for (batch in batches) {
            if (gameUseCase.currentGame.value?.gameId != gameId) return

            val result = withTimeoutOrNull(SEND_TIMEOUT) {
                gameUseCase.sendMovements(gameId, batch)
            }

            if (result == SendMovementsResult.NoGameIdAvailable) return
            if (result == null || result == SendMovementsResult.NetworkError ||
                result == SendMovementsResult.ServerError
            ) {
                delay(1.seconds)
                if (gameUseCase.currentGame.value?.gameId != gameId) return
                withTimeoutOrNull(SEND_TIMEOUT) { gameUseCase.sendMovements(gameId, batch) }
            }
        }
    }

    private class TraceBuffer {
        private val mutex = Mutex()
        private val traces = ArrayDeque<MutableList<GpsPosition>>()
        private var currentTrace: MutableList<GpsPosition>? = null
        private var lastPosition: GpsPosition? = null
        private var lastTime: Instant? = null
        private var lastGoodSignal = TimeSource.Monotonic.markNow()

        suspend fun add(position: GpsPosition, time: Instant): Boolean = mutex.withLock {
            val previousTime = lastTime
            if (previousTime != null && time <= previousTime) return@withLock false

            val previous = lastPosition
            val continuous = previous != null && previousTime != null &&
                time - previousTime <= MAX_TRACE_GAP && distanceMeters(previous, position) <= MAX_TRACE_GAP_METERS

            if (!continuous) currentTrace = null
            val trace = currentTrace ?: mutableListOf<GpsPosition>().also {
                if (continuous) it.add(previous)
                traces.addLast(it)
                currentTrace = it
            }
            trace.add(position)
            lastPosition = position
            lastTime = time
            lastGoodSignal = TimeSource.Monotonic.markNow()

            var excess = traces.sumOf { it.size } - MAX_BUFFER_CAPACITY
            while (excess > 0) {
                val oldest = traces.first()
                val count = minOf(excess, oldest.size)
                oldest.subList(0, count).clear()
                if (oldest.isEmpty()) traces.removeFirst()
                excess -= count
            }
            true
        }

        suspend fun breakTrace() = mutex.withLock {
            lastPosition = null
            currentTrace = null
        }

        suspend fun isSignalLost(): Boolean = mutex.withLock {
            lastGoodSignal.elapsedNow() >= LOST_SIGNAL_DELAY
        }

        suspend fun takeBatches(): List<List<GpsPosition>> {
            val snapshot = mutex.withLock {
                val drained = traces.toList()
                traces.clear()
                currentTrace = null
                drained
            }
            return snapshot.flatMap { trace ->
                (0 until trace.lastIndex step (MAX_BATCH_SIZE - 1)).map { start ->
                    trace.subList(start, minOf(start + MAX_BATCH_SIZE, trace.size)).toList()
                }
            }
        }

        private fun distanceMeters(a: GpsPosition, b: GpsPosition): Double {
            val latitudeDelta = (b.latitude - a.latitude) * PI / 180
            val longitudeDelta = (b.longitude - a.longitude) * PI / 180
            val distance = sin(latitudeDelta / 2) * sin(latitudeDelta / 2) +
                cos(a.latitude * PI / 180) * cos(b.latitude * PI / 180) *
                sin(longitudeDelta / 2) * sin(longitudeDelta / 2)
            return 2 * 6_371_000 * asin(sqrt(distance.coerceIn(0.0, 1.0)))
        }
    }
}
