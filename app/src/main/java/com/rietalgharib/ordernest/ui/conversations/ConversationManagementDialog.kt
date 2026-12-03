package com.rietalgharib.ordernest.ui.conversations

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.data.Conversation
import com.rietalgharib.ordernest.data.ConversationStatus
import com.rietalgharib.ordernest.data.ConversationMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationManagementDialog(conversations: List<Conversation>, onOpen: (Conversation) -> Unit, onDismiss: () -> Unit) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.conversations), style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
                }
                Text(stringResource(R.string.conversations_description), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                if (conversations.isEmpty()) Text(stringResource(R.string.no_conversations), color = MaterialTheme.colorScheme.onSurfaceVariant)
                conversations.forEach { conversation ->
                    ElevatedCard(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(conversation.channel, style = MaterialTheme.typography.titleMedium)
                            if (conversation.status == ConversationStatus.NeedsMerchant.name) AssistChip(onClick = {}, label = { Text(stringResource(R.string.needs_attention)) })
                        }
                        Text(conversation.status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        conversation.lastMessagePreview.takeIf(String::isNotBlank)?.let { Spacer(Modifier.height(6.dp)); Text(it, maxLines = 3) }
                        conversation.handoffReason.takeIf(String::isNotBlank)?.let { Spacer(Modifier.height(6.dp)); Text(stringResource(R.string.handoff_reason_value, it), color = MaterialTheme.colorScheme.error) }
                        Spacer(Modifier.height(6.dp)); TextButton(onClick = { onOpen(conversation) }) { Text(stringResource(R.string.view_conversation)) }
                    } }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationTranscriptDialog(conversation: Conversation, messages: List<ConversationMessage>, onDismiss: () -> Unit) {
    BasicAlertDialog(onDismissRequest = onDismiss) { Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Column { Text(stringResource(R.string.conversation), style = MaterialTheme.typography.headlineSmall); Text(conversation.channel, color = MaterialTheme.colorScheme.onSurfaceVariant) }; TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } }
            Spacer(Modifier.height(10.dp)); if (messages.isEmpty()) Text(stringResource(R.string.no_transcript_messages), color = MaterialTheme.colorScheme.onSurfaceVariant)
            messages.forEach { message -> Surface(color = if (message.role == "Customer") MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Column(Modifier.padding(10.dp)) { Text(message.role, style = MaterialTheme.typography.labelMedium); Text(message.text.ifBlank { "[${message.messageType}]" }) } } }
        }
    } }
}
