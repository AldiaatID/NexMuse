package com.museai.container

import java.util.Locale

internal data class PeerRequest(val handle: String, val question: String)

private val PEER_REQUEST = Regex("""^@([a-zA-Z0-9_-]{1,40}):[ \t]+([^\r\n]{1,600})$""")

internal fun parsePeerRequest(reply: String): PeerRequest? {
    val match = PEER_REQUEST.matchEntire(reply.lineSequence().first().trim()) ?: return null
    val question = match.groupValues[2].trim()
    if (question.isEmpty()) return null
    return PeerRequest(match.groupValues[1].lowercase(Locale.ROOT), question)
}
