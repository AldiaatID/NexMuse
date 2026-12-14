package com.museai.container

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PeerRequestTest {
    @Test
    fun explicitPeerRequestCanBeRouted() {
        assertEquals(PeerRequest("muse-2", "Apa pendapatmu?"),
            parsePeerRequest("@Muse-2: Apa pendapatmu?\nTerima kasih."))
    }

    @Test
    fun quotedOrIncidentalMentionDoesNotTriggerAnotherTurn() {
        assertNull(parsePeerRequest("> @muse2: Halo"))
        assertNull(parsePeerRequest("Saya setuju dengan @muse2"))
        assertNull(parsePeerRequest("Balasan awal\n@muse2: Halo"))
        assertNull(parsePeerRequest("@muse2: "))
        assertNull(parsePeerRequest("@muse2: ${"x".repeat(601)}"))
    }
}
