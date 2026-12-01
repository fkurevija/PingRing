package com.combustiblelemonlabs.pingring.data.session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import com.combustiblelemonlabs.pingring.data.DiscoveryRepository

/** Join progress lives in the session, not in a composable, so rotation cannot lose it. */
data class JoinProgress(
    val eventId: String,
    val status: Status,
) {
    enum class Status { CONNECTING, CONNECTED, FAILED }
}

class SessionManager(
    context: android.content.Context? = null,
    private val coordinationRepository: EventCoordinationRepository = InMemoryEventCoordinationRepository(),
    private val snapshotStore: SessionSnapshotStore? = null,
) {
    val sessionState: StateFlow<SessionState> = coordinationRepository.sessionState
    val syncStatus: StateFlow<CoordinationSyncStatus> = coordinationRepository.syncStatus

    private val _peerId = MutableStateFlow(generatePeerId())
    val peerId: StateFlow<String> = _peerId.asStateFlow()

    private val _endedBySystem = MutableStateFlow<SessionSnapshot?>(null)
    /** Set when the OS killed the service/process: the ring is over, not merely disconnected. */
    val endedBySystem: StateFlow<SessionSnapshot?> = _endedBySystem.asStateFlow()

    private val _joinProgress = MutableStateFlow<JoinProgress?>(null)
    val joinProgress: StateFlow<JoinProgress?> = _joinProgress.asStateFlow()
    private var joinJob: Job? = null
    private val joinScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun setUserName(name: String) {
        coordinationRepository.setUserName(name)
    }

    fun renameMemberHistory(peerId: String, name: String) {
        coordinationRepository.renameMemberHistory(peerId, name)
    }

    fun joinEvent(event: Event): Boolean {
        val activeEvent = sessionState.value.currentEvent
        if (activeEvent != null && activeEvent.id != event.id) {
            return false
        }
        coordinationRepository.markSyncing()
        coordinationRepository.joinEvent(event, peerId.value)
        saveSnapshot(event, isHost = false)
        // In a real app, this would trigger Bluetooth advertising/scanning
        return true
    }

    fun hostEvent(event: Event) {
        check(sessionState.value.currentEvent == null) {
            "Leave the active PingRing before hosting another one."
        }
        coordinationRepository.markSyncing()
        coordinationRepository.hostEvent(event, peerId.value)
        saveSnapshot(event, isHost = true)
        // Hosting currently uses the same local BLE mesh as joining.
    }

    /** Only a timeout is a failed wait; caller cancellation must propagate. */
    suspend fun awaitConnectedPeer(timeoutMillis: Long): Boolean =
        withTimeoutOrNull(timeoutMillis) {
            sessionState.first { it.friends.isNotEmpty() }
        } != null || sessionState.value.friends.isNotEmpty()

    fun updateEvent(event: Event) {
        coordinationRepository.updateEvent(event)
        if (sessionState.value.currentEvent?.id == event.id) {
            saveSnapshot(event, isHost = sessionState.value.isHost)
        }
    }

    /**
     * Starts the process-scoped join wait. The composable observes [joinProgress]
     * instead of owning the coroutine, so a rotation cannot cancel the wait or
     * leave the screen stuck on "connecting" with no job behind it.
     */
    internal fun startJoinWait(
        eventId: String,
        timeoutMillis: Long,
        scope: CoroutineScope = joinScope,
    ) {
        joinJob?.cancel()
        _joinProgress.value = JoinProgress(eventId, JoinProgress.Status.CONNECTING)
        joinJob = scope.launch {
            val connected = awaitConnectedPeer(timeoutMillis)
            _joinProgress.value = JoinProgress(
                eventId,
                if (connected) JoinProgress.Status.CONNECTED else JoinProgress.Status.FAILED,
            )
        }
    }

    fun cancelJoinWait() {
        joinJob?.cancel()
        joinJob = null
        _joinProgress.value = null
    }

    fun acknowledgeJoinResult() {
        if (_joinProgress.value?.status != JoinProgress.Status.CONNECTING) _joinProgress.value = null
    }

    /** Turns a persisted snapshot into an explicit, user-visible end state. */
    fun markEndedBySystem() {
        val snapshot = snapshotStore?.load() ?: return
        snapshotStore.clear()
        _endedBySystem.value = snapshot
        cancelJoinWait()
        leaveEvent()
    }

    fun acknowledgeSystemEnd() {
        _endedBySystem.value = null
    }

    private fun saveSnapshot(event: Event, isHost: Boolean) {
        snapshotStore?.save(
            SessionSnapshot(
                eventId = event.id,
                eventName = event.name,
                isHost = isHost,
                expiryTimestamp = event.expiryTimestamp,
                inviteSecret = event.inviteSecret,
                hostPeerId = event.hostPeerId,
                userName = sessionState.value.userName,
                peerId = peerId.value,
            )
        )
    }

    fun receiveLocalChatMessage(message: ChatMessage) {
        coordinationRepository.receiveChatMessage(message)
    }

    fun receiveChatHistory(messages: List<ChatMessage>) {
        coordinationRepository.receiveChatHistory(messages)
    }

    fun leaveEvent() {
        coordinationRepository.leaveEvent(peerId.value)
        snapshotStore?.clear()
        _peerId.value = generatePeerId() // Rotate peer ID for privacy
    }

    fun endHostedEvent() {
        check(sessionState.value.isHost) { "Only the host can end a PingRing." }
        leaveEvent()
    }

    fun endEventFromHost() {
        leaveEvent()
    }

    fun updateFriends(newFriends: List<Friend>) {
        coordinationRepository.updateMembers(newFriends)
    }

    private fun generatePeerId(): String {
        return UUID.randomUUID().toString().substring(0, 8)
    }

    fun cleanupExpiredSessions() {
        val now = System.currentTimeMillis()
        sessionState.value.currentEvent?.let { event ->
            if (event.expiryTimestamp < now) {
                leaveEvent()
            }
        }
    }

    fun refreshCoordination() {
        // Coordination is now handled P2P via Nearby Connections in DiscoveryRepository
    }
}
