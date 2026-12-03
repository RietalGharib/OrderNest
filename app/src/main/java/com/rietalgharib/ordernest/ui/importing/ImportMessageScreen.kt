package com.rietalgharib.ordernest.ui.importing

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.NewPayment
import com.rietalgharib.ordernest.data.PaymentMethod
import com.rietalgharib.ordernest.data.parseMinorUnits
import com.rietalgharib.ordernest.importing.*
import com.rietalgharib.ordernest.ui.OrderImportSaveState
import com.rietalgharib.ordernest.ui.TestTags
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.security.MessageDigest

private enum class ImportStage { Paste, Review, Confirm }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportMessageScreen(
    customers: List<Customer>, currencyCode: String, saveState: OrderImportSaveState,
    initialText: String = "", openedFromShare: Boolean = false,
    lastImportedFingerprint: String?, onImportedFingerprint: (String) -> Unit,
    onConfirm: (ConfirmedOrderImport) -> Unit, onResetSaveState: () -> Unit, onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var stage by rememberSaveable { mutableStateOf(ImportStage.Paste) }
    var source by rememberSaveable { mutableStateOf(initialText) }
    var draft by remember { mutableStateOf<OrderImportDraft?>(null) }
    var name by rememberSaveable { mutableStateOf("") }; var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }; var title by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }; var paid by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }; var dueDate by rememberSaveable { mutableStateOf("") }
    var paymentNote by rememberSaveable { mutableStateOf("") }; var paidDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var method by rememberSaveable { mutableStateOf(PaymentMethod.Cash) }; var selectedCustomerId by rememberSaveable { mutableStateOf<String?>(null) }
    var createNew by rememberSaveable { mutableStateOf(true) }; var operationId by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    var duplicateWarning by rememberSaveable { mutableStateOf(false) }
    val matchResult = remember(name, phone, email, customers) { matchImportCustomers(name, phone, email, customers) }
    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }

    LaunchedEffect(saveState) {
        if (saveState is OrderImportSaveState.Success) {
            onImportedFingerprint(importFingerprint(source))
            source = ""
            draft = null
        }
    }

    fun applyDraft(parsed: OrderImportDraft) {
        draft = parsed; name = parsed.customerName.input; phone = parsed.phone.input; email = parsed.email.input
        title = parsed.orderTitle.input; amount = parsed.totalAmount.input; paid = parsed.paidAmount.input
        notes = parsed.notes.input; dueDate = parsed.dueDate.input
        parsed.paymentMethod.value?.method?.let { method = it }
        val matches = matchImportCustomers(name, phone, email, customers)
        selectedCustomerId = matches.preselectedCustomerId; createNew = matches.preselectedCustomerId == null
    }

    Dialog(onDismissRequest = { if (saveState != OrderImportSaveState.Saving) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                TopAppBar(title = { Text(stringResource(R.string.import_from_message)) }, navigationIcon = { TextButton(onClick = { if (stage == ImportStage.Paste) onDismiss() else stage = if (stage == ImportStage.Confirm) ImportStage.Review else ImportStage.Paste }) { Text(stringResource(R.string.back)) } })
                LinearProgressIndicator(progress = { (stage.ordinal + 1) / 3f }, Modifier.fillMaxWidth())
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).imePadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(when (stage) { ImportStage.Paste -> R.string.import_step_paste; ImportStage.Review -> R.string.import_step_review; ImportStage.Confirm -> R.string.import_step_confirm }), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading(); if (openedFromShare && stage == ImportStage.Paste) liveRegion = LiveRegionMode.Polite })
                    when (stage) {
                        ImportStage.Paste -> {
                            if (openedFromShare) Text(stringResource(R.string.shared_message_received), color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.import_privacy_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(source, { source = it.take(20_000) }, Modifier.fillMaxWidth().heightIn(min = 240.dp).testTag(TestTags.ImportMessageInput), label = { Text(stringResource(R.string.paste_customer_message)) }, supportingText = { Text("${source.length}/20000") })
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { source = clipboardText(context).take(20_000) }, Modifier.weight(1f)) { Text(stringResource(R.string.paste)) }
                                OutlinedButton(onClick = { source = "" }, enabled = source.isNotEmpty(), modifier = Modifier.weight(1f)) { Text(stringResource(R.string.clear)) }
                            }
                            Button(onClick = { duplicateWarning = importFingerprint(source) == lastImportedFingerprint; val parsed = MessageImportParser.parse(source, ImportParserConfig(currencyCode)); applyDraft(parsed); stage = ImportStage.Review }, enabled = source.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(TestTags.ParseImportMessage)) { Text(stringResource(R.string.parse_message)) }
                        }
                        ImportStage.Review -> {
                            if (duplicateWarning) Text(stringResource(R.string.duplicate_import_warning), color = MaterialTheme.colorScheme.error)
                            ReviewSection(stringResource(R.string.customer)) {
                                ImportField(name, { name = it }, stringResource(R.string.import_field_name), draft?.customerName?.state)
                                ImportField(phone, { phone = it }, stringResource(R.string.import_field_phone), draft?.phone?.state, KeyboardType.Phone)
                                ImportField(email, { email = it }, stringResource(R.string.import_field_email), draft?.email?.state, KeyboardType.Email)
                                if (matchResult.matches.isNotEmpty()) {
                                    Text(stringResource(R.string.customer_matches), style = MaterialTheme.typography.titleSmall)
                                    matchResult.matches.forEach { match ->
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                            RadioButton(!createNew && selectedCustomerId == match.customer.id, { createNew = false; selectedCustomerId = match.customer.id })
                                            Column { Text(match.customer.name); Text(matchReason(match), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                        }
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { RadioButton(createNew, { createNew = true; selectedCustomerId = null }); Text(stringResource(R.string.create_new_customer)) }
                                if (!createNew) Text(stringResource(R.string.existing_customer_not_updated), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            ReviewSection(stringResource(R.string.order)) {
                                ImportField(title, { title = it }, stringResource(R.string.import_field_order), draft?.orderTitle?.state)
                                ImportField(amount, { amount = it }, stringResource(R.string.import_field_amount), draft?.totalAmount?.state, KeyboardType.Decimal)
                                ImportField(dueDate, { dueDate = it }, stringResource(R.string.import_field_due_date), draft?.dueDate?.state)
                                ImportField(notes, { notes = it }, stringResource(R.string.import_field_notes), draft?.notes?.state, multiline = true)
                            }
                            ReviewSection(stringResource(R.string.payment)) {
                                ImportField(paid, { paid = it }, stringResource(R.string.import_field_paid), draft?.paidAmount?.state, KeyboardType.Decimal)
                                if (paid.isNotBlank()) {
                                    PaymentMethodSelector(method) { method = it }
                                    ImportField(paidDate, { paidDate = it }, stringResource(R.string.payment_date), null)
                                    ImportField(paymentNote, { paymentNote = it }, stringResource(R.string.payment_note_optional), null)
                                    Text(stringResource(R.string.payment_date_default_explanation), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            draft?.unrecognizedLines?.takeIf { it.isNotEmpty() }?.let { lines ->
                                ReviewSection(stringResource(R.string.unrecognized_information)) {
                                    Text(lines.joinToString("\n"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    TextButton(onClick = { notes = listOf(notes, lines.joinToString("\n")).filter(String::isNotBlank).joinToString("\n") }) { Text(stringResource(R.string.add_to_notes)) }
                                }
                            }
                            validationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            Button(onClick = {
                                val validation = validateReview(name, title, amount, paid, dueDate, paidDate, createNew, selectedCustomer, currencyCode)
                                if (validation == null) { validationError = null; stage = ImportStage.Confirm } else validationError = context.getString(validation)
                            }, Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(TestTags.ConfirmImport)) { Text(stringResource(R.string.review_creation_summary)) }
                        }
                        ImportStage.Confirm -> {
                            val total = reviewMinorUnits(amount, currencyCode) ?: 0L; val paidCents = paid.takeIf(String::isNotBlank)?.let { reviewMinorUnits(it, currencyCode) } ?: 0L
                            ReviewSection(stringResource(R.string.creation_summary)) {
                                SummaryRow(stringResource(R.string.customer), selectedCustomer?.name ?: name)
                                SummaryRow(stringResource(R.string.import_field_order), title)
                                SummaryRow(stringResource(R.string.total), "$currencyCode ${"%.2f".format(total / 100.0)}")
                                if (paidCents > 0) SummaryRow(stringResource(R.string.paid), "$currencyCode ${"%.2f".format(paidCents / 100.0)}")
                                SummaryRow(stringResource(R.string.remaining), "$currencyCode ${"%.2f".format(((total - paidCents).coerceAtLeast(0)) / 100.0)}")
                                if (dueDate.isNotBlank()) SummaryRow(stringResource(R.string.due_date), dueDate)
                                Text(stringResource(R.string.records_to_create, if (createNew) 1 else 0, 1, if (paidCents > 0) 1 else 0), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            when (saveState) {
                                OrderImportSaveState.Saving -> LinearProgressIndicator(Modifier.fillMaxWidth())
                                is OrderImportSaveState.Failure -> { Text(saveState.message, color = MaterialTheme.colorScheme.error); OutlinedButton(onClick = onResetSaveState) { Text(stringResource(R.string.retry)) } }
                                is OrderImportSaveState.Success -> { Text(stringResource(R.string.import_success), color = MaterialTheme.colorScheme.primary); Button(onClick = { source = ""; draft = null; onResetSaveState(); onDismiss() }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.done)) } }
                                OrderImportSaveState.Idle -> Button(onClick = {
                                    val dueAt = dueDate.takeIf(String::isNotBlank)?.let { LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() } ?: 0L
                                    val payment = paid.takeIf(String::isNotBlank)?.let { NewPayment(reviewMinorUnits(it, currencyCode)!!, LocalDate.parse(paidDate).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), method, paymentNote.trim()) }
                                    onConfirm(ConfirmedOrderImport(operationId, selectedCustomer, if (createNew) name.trim() else "", if (createNew) email.trim() else "", if (createNew) phone.trim() else "", title.trim(), total, notes.trim(), dueAt, payment))
                                }, Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(TestTags.CreateImportedRecords)) { Text(stringResource(R.string.create_records)) }
                            }
                            TextButton(onClick = { stage = ImportStage.Review; onResetSaveState() }, enabled = saveState != OrderImportSaveState.Saving, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.back_to_review)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun ReviewSection(title: String, content: @Composable ColumnScope.() -> Unit) { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(title, style = MaterialTheme.typography.titleMedium); content() } } }

@Composable private fun ImportField(value: String, onValue: (String) -> Unit, label: String, state: ImportFieldState?, keyboard: KeyboardType = KeyboardType.Text, multiline: Boolean = false) {
    val supporting = when (state) { ImportFieldState.Missing -> stringResource(R.string.required_or_optional_review); ImportFieldState.Invalid, ImportFieldState.Ambiguous -> stringResource(R.string.check_this_value); ImportFieldState.Unsupported -> stringResource(R.string.not_recognized); else -> null }
    OutlinedTextField(value, onValue, Modifier.fillMaxWidth(), label = { Text(label) }, isError = state == ImportFieldState.Invalid || state == ImportFieldState.Ambiguous, supportingText = supporting?.let { { Text(it) } }, keyboardOptions = KeyboardOptions(keyboardType = keyboard), minLines = if (multiline) 3 else 1)
}

@Composable private fun PaymentMethodSelector(selected: PaymentMethod, onSelected: (PaymentMethod) -> Unit) { var open by remember { mutableStateOf(false) }; Box { OutlinedButton({ open = true }, Modifier.fillMaxWidth()) { Text(paymentMethodText(selected)); Spacer(Modifier.weight(1f)) }; DropdownMenu(open, { open = false }) { PaymentMethod.entries.forEach { item -> DropdownMenuItem({ Text(paymentMethodText(item)) }, { onSelected(item); open = false }) } } } }
@Composable private fun paymentMethodText(method: PaymentMethod): String = stringResource(when (method) { PaymentMethod.Cash -> R.string.payment_method_cash; PaymentMethod.BankTransfer -> R.string.payment_method_bank_transfer; PaymentMethod.InstaPay -> R.string.payment_method_instapay; PaymentMethod.DigitalWallet -> R.string.payment_method_digital_wallet; PaymentMethod.Other -> R.string.payment_method_other })
@Composable private fun SummaryRow(label: String, value: String) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(value) } }
@Composable private fun matchReason(match: CustomerMatch): String = stringResource(when { CustomerMatchReason.Phone in match.reasons -> R.string.match_phone; CustomerMatchReason.Email in match.reasons -> R.string.match_email; else -> R.string.match_name_only })

private fun validateReview(name: String, title: String, amount: String, paid: String, due: String, paidDate: String, createNew: Boolean, customer: Customer?, currency: String): Int? {
    if (createNew && name.isBlank() || !createNew && customer == null) return R.string.customer_name_required
    if (title.isBlank()) return R.string.order_title_required
    val parsed = MessageImportParser.parse("Name:${if (name.isBlank()) "Customer" else name}\nOrder:$title\nAmount:$amount${if (paid.isBlank()) "" else "\nPaid:$paid"}${if (due.isBlank()) "" else "\nDue date:$due"}", ImportParserConfig(currency))
    if (parsed.totalAmount.state != ImportFieldState.Recognized) return R.string.valid_amount_error
    if (parsed.paidAmount.state == ImportFieldState.Invalid || parsed.paidAmount.state == ImportFieldState.Ambiguous) return R.string.valid_payment_amount_error
    if (due.isNotBlank() && parsed.dueDate.state != ImportFieldState.Recognized) return R.string.import_date_unclear
    if (paid.isNotBlank() && runCatching { LocalDate.parse(paidDate) }.isFailure) return R.string.import_date_unclear
    if (parsed.warnings.any { it.code == "currency_conflict" }) return R.string.import_currency_must_match
    return null
}

private fun reviewMinorUnits(value: String, currency: String): Long? = MessageImportParser.parse(
    "Name:Customer\nOrder:Order\nAmount:$value", ImportParserConfig(currency)
).totalAmount.value?.minorUnits

private fun clipboardText(context: Context): String = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
private fun importFingerprint(source: String): String = MessageDigest.getInstance("SHA-256")
    .digest(source.trim().replace("\r\n", "\n").toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

@Composable fun OrderRequestTemplateDialog(businessName: String, language: ImportTemplateLanguage, onLanguage: (ImportTemplateLanguage) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current; val template = generateOrderRequestTemplate(language, businessName)
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.order_request_template)) }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Row { FilterChip(language == ImportTemplateLanguage.English, { onLanguage(ImportTemplateLanguage.English) }, { Text("English") }); Spacer(Modifier.width(8.dp)); FilterChip(language == ImportTemplateLanguage.Arabic, { onLanguage(ImportTemplateLanguage.Arabic) }, { Text("العربية") }) }; Surface(color = MaterialTheme.colorScheme.surfaceVariant) { Text(template, Modifier.padding(14.dp)) } } }, confirmButton = { Button({ val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, template); context.startActivity(Intent.createChooser(send, context.getString(R.string.share_template))) }) { Icon(Icons.Default.Share, null); Text(stringResource(R.string.share)) } }, dismissButton = { TextButton({ val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager; clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.order_request_template), template)) }, Modifier.testTag(TestTags.CopyOrderTemplate)) { Text(stringResource(R.string.copy)) } })
}
