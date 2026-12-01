package com.combustiblelemonlabs.pingring.data.session

/**
 * The minimum needed to tell the user which ring was lost when the process or
 * the foreground service was killed. Chat history and peer state are deliberately
 * NOT persisted: they are only meaningful while a transport link is live.
 */
data class SessionSnapshot(
    val eventId: String,
    val eventName: String,
    val isHost: Boolean,
    val expiryTimestamp: Long,
    val inviteSecret: String?,
    val hostPeerId: String?,
    val userName: String,
    val peerId: String,
)

interface SessionSnapshotStore {
    fun save(snapshot: SessionSnapshot)
    fun load(): SessionSnapshot?
    fun clear()
}

object SessionSnapshotCodec {
    private const val EVENT_ID = "event_id"
    private const val EVENT_NAME = "event_name"
    private const val IS_HOST = "is_host"
    private const val EXPIRY = "expiry_timestamp"
    private const val INVITE_SECRET = "invite_secret"
    private const val HOST_PEER_ID = "host_peer_id"
    private const val USER_NAME = "user_name"
    private const val PEER_ID = "peer_id"

    fun encode(snapshot: SessionSnapshot): Map<String, Any?> = mapOf(
        EVENT_ID to snapshot.eventId,
        EVENT_NAME to snapshot.eventName,
        IS_HOST to snapshot.isHost,
        EXPIRY to snapshot.expiryTimestamp,
        INVITE_SECRET to snapshot.inviteSecret,
        HOST_PEER_ID to snapshot.hostPeerId,
        USER_NAME to snapshot.userName,
        PEER_ID to snapshot.peerId,
    )

    /** A missing or corrupt field means "no trustworthy snapshot", never a partial ring. */
    fun decode(values: Map<String, Any?>): SessionSnapshot? = SessionSnapshot(
        eventId = values[EVENT_ID] as? String ?: return null,
        eventName = values[EVENT_NAME] as? String ?: return null,
        isHost = values[IS_HOST] as? Boolean ?: return null,
        expiryTimestamp = (values[EXPIRY] as? Number)?.toLong() ?: return null,
        inviteSecret = values[INVITE_SECRET] as? String,
        hostPeerId = values[HOST_PEER_ID] as? String,
        userName = values[USER_NAME] as? String ?: "",
        peerId = values[PEER_ID] as? String ?: return null,
    )
}
