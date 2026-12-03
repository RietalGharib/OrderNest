package com.rietalgharib.ordernest.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.data.PaymentStatus
import com.rietalgharib.ordernest.ui.orders.DueState
import com.rietalgharib.ordernest.ui.theme.Purple700
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Date
import java.util.Locale
import java.math.BigDecimal

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, @StringRes label: Int, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(stringResource(label)) },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun EmptyState(icon: ImageVector, @StringRes title: Int, @StringRes body: Int) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 30.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(18.dp))
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(7.dp))
        Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun IconContainer(icon: ImageVector, accent: Color, background: Color, size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(background), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(size * 0.52f), tint = accent)
    }
}

@Composable
fun DialogField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    type: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        keyboardOptions = KeyboardOptions(keyboardType = type),
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { message -> { Text(message) } },
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun DetailRow(@StringRes label: Int, value: String) {
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun DeleteConfirmationDialog(@StringRes title: Int, @StringRes body: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(body)) },
        confirmButton = { Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        shape = RoundedCornerShape(18.dp),
    )
}

@Composable
fun DueStateChip(state: DueState, modifier: Modifier = Modifier) {
    val (accent, container) = when (state) {
        DueState.Overdue -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
        DueState.DueToday -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiaryContainer
        DueState.Upcoming -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
    }
    val label = when (state) {
        DueState.Overdue -> R.string.due_overdue
        DueState.DueToday -> R.string.due_today
        DueState.Upcoming -> R.string.due_upcoming
    }
    Surface(modifier = modifier, shape = RoundedCornerShape(8.dp), color = container.copy(alpha = .72f), border = BorderStroke(1.dp, accent.copy(alpha = .14f))) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(Icons.Default.DateRange, null, Modifier.size(13.dp), tint = accent)
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = accent)
        }
    }
}

@Composable
fun statusColors(status: String): Pair<Color, Color> = when (status) {
    OrderStatus.Completed.name, OrderStatus.Ready.name -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
    OrderStatus.InProgress.name -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiaryContainer
    OrderStatus.Cancelled.name -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
    else -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
}

@Composable
fun statusLabel(status: String) = stringResource(
    when (status) {
        OrderStatus.Completed.name -> R.string.status_completed
        OrderStatus.InProgress.name -> R.string.status_in_progress
        OrderStatus.Confirmed.name -> R.string.status_confirmed
        OrderStatus.Ready.name -> R.string.status_ready
        OrderStatus.Cancelled.name -> R.string.status_cancelled
        else -> R.string.status_pending
    },
)

@Composable
fun paymentStatusLabel(status: String) = stringResource(
    when (status) {
        PaymentStatus.Paid.name -> R.string.payment_paid
        PaymentStatus.PartiallyPaid.name -> R.string.payment_partially_paid
        else -> R.string.payment_unpaid
    },
)

@Composable fun avatarColor() = MaterialTheme.colorScheme.surfaceVariant
fun initials(name: String) = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "?" }
fun money(cents: Long, currencyCode: String): String = runCatching {
    NumberFormat.getCurrencyInstance(Locale.getDefault()).apply { currency = Currency.getInstance(currencyCode) }.format(cents / 100.0)
}.getOrElse { "$currencyCode ${"%.2f".format(Locale.US, cents / 100.0)}" }
fun dateLabel(timestamp: Long): String = if (timestamp <= 0) "" else DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(timestamp))
fun minorUnitsInput(cents: Long): String = BigDecimal.valueOf(cents, 2).toPlainString()
