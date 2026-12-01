package com.combustiblelemonlabs.pingring.data.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionSnapshotCodecTest {
    @Test
    fun `a persisted snapshot round-trips with its optional secret`() {
        val snapshot = SessionSnapshot(
            eventId = "E1",
            eventName = "PingRing E1",
            isHost = true,
            expiryTimestamp = 1234L,
            inviteSecret = "secret",
            hostPeerId = "host",
            userName = "Ana",
            peerId = "abcd1234",
        )

        val decoded = SessionSnapshotCodec.decode(SessionSnapshotCodec.encode(snapshot))

        assertEquals(snapshot, decoded)
    }

    @Test
    fun `a snapshot with no invite secret round-trips as null`() {
        val snapshot = SessionSnapshot("E2", "PingRing E2", false, 42L, null, null, "", "peer")

        assertEquals(snapshot, SessionSnapshotCodec.decode(SessionSnapshotCodec.encode(snapshot)))
    }

    @Test
    fun `a partial or corrupt snapshot is rejected instead of resurrecting a ring`() {
        assertNull(SessionSnapshotCodec.decode(emptyMap()))
        assertNull(SessionSnapshotCodec.decode(mapOf("event_id" to "E1")))
        assertNull(SessionSnapshotCodec.decode(
            SessionSnapshotCodec.encode(SessionSnapshot("E1", "n", false, 1L, null, null, "", "p")) +
                ("is_host" to "not a boolean")
        ))
    }
}
