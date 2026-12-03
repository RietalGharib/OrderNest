package com.rietalgharib.ordernest.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.rietalgharib.ordernest.importing.IncomingShareValidation
import com.rietalgharib.ordernest.importing.validateIncomingShare
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class SharedTextRequest(val id: String, val text: String, val claimed: Boolean = false)
data class SharedImportState(
    val active: SharedTextRequest? = null,
    val queued: SharedTextRequest? = null,
    val awaitingAuthentication: Boolean = false,
)

class SharedImportViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val _state = MutableStateFlow(
        SharedImportState(
            active = savedStateHandle.get<String>("share_active_text")?.let { SharedTextRequest(savedStateHandle["share_active_id"] ?: UUID.randomUUID().toString(), it, savedStateHandle["share_active_claimed"] ?: false) },
            queued = savedStateHandle.get<String>("share_queued_text")?.let { SharedTextRequest(savedStateHandle["share_queued_id"] ?: UUID.randomUUID().toString(), it) },
            awaitingAuthentication = savedStateHandle["share_awaiting_auth"] ?: false,
        ),
    )
    val state: StateFlow<SharedImportState> = _state.asStateFlow()

    fun offer(action: String?, mimeType: String?, text: CharSequence?): Boolean {
        val accepted = validateIncomingShare(action, mimeType, text) as? IncomingShareValidation.Accepted ?: return false
        val request = SharedTextRequest(UUID.randomUUID().toString(), accepted.text)
        val current = state.value
        persist(if (current.active == null) current.copy(active = request) else current.copy(queued = request))
        return true
    }

    fun claimActive() {
        val current = state.value
        val active = current.active ?: return
        if (!active.claimed) persist(current.copy(active = active.copy(claimed = true)))
    }

    fun markAwaitingAuthentication() {
        val current = state.value
        if (current.active != null && !current.awaitingAuthentication) persist(current.copy(awaitingAuthentication = true))
    }

    fun authenticationDecisionMade() {
        persist(state.value.copy(awaitingAuthentication = false))
    }

    fun completeActive() {
        val current = state.value
        persist(SharedImportState(active = current.queued, queued = null))
    }

    fun discardQueued() {
        persist(state.value.copy(queued = null))
    }

    fun replaceActiveWithQueued() {
        val queued = state.value.queued ?: return
        persist(SharedImportState(active = queued, queued = null))
    }

    fun clearAll() {
        persist(SharedImportState())
    }

    private fun persist(value: SharedImportState) {
        _state.value = value
        savedStateHandle["share_active_text"] = value.active?.text
        savedStateHandle["share_active_id"] = value.active?.id
        savedStateHandle["share_active_claimed"] = value.active?.claimed ?: false
        savedStateHandle["share_queued_text"] = value.queued?.text
        savedStateHandle["share_queued_id"] = value.queued?.id
        savedStateHandle["share_awaiting_auth"] = value.awaitingAuthentication
    }
}
