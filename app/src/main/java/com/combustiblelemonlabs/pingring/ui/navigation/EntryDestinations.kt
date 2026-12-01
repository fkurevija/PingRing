package com.combustiblelemonlabs.pingring.ui.navigation

import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.combustiblelemonlabs.pingring.R
import com.combustiblelemonlabs.pingring.data.DiscoveryRepository
import com.combustiblelemonlabs.pingring.data.session.Event
import com.combustiblelemonlabs.pingring.data.session.InviteSecret
import com.combustiblelemonlabs.pingring.data.session.JoinProgress
import com.combustiblelemonlabs.pingring.data.session.SessionManager
import com.combustiblelemonlabs.pingring.data.session.SessionState
import com.combustiblelemonlabs.pingring.data.PendingJoinRequest
import com.combustiblelemonlabs.pingring.data.settings.AppearanceSettingsRepository
import com.combustiblelemonlabs.pingring.ui.screens.HomeScreen
import com.combustiblelemonlabs.pingring.ui.screens.HostSetupScreen
import com.combustiblelemonlabs.pingring.ui.screens.PingRingJoinScreen
import kotlinx.coroutines.flow.collect
import java.util.UUID

@Composable
internal fun HomeDestination(
    sessionState: SessionState,
    sessionManager: SessionManager,
    discoveryRepository: DiscoveryRepository,
    backStack: NavBackStack<NavKey>,
    reduceMotionEnabled: Boolean,
) {
    val currentEvent = sessionState.currentEvent
    if (currentEvent != null) {
        LaunchedEffect(currentEvent.id, sessionState.isHost) {
            val targetKey = if (sessionState.isHost) {
                HostSetupKey(currentEvent.id)
            } else {
                RadarKey(currentEvent.id)
            }
            if (backStack.lastOrNull() != targetKey) {
                backStack.resetTo(targetKey)
            }
        }
    }

    HomeScreen(
        reduceMotionEnabled = reduceMotionEnabled,
        onHost = {
            if (sessionManager.sessionState.value.currentEvent == null) {
                val eventCode = generateEventCode()
                sessionManager.hostEvent(
                    Event.create(
                        id = eventCode,
                        hostPeerId = sessionManager.peerId.value,
                        useUwb = discoveryRepository.isUwbSupported(),
                        inviteSecret = InviteSecret.generate(),
                    )
                )
                discoveryRepository.announcePingRingCreated()
                backStack.add(HostSetupKey(eventCode))
            }
        },
        onJoin = { backStack.add(PingRingJoinKey) },
        onSettings = { backStack.add(AppSettingsKey) }
    )
}

@Composable
internal fun HostSetupDestination(
    key: HostSetupKey,
    sessionState: SessionState,
    savedUsername: String,
    sessionManager: SessionManager,
    discoveryRepository: DiscoveryRepository,
    appearanceSettings: AppearanceSettingsRepository,
    backStack: NavBackStack<NavKey>,
    pendingJoinRequests: List<PendingJoinRequest>,
) {
    val event = sessionState.currentEvent
    if (event == null || event.id != key.eventCode || !sessionState.isHost) {
        LaunchedEffect(key) {
            if (backStack.lastOrNull() != HomeKey) {
                backStack.resetTo(HomeKey)
            }
        }
    } else {
        HostSetupScreen(
            eventCode = key.eventCode,
            inviteSecret = event.inviteSecret,
            savedUsername = savedUsername,
            discoveryRepository = discoveryRepository,
            existingMemberNames = sessionState.friends.map { it.name },
            onEndEvent = {
                discoveryRepository.announceEventClosure(event)
                discoveryRepository.stopDiscovery()
                sessionManager.endHostedEvent()
                backStack.resetTo(HomeKey)
            },
            onUsernameChange = { username ->
                discoveryRepository.updateLocalUsername(username)
                appearanceSettings.setUserName(username)
            },
            onView = {
                backStack.resetTo(RadarKey(key.eventCode))
            },
            onOpenSettings = {
                backStack.add(PingRingSettingsKey(key.eventCode))
            },
            pendingJoinRequests = pendingJoinRequests,
            onApproveJoinRequest = discoveryRepository::approveJoinRequest,
            onDenyJoinRequest = discoveryRepository::denyJoinRequest,
        )
    }
}

@Composable
internal fun JoinDestination(
    savedUsername: String,
    sessionState: SessionState,
    sessionManager: SessionManager,
    discoveryRepository: DiscoveryRepository,
    appearanceSettings: AppearanceSettingsRepository,
    backStack: NavBackStack<NavKey>,
    joinWaitTimeoutMillis: Long,
) {
    val context = LocalContext.current
    // Saved so rotation does not silently drop the "connecting" indicator; the
    // coroutine itself is owned by SessionManager, so it survives that rotation.
    var isConnecting by remember { mutableStateOf(false) }
    val joinProgress by sessionManager.joinProgress.collectAsState()

    fun cancelJoin() {
        sessionManager.cancelJoinWait()
        sessionManager.leaveEvent()
        isConnecting = false
    }

    LaunchedEffect(joinProgress?.eventId, joinProgress?.status) {
        val progress = joinProgress
        if (progress == null) {
            // A saved "connecting" flag with no process-scoped job is stale.
            if (isConnecting) isConnecting = false
            return@LaunchedEffect
        }
        when (progress.status) {
            JoinProgress.Status.CONNECTING -> isConnecting = true
            JoinProgress.Status.CONNECTED -> {
                isConnecting = false
                sessionManager.acknowledgeJoinResult()
                backStack.resetTo(RadarKey(progress.eventId))
            }
            JoinProgress.Status.FAILED -> {
                isConnecting = false
                sessionManager.acknowledgeJoinResult()
                Toast.makeText(
                    context,
                    context.getString(R.string.join_failed),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        discoveryRepository.eventClosed.collect {
            if (isConnecting) {
                cancelJoin()
                Toast.makeText(
                    context,
                    context.getString(R.string.join_failed),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    PingRingJoinScreen(
        savedUsername = savedUsername,
        existingMembers = sessionState.friends.map { it.name },
        isConnecting = isConnecting,
        onBack = {
            cancelJoin()
            backStack.resetTo(HomeKey)
        },
        onJoinEvent = { eventCode, username, inviteSecret ->
            if (!isConnecting) {
                isConnecting = true
                appearanceSettings.setUserName(username)
                sessionManager.setUserName(username)
                val event = Event.create(id = eventCode, inviteSecret = inviteSecret)
                if (sessionManager.joinEvent(event)) {
                    Log.i(
                        "PingRingJoin",
                        "Joining $eventCode, giving up after ${joinWaitTimeoutMillis}ms",
                    )
                    sessionManager.startJoinWait(eventCode, joinWaitTimeoutMillis)
                } else {
                    isConnecting = false
                }
            }
        }
    )
}

private fun generateEventCode(): String =
    UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
