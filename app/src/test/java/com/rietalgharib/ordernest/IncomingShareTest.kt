package com.rietalgharib.ordernest

import androidx.lifecycle.SavedStateHandle
import com.rietalgharib.ordernest.importing.*
import com.rietalgharib.ordernest.ui.SharedImportViewModel
import org.junit.Assert.*
import org.junit.Test

class IncomingShareTest {
    @Test fun validPlainTextShareIsAccepted() {
        val result = validateIncomingShare("android.intent.action.SEND", "text/plain", StringBuilder("Name: Mariam"))
        assertEquals("Name: Mariam", (result as IncomingShareValidation.Accepted).text)
    }

    @Test fun missingBlankWrongActionWrongTypeAndOversizedAreRejected() {
        assertRejected(IncomingShareRejection.MissingText, "android.intent.action.SEND", "text/plain", null)
        assertRejected(IncomingShareRejection.BlankText, "android.intent.action.SEND", "text/plain", "  ")
        assertRejected(IncomingShareRejection.WrongAction, "android.intent.action.MAIN", "text/plain", "hello")
        assertRejected(IncomingShareRejection.WrongMimeType, "android.intent.action.SEND", "text/html", "hello")
        assertRejected(IncomingShareRejection.TooLong, "android.intent.action.SEND", "text/plain", "x".repeat(MaxSharedTextLength + 1))
    }

    @Test fun launcherStartupDoesNotCreatePendingImport() {
        val model = SharedImportViewModel(SavedStateHandle())
        assertFalse(model.offer("android.intent.action.MAIN", null, null))
        assertNull(model.state.value.active)
    }

    @Test fun coldAndWarmSharesAreOfferedAndClaimedOnce() {
        val model = SharedImportViewModel(SavedStateHandle())
        assertTrue(model.offer("android.intent.action.SEND", "text/plain", "first"))
        val firstId = model.state.value.active?.id
        model.claimActive()
        assertTrue(model.state.value.active?.claimed == true)
        model.claimActive()
        assertEquals(firstId, model.state.value.active?.id)
        assertTrue(model.offer("android.intent.action.SEND", "text/plain", "second"))
        assertEquals("first", model.state.value.active?.text)
        assertEquals("second", model.state.value.queued?.text)
    }

    @Test fun secondShareNeverOverwritesActiveDraft() {
        val model = SharedImportViewModel(SavedStateHandle())
        model.offer("android.intent.action.SEND", "text/plain", "draft")
        model.claimActive()
        model.offer("android.intent.action.SEND", "text/plain", "new")
        assertEquals("draft", model.state.value.active?.text)
        model.discardQueued()
        assertEquals("draft", model.state.value.active?.text)
        assertNull(model.state.value.queued)
    }

    @Test fun replacementAndCompletionHaveClearOneTimeBoundaries() {
        val model = SharedImportViewModel(SavedStateHandle())
        model.offer("android.intent.action.SEND", "text/plain", "draft")
        model.offer("android.intent.action.SEND", "text/plain", "replacement")
        model.replaceActiveWithQueued()
        assertEquals("replacement", model.state.value.active?.text)
        assertFalse(model.state.value.active?.claimed == true)
        model.claimActive()
        model.completeActive()
        assertNull(model.state.value.active)
    }

    @Test fun signedOutRoutingSurvivesAuthenticationDecision() {
        val model = SharedImportViewModel(SavedStateHandle())
        model.offer("android.intent.action.SEND", "text/plain", "private message")
        model.markAwaitingAuthentication()
        assertTrue(model.state.value.awaitingAuthentication)
        assertFalse(model.state.value.active?.claimed == true)
        model.authenticationDecisionMade()
        assertFalse(model.state.value.awaitingAuthentication)
        assertEquals("private message", model.state.value.active?.text)
    }

    @Test fun discardClearsRawTextAndRecreationRestoresOnlyPendingState() {
        val handle = SavedStateHandle()
        val first = SharedImportViewModel(handle)
        first.offer("android.intent.action.SEND", "text/plain", "temporary")
        first.claimActive()
        val recreated = SharedImportViewModel(handle)
        assertEquals("temporary", recreated.state.value.active?.text)
        assertTrue(recreated.state.value.active?.claimed == true)
        recreated.clearAll()
        assertNull(recreated.state.value.active)
        assertNull(handle.get<String>("share_active_text"))
    }

    private fun assertRejected(reason: IncomingShareRejection, action: String?, type: String?, text: CharSequence?) {
        assertEquals(reason, (validateIncomingShare(action, type, text) as IncomingShareValidation.Rejected).reason)
    }
}
