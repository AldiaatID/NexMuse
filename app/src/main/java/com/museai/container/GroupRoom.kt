package com.museai.container

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.museai.container.ui.MuseAccount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.Locale

internal data class RoomMember(
    val account: MuseAccount,
    val mention: String,
    val hasSavedCookie: Boolean
)

internal class GroupRoom(
    private val scope: CoroutineScope,
    private val spaceClient: CloudflareSpaceClient,
    private val webBridge: SpaceWebViewBridge
) {
    var config by mutableStateOf(spaceClient.loadConfig())
        private set
    var members by mutableStateOf<List<RoomMember>>(emptyList())
        private set
    var messages by mutableStateOf<List<SpaceMessage>>(emptyList())
        private set
    var draft by mutableStateOf("")
    var selectedIds by mutableStateOf<Set<String>>(emptySet())
    var replyingTo by mutableStateOf<SpaceMessage?>(null)
        private set

    var isTestingConnection by mutableStateOf(false)
        private set
    var connectionStatus by mutableStateOf<String?>(null)
        private set
    var isConnected by mutableStateOf(false)
        private set
    var isLoadingMessages by mutableStateOf(false)
        private set
    var isSending by mutableStateOf(false)
        private set
    var dispatchStatus by mutableStateOf<String?>(null)
        private set
    var activeDispatchAccountIds by mutableStateOf<Set<String>>(emptySet())
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    private data class AccountRetry(
        val messageId: Long,
        val text: String,
        val quote: SpaceMessage?,
        val history: List<SpaceMessage>
    )

    private var accountRetries by mutableStateOf<Map<String, AccountRetry>>(emptyMap())
    val retryMembers: List<RoomMember>
        get() = members.filter { it.account.id in accountRetries }
    val canRetryNow: Boolean
        get() = !isSending && !retrying && dispatchStatus == null && activeDispatchAccountIds.isEmpty()
    private var retrying by mutableStateOf(false)

    data class LiveReply(val member: RoomMember, val generating: Boolean, val text: String)

    var liveReplies by mutableStateOf<Map<String, LiveReply>>(emptyMap())
        private set
    var runningAccountIds by mutableStateOf<Set<String>>(emptySet())
        private set

    private var pollingJob: Job? = null
    private var connectionJob: Job? = null
    private var dispatchJob: Job? = null
    private var roomGeneration = 0
    private var lastMessageId: Long = 0L

    fun isDispatchingAccount(accountId: String): Boolean = accountId in activeDispatchAccountIds

    fun syncAccounts(accounts: List<MuseAccount>, cookieAccountIds: Set<String>) {
        val roster = buildRoomMembers(accounts, cookieAccountIds)
        members = roster
        val validIds = roster.map { it.account.id }.toSet()
        selectedIds = selectedIds.intersect(validIds)
        accountRetries = accountRetries.filterKeys { it in validIds }
    }

    fun updateConfig(newConfig: SpaceConfig, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        if (isSending) return
        cancelDispatch()
        stopPolling()
        connectionJob?.cancel()
        roomGeneration++
        accountRetries = emptyMap()
        isLoadingMessages = false
        val saved = spaceClient.saveConfig(newConfig)
        config = saved
        messages = emptyList()
        lastMessageId = 0L
        errorMessage = null
        if (!saved.isConfigured) {
            isConnected = false
            connectionStatus = "URL Cloudflare Worker belum diisi"
            onResult(false, connectionStatus!!)
            return
        }
        isTestingConnection = true
        connectionStatus = "Menguji koneksi Space..."
        connectionJob = scope.launch {
            val res = spaceClient.testHealth(saved)
            isTestingConnection = false
            res.onSuccess { okMsg ->
                isConnected = true
                connectionStatus = okMsg
                startPolling()
                onResult(true, okMsg)
            }.onFailure { err ->
                isConnected = false
                val msg = err.localizedMessage ?: "Gagal terhubung ke Cloudflare Space"
                connectionStatus = msg
                onResult(false, msg)
            }
        }
    }

    fun createNewPrivateRoom(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val fresh = spaceClient.createFreshPrivateConfig(config)
        updateConfig(fresh, onResult)
    }

    fun startPolling() {
        if (!config.isConfigured) return
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            fetchIncremental(initial = messages.isEmpty())
            while (isActive && !config.isLocal) {
                delay(2500L)
                fetchIncremental(initial = false)
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun cancelDispatch() {
        dispatchJob?.cancel()
    }

    fun refreshNow() {
        stopPolling()
        lastMessageId = 0L
        if (config.isLocal && messages.isNotEmpty()) return
        startPolling()
    }

    private suspend fun fetchIncremental(initial: Boolean) {
        val activeConfig = config
        val generation = roomGeneration
        if (initial) isLoadingMessages = true
        try {
            val result = spaceClient.fetchMessages(activeConfig, if (initial) 0L else lastMessageId)
            if (generation != roomGeneration) return
            result.onSuccess { fetched ->
                isConnected = true
                lastMessageId = maxOf(lastMessageId, fetched.maxOfOrNull { it.id } ?: 0L)
                if (fetched.isNotEmpty()) {
                    messages = (messages + fetched).distinctBy { it.id }.sortedBy { it.id }.takeLast(200)
                }
            }.onFailure { error ->
                isConnected = false
                if (initial) errorMessage = error.localizedMessage ?: "Gagal memuat riwayat grup."
            }
        } finally {
            if (initial && generation == roomGeneration) isLoadingMessages = false
        }
    }

    fun toggleMember(accountId: String) {
        selectedIds = if (accountId in selectedIds) {
            selectedIds - accountId
        } else {
            selectedIds + accountId
        }
    }

    fun insertMention(member: RoomMember) {
        selectedIds = selectedIds + member.account.id
        val current = draft
        draft = if (ACTIVE_MENTION_QUERY.containsMatchIn(current)) {
            ACTIVE_MENTION_QUERY.replace(current) { match ->
                val leadingSpace = match.groupValues[1]
                "$leadingSpace@${member.mention} "
            }
        } else {
            val sep = if (current.isEmpty() || current.endsWith(" ")) "" else " "
            "$current$sep@${member.mention} "
        }
    }

    fun removeSelectedMember(member: RoomMember) {
        selectedIds = selectedIds - member.account.id
        val tokenRegex = Regex("(?i)(?:^|\\s)@${Regex.escape(member.mention)}(?=\\s|$)")
        draft = tokenRegex.replace(draft, " ").replace(Regex("\\s{2,}"), " ").trimStart()
    }

    fun activeMentionQuery(): String? {
        val match = ACTIVE_MENTION_QUERY.find(draft) ?: return null
        return match.groupValues[2]
    }

    fun dismissMentionQuery() {
        draft = ACTIVE_MENTION_QUERY.replace(draft, "").trimEnd()
    }

    fun resolvedSelectedMembers(): List<RoomMember> {
        val typedMentions = ROOM_MENTION.findAll(draft)
            .map { it.groupValues[1].lowercase(Locale.ROOT) }
            .toSet()
        return members.filter { it.account.id in selectedIds || it.mention in typedMentions }
    }

    fun agentPromptFor(member: RoomMember): String =
        spaceClient.buildAgentInstructionPrompt(config, member)

    fun startReplyTo(message: SpaceMessage): RoomMember? {
        replyingTo = message
        val matched = findMemberForMessage(message)
        if (matched != null) {
            selectedIds = selectedIds + matched.account.id
        }
        return matched
    }

    fun tagMemberOnlyFromMessage(message: SpaceMessage): RoomMember? {
        // Swipe right: tag account only without quoting the message
        replyingTo = null
        val matched = findMemberForMessage(message)
        if (matched != null) {
            selectedIds = selectedIds + matched.account.id
            if (!draft.contains("@${matched.mention}", ignoreCase = true)) {
                val sep = if (draft.isEmpty() || draft.endsWith(" ")) "" else " "
                draft = "$draft$sep@${matched.mention} "
            }
            return matched
        }
        if (activeMentionQuery() == null) {
            val sep = if (draft.isEmpty() || draft.endsWith(" ")) "" else " "
            draft = "$draft$sep@"
        }
        return null
    }

    private fun findMemberForMessage(message: SpaceMessage): RoomMember? {
        if (message.role == "agent") {
            return members.firstOrNull {
                it.account.label.equals(message.sender, ignoreCase = true) ||
                    it.mention.equals(message.sender, ignoreCase = true)
            }
        }
        val firstMention = message.mentions.firstOrNull()
        if (!firstMention.isNullOrBlank()) {
            return members.firstOrNull { it.mention.equals(firstMention, ignoreCase = true) }
        }
        return null
    }

    fun deleteMessage(message: SpaceMessage) {
        if (!config.isConfigured) return
        if (replyingTo?.id == message.id) {
            replyingTo = null
        }
        val activeConfig = config
        val generation = roomGeneration
        scope.launch {
            stopPolling()
            spaceClient.deleteMessage(activeConfig, message.id).onSuccess {
                if (generation == roomGeneration) {
                    messages = messages.filterNot { it.id == message.id }
                    accountRetries = accountRetries.filterValues { it.messageId != message.id }
                }
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Gagal menghapus pesan"
            }
            if (generation == roomGeneration && !activeConfig.isLocal) startPolling()
        }
    }

    fun resendMessageToAgents(message: SpaceMessage) {
        if (!config.isConfigured || isSending || dispatchJob?.isCompleted == false) return
        val mentionedMembers = if (message.mentions.isNotEmpty()) {
            val lowerSet = message.mentions.map { it.lowercase(Locale.ROOT) }.toSet()
            members.filter { it.mention.lowercase(Locale.ROOT) in lowerSet }
        } else {
            val typed = ROOM_MENTION.findAll(message.text)
                .map { it.groupValues[1].lowercase(Locale.ROOT) }
                .toSet()
            members.filter { it.mention.lowercase(Locale.ROOT) in typed }
        }
        val targets = mentionedMembers.ifEmpty {
            members.filter { it.hasSavedCookie }
        }
        if (targets.isEmpty()) return
        errorMessage = null
        accountRetries = emptyMap()
        launchParallelAgentRelay(
            sourceMessageId = message.id,
            activeConfig = config,
            targets = targets,
            roster = members,
            latestUserText = message.text,
            replyTo = null
        )
    }

    fun retryAccount(accountId: String) {
        if (!config.isConfigured || !canRetryNow || retrying || dispatchJob?.isCompleted == false) return
        val request = accountRetries[accountId] ?: return
        val member = members.firstOrNull { it.account.id == accountId && it.hasSavedCookie } ?: return
        if (messages.none { it.id == request.messageId }) {
            accountRetries = accountRetries - accountId
            return
        }
        accountRetries = accountRetries - accountId
        errorMessage = null
        retrying = true
        launchParallelAgentRelay(
            sourceMessageId = request.messageId,
            activeConfig = config,
            targets = listOf(member),
            roster = members,
            latestUserText = request.text,
            replyTo = request.quote,
            history = request.history,
            singleAccountRetry = true
        )
    }

    fun clearReplyTarget() {
        replyingTo = null
    }

    fun clearHistory() {
        if (!config.isConfigured || isSending) return
        isSending = true
        val activeConfig = config
        val generation = ++roomGeneration
        accountRetries = emptyMap()
        stopPolling()
        val pending = dispatchJob
        cancelDispatch()
        replyingTo = null
        scope.launch {
            pending?.join()
            try {
                spaceClient.clearRoom(activeConfig).onSuccess {
                    if (generation == roomGeneration) {
                        messages = emptyList()
                        lastMessageId = 0L
                        errorMessage = null
                    }
                }.onFailure { err ->
                    errorMessage = err.localizedMessage ?: "Gagal membersihkan grup."
                }
            } finally {
                isSending = false
                if (generation == roomGeneration) startPolling()
            }
        }
    }

    fun invalidate(accountId: String) {
        if (accountId in activeDispatchAccountIds) cancelDispatch()
        members = members.filterNot { it.account.id == accountId }
        selectedIds = selectedIds - accountId
    }

    fun send(): String? {
        if (!config.isConfigured) return "Periksa alamat HTTPS pada pengaturan grup."
        if (isSending || dispatchJob?.isCompleted == false) return "Tunggu giliran grup selesai atau tekan Batal."

        val rawInput = draft.trim()
        if (rawInput.isEmpty()) return "Tulis pesan terlebih dahulu."

        val typedHandles = ROOM_MENTION.findAll(rawInput).map { it.groupValues[1].lowercase(Locale.ROOT) }.toSet()
        val unknown = typedHandles - members.map { it.mention }.toSet()
        if (unknown.isNotEmpty()) return "Akun tidak ditemukan: ${unknown.joinToString { "@$it" }}."
        val explicitRecipients = resolvedSelectedMembers()
        val dispatchTargets = if (explicitRecipients.isNotEmpty()) {
            explicitRecipients
        } else {
            members.filter { it.hasSavedCookie }
        }

        if (dispatchTargets.isEmpty()) return "Login ke satu atau beberapa akun Muse dahulu."
        if (dispatchTargets.none { it.hasSavedCookie }) return "Akun yang dipilih perlu login kembali."

        val replyTarget = replyingTo
        val mentionHandles = dispatchTargets.map { it.mention }
        val bodyText = buildString {
            val missingPrefix = explicitRecipients
                .filter { member -> member.mention !in typedHandles }
                .joinToString(" ") { "@${it.mention}" }
            if (missingPrefix.isNotEmpty()) {
                append(missingPrefix)
                append(" ")
            }
            append(rawInput)
        }
        val formattedText = if (replyTarget != null) {
            val snippet = replyTarget.text.replace('\n', ' ').trim().take(90)
            "↩ ${replyTarget.sender}: \"$snippet\"\n$bodyText"
        } else {
            bodyText
        }

        isSending = true
        errorMessage = null
        draft = ""
        selectedIds = emptySet()
        replyingTo = null

        val activeConfig = config
        val previousSelection = explicitRecipients.map { it.account.id }.toSet()
        val currentRoster = members

        scope.launch {
            val res = spaceClient.postMessage(
                config = activeConfig,
                sender = activeConfig.displayName,
                text = formattedText,
                mentions = mentionHandles,
                role = "user"
            )
            isSending = false
            res.onSuccess { created ->
                if (messages.none { it.id == created.id }) {
                    messages = (messages + created).takeLast(200)
                }
                isConnected = true

                accountRetries = emptyMap()
                launchParallelAgentRelay(
                        sourceMessageId = created.id,
                        activeConfig = activeConfig,
                        targets = dispatchTargets,
                        roster = currentRoster,
                        latestUserText = bodyText,
                        replyTo = replyTarget
                )
            }.onFailure { err ->
                if (draft.isBlank()) {
                    draft = rawInput
                    selectedIds = previousSelection
                    replyingTo = replyTarget
                }
                errorMessage = err.localizedMessage ?: "Gagal mengirim pesan ke Space"
            }
        }
        return null
    }

    private fun launchParallelAgentRelay(
        sourceMessageId: Long,
        activeConfig: SpaceConfig,
        targets: List<RoomMember>,
        roster: List<RoomMember>,
        latestUserText: String,
        replyTo: SpaceMessage?,
        history: List<SpaceMessage>? = null,
        singleAccountRetry: Boolean = false
    ) {
        val limit = Semaphore(MAX_PARALLEL_ACCOUNTS)
        val ready = targets.filter { it.hasSavedCookie }
        val initialFailures = targets.filterNot { it.hasSavedCookie }.map { "${it.account.label} perlu login." }
        val snapshot = history ?: messages.filter { it.id < sourceMessageId }
        val retry = AccountRetry(sourceMessageId, latestUserText, replyTo, snapshot)
        val generation = roomGeneration
        fun rememberRetry(id: String) {
            if (generation == roomGeneration && messages.any { it.id == sourceMessageId } &&
                members.any { it.account.id == id }
            ) accountRetries = accountRetries + (id to retry)
        }
        targets.filterNot { it.hasSavedCookie }.forEach { rememberRetry(it.account.id) }
        activeDispatchAccountIds = ready.map { it.account.id }.toSet()
        dispatchStatus = if (ready.isEmpty()) null else "Menunggu ${ready.size} akun Muse"
        dispatchJob = scope.launch {
            try {
                suspend fun dispatch(
                    member: RoomMember,
                    text: String,
                    quote: SpaceMessage?,
                    peerTurn: Boolean
                ): Pair<SpaceMessage?, String?> = limit.withPermit {
                    val id = member.account.id
                    runningAccountIds = runningAccountIds + id
                    try {
                        val result = webBridge.dispatchTurn(
                            member = member,
                            roomName = activeConfig.normalizedRoom,
                            allMembers = roster.filter { it.hasSavedCookie },
                            recentMessages = snapshot,
                            latestUserText = text,
                            replyTo = quote,
                            allowPeerReply = activeConfig.peerReplies && !peerTurn && !singleAccountRetry,
                            isPeerReply = peerTurn,
                            onActivity = { generating, preview ->
                                liveReplies = liveReplies + (id to LiveReply(member, generating, preview))
                            }
                        )
                        val response = result.getOrElse {
                            if (!peerTurn && (it as? MuseTurnFailure)?.safeToRetry == true) rememberRetry(id)
                            return@withPermit null to it.message
                        }
                        if (generation != roomGeneration) return@withPermit null to null
                        val stored = spaceClient.postMessage(
                            config = activeConfig,
                            sender = member.account.label,
                            text = response,
                            mentions = emptyList(),
                            role = "agent"
                        ).getOrElse { return@withPermit null to "${member.account.label}: ${it.message}" }
                        if (generation == roomGeneration) {
                            messages = (messages + stored).distinctBy { it.id }.sortedBy { it.id }.takeLast(200)
                        }
                        stored to null
                    } finally {
                        runningAccountIds = runningAccountIds - id
                        liveReplies = liveReplies - id
                    }
                }

                val results = coroutineScope {
                    ready.map { member -> async { member to dispatch(member, latestUserText, replyTo, false) } }.awaitAll()
                }
                val failures = initialFailures + results.mapNotNull { it.second.second }
                val followUps = if (activeConfig.peerReplies && !singleAccountRetry) {
                    results.mapNotNull { (sender, result) ->
                        val reply = result.first ?: return@mapNotNull null
                        val request = parsePeerRequest(reply.text) ?: return@mapNotNull null
                        val peer = roster.firstOrNull {
                            it.mention == request.handle && it.account.id != sender.account.id && it.hasSavedCookie
                        } ?: return@mapNotNull null
                        Triple(peer, request.question, reply)
                    }.distinctBy { it.first.account.id }.take(MAX_PARALLEL_ACCOUNTS)
                } else emptyList()
                activeDispatchAccountIds = followUps.map { it.first.account.id }.toSet()
                dispatchStatus = if (followUps.isEmpty()) null else "Meneruskan pertanyaan antar-Muse"
                val followUpErrors = coroutineScope {
                    followUps.map { (peer, question, quote) ->
                        async { dispatch(peer, question, quote, true).second }
                    }.awaitAll().filterNotNull()
                }
                val allErrors = failures + followUpErrors
                if (allErrors.isNotEmpty() && generation == roomGeneration) {
                    errorMessage = allErrors.joinToString("\n")
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = error.localizedMessage ?: "Percakapan grup terputus."
            } finally {
                retrying = false
                activeDispatchAccountIds = emptySet()
                runningAccountIds = emptySet()
                liveReplies = emptyMap()
                dispatchStatus = null
            }
        }
    }
}

private const val MAX_PARALLEL_ACCOUNTS = 5

private val ROOM_MENTION = Regex("(?<![\\p{L}\\p{N}_@])@([a-zA-Z0-9_-]+)")
private val ACTIVE_MENTION_QUERY = Regex("(^|\\s)@([a-zA-Z0-9_-]*)$")

private fun buildRoomMembers(
    accounts: List<MuseAccount>,
    cookieAccountIds: Set<String>
): List<RoomMember> {
    val used = mutableSetOf<String>()
    return accounts.map { account ->
        val base = account.label.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "muse" }
        var mention = base
        var suffix = 2
        while (!used.add(mention)) mention = "$base-${suffix++}"
        RoomMember(
            account = account,
            mention = mention,
            hasSavedCookie = account.id in cookieAccountIds
        )
    }
}
