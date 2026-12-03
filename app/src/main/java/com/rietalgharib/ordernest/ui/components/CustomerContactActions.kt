package com.rietalgharib.ordernest.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.ui.TestTags

fun normalizedContactPhone(value: String): String? {
    val trimmed = value.trim()
    if (trimmed.isEmpty() || !trimmed.matches(Regex("[+0-9() .-]+"))) return null
    return trimmed.filter(Char::isDigit).takeIf { it.length in 7..15 }
}

fun normalizedContactEmail(value: String): String? {
    val trimmed = value.trim()
    return trimmed.takeIf { it.length <= 254 && it.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) }
}

@Composable
fun CompactCustomerContactActions(
    customer: Customer,
    onUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val phone = normalizedContactPhone(customer.phone)
    val email = normalizedContactEmail(customer.email)

    fun launch(intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure { onUnavailable() }
    }

    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        phone?.let { number ->
            ContactIconButton(
                label = stringResource(R.string.call_customer),
                icon = Icons.Default.Phone,
                modifier = Modifier.testTag(TestTags.DialCustomer),
            ) { launch(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(customer.phone.trim())}"))) }
            ContactIconButton(
                label = stringResource(R.string.whatsapp_customer),
                icon = Icons.AutoMirrored.Filled.Send,
                modifier = Modifier.testTag(TestTags.WhatsAppCustomer),
            ) {
                val uri = Uri.parse("https://wa.me/$number")
                val standard = Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp")
                val business = Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp.w4b")
                runCatching { context.startActivity(standard) }
                    .recoverCatching { context.startActivity(business) }
                    .onFailure { onUnavailable() }
            }
        }
        email?.let { address ->
            ContactIconButton(
                label = stringResource(R.string.email_customer),
                icon = Icons.Default.Email,
                modifier = Modifier.testTag(TestTags.EmailCustomer),
            ) { launch(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(address)}"))) }
        }
    }
}

@Composable
private fun ContactIconButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FilledTonalIconButton(onClick = onClick, modifier = modifier) {
        Icon(icon, contentDescription = label)
    }
}
