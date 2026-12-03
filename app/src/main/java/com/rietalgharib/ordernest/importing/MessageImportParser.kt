package com.rietalgharib.ordernest.importing

import com.rietalgharib.ordernest.data.PaymentMethod
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DateTimeException
import java.time.LocalDate

object MessageImportParser {
    private val labels = linkedMapOf(
        "payment method" to ImportField.PaymentMethod, "طريقة الدفع" to ImportField.PaymentMethod,
        "due date" to ImportField.DueDate, "تاريخ الاستحقاق" to ImportField.DueDate, "موعد التسليم" to ImportField.DueDate,
        "amount paid" to ImportField.PaidAmount, "المبلغ المدفوع" to ImportField.PaidAmount,
        "name" to ImportField.CustomerName, "الاسم" to ImportField.CustomerName,
        "phone" to ImportField.Phone, "الهاتف" to ImportField.Phone, "رقم الهاتف" to ImportField.Phone,
        "email" to ImportField.Email, "البريد الإلكتروني" to ImportField.Email, "البريد الالكتروني" to ImportField.Email,
        "order" to ImportField.OrderTitle, "الطلب" to ImportField.OrderTitle,
        "amount" to ImportField.TotalAmount, "المبلغ" to ImportField.TotalAmount,
        "paid" to ImportField.PaidAmount, "المدفوع" to ImportField.PaidAmount,
        "notes" to ImportField.Notes, "ملاحظات" to ImportField.Notes,
    )

    fun parse(source: String, config: ImportParserConfig = ImportParserConfig()): OrderImportDraft {
        if (source.length > config.maxMessageLength) return limitFailure(source.take(config.maxMessageLength), "message_too_long")
        val lines = source.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        if (lines.size > config.maxLineCount) return limitFailure(source, "too_many_lines")

        val raw = mutableMapOf<ImportField, MutableList<String>>()
        val unknown = mutableListOf<String>()
        var notesOpen = false
        var fieldTooLong = false
        lines.forEach { original ->
            val line = original.trim()
            if (line.isBlank()) return@forEach
            val matched = matchLabel(line)
            if (matched != null) {
                val (field, value) = matched
                notesOpen = field == ImportField.Notes
                if (value.length > config.maxFieldLength) fieldTooLong = true
                raw.getOrPut(field) { mutableListOf() }.add(value.take(config.maxFieldLength))
            } else if (notesOpen && (original.startsWith(" ") || original.startsWith("\t"))) {
                val values = raw.getOrPut(ImportField.Notes) { mutableListOf("") }
                values[values.lastIndex] = listOf(values.last(), line).filter(String::isNotBlank).joinToString("\n")
            } else {
                notesOpen = false
                unknown += line.take(config.maxFieldLength)
                if (line.length > config.maxFieldLength) fieldTooLong = true
            }
        }

        val issues = mutableListOf<ImportIssue>()
        if (fieldTooLong) issues += ImportIssue("field_too_long", ImportIssueSeverity.Blocking)
        val name = textValue(ImportField.CustomerName, raw, required = true, issues)
        val phone = textValue(ImportField.Phone, raw, required = false, issues)
        val email = emailValue(raw, issues)
        val title = textValue(ImportField.OrderTitle, raw, required = true, issues)
        val total = moneyValue(ImportField.TotalAmount, raw, config, required = true, issues)
        val paid = moneyValue(ImportField.PaidAmount, raw, config, required = false, issues, positive = true)
        val method = paymentMethodValue(raw, issues)
        val due = dateValue(raw, issues)
        val notes = textValue(ImportField.Notes, raw, required = false, issues, preserveWhitespace = true)

        if (paid.value != null && total.value != null && !config.allowOverpayment && paid.value.minorUnits > total.value.minorUnits) {
            issues += ImportIssue("payment_exceeds_total", ImportIssueSeverity.Blocking, ImportField.PaidAmount)
        }
        if (paid.value != null && method.state == ImportFieldState.Missing) {
            issues += ImportIssue("payment_method_will_default_to_cash", ImportIssueSeverity.Warning, ImportField.PaymentMethod)
        }
        if (unknown.isNotEmpty()) issues += ImportIssue("unrecognized_text", ImportIssueSeverity.Warning)
        return OrderImportDraft(source, name, phone, email, title, total, paid, method, due, notes, unknown, issues.distinct())
    }

    private fun matchLabel(line: String): Pair<ImportField, String>? {
        val separator = line.indexOfFirst { it == ':' || it == '：' }
        if (separator < 0) return null
        val label = line.substring(0, separator).trim().lowercase()
            .replace(Regex("\\s*\\([^)]*\\)\\s*$"), "")
        val field = labels[label] ?: return null
        return field to line.substring(separator + 1).trim()
    }

    private fun textValue(field: ImportField, raw: Map<ImportField, List<String>>, required: Boolean, issues: MutableList<ImportIssue>, preserveWhitespace: Boolean = false): ImportValue<String> {
        val values = raw[field].orEmpty()
        if (values.isEmpty() || values.all(String::isBlank)) {
            if (required) issues += ImportIssue("required_field_missing", ImportIssueSeverity.Blocking, field)
            return ImportValue(values, state = ImportFieldState.Missing)
        }
        val normalized = values.map { if (preserveWhitespace) it.trim() else it.trim().replace(Regex("\\s+"), " ") }
        if (normalized.distinct().size > 1) {
            issues += ImportIssue("conflicting_duplicate", ImportIssueSeverity.Blocking, field)
            return ImportValue(values, state = ImportFieldState.Ambiguous)
        }
        if (values.size > 1) issues += ImportIssue("duplicate_identical", ImportIssueSeverity.Warning, field)
        return ImportValue(values, normalized.first(), normalized.first(), ImportFieldState.Recognized)
    }

    private fun emailValue(raw: Map<ImportField, List<String>>, issues: MutableList<ImportIssue>): ImportValue<String> {
        val basic = textValue(ImportField.Email, raw, false, issues)
        if (basic.state != ImportFieldState.Recognized) return basic
        val valid = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(basic.value.orEmpty())
        if (!valid) issues += ImportIssue("invalid_email", ImportIssueSeverity.Warning, ImportField.Email)
        return if (valid) basic else basic.copy(value = null, state = ImportFieldState.Invalid)
    }

    private fun moneyValue(field: ImportField, raw: Map<ImportField, List<String>>, config: ImportParserConfig, required: Boolean, issues: MutableList<ImportIssue>, positive: Boolean = false): ImportValue<ImportedMoney> {
        val values = raw[field].orEmpty()
        if (values.isEmpty() || values.all(String::isBlank)) {
            if (required) issues += ImportIssue("required_field_missing", ImportIssueSeverity.Blocking, field)
            return ImportValue(values, state = ImportFieldState.Missing)
        }
        val parsed = values.map { parseMoney(it, config) }
        if (parsed.any { it.state != ImportFieldState.Recognized }) {
            val state = parsed.firstOrNull { it.state != ImportFieldState.Recognized }?.state ?: ImportFieldState.Invalid
            issues += ImportIssue(if (state == ImportFieldState.Ambiguous) "ambiguous_amount" else "invalid_amount", ImportIssueSeverity.Blocking, field)
            return ImportValue(values, values.first(), state = state)
        }
        if (parsed.map { it.value }.distinct().size > 1) {
            issues += ImportIssue("conflicting_duplicate", ImportIssueSeverity.Blocking, field)
            return ImportValue(values, values.first(), state = ImportFieldState.Ambiguous)
        }
        val value = parsed.first().value!!
        if ((positive && value.minorUnits <= 0) || (!positive && value.minorUnits < 0)) {
            issues += ImportIssue("amount_must_be_positive", ImportIssueSeverity.Blocking, field)
            return ImportValue(values, values.first(), state = ImportFieldState.Invalid)
        }
        if (values.size > 1) issues += ImportIssue("duplicate_identical", ImportIssueSeverity.Warning, field)
        if (value.detectedCurrencyCode != null && value.detectedCurrencyCode != config.currencyCode.uppercase()) {
            issues += ImportIssue("currency_conflict", ImportIssueSeverity.Warning, field)
        }
        return ImportValue(values, values.first(), value, ImportFieldState.Recognized)
    }

    private fun parseMoney(input: String, config: ImportParserConfig): ImportValue<ImportedMoney> {
        var value = normalizeDigits(input).trim()
        if (value.startsWith('-') || value.contains(Regex("\\(\\s*\\d"))) return ImportValue(listOf(input), input, state = ImportFieldState.Invalid)
        val currencies = detectCurrencies(value)
        if (currencies.size > 1) return ImportValue(listOf(input), input, state = ImportFieldState.Ambiguous)
        val detected = currencies.firstOrNull()
        value = value.replace(Regex("(?i)\\b(EGP|USD|EUR|GBP)\\b|ج\\.?\\s?م\\.?|جنيه(?:\\s+مصري)?|[$€£]"), " ")
            .replace("٬", ",").replace("٫", ".").trim().replace(Regex("\\s+"), "")
        if (!value.matches(Regex("[0-9.,]+"))) return ImportValue(listOf(input), input, state = ImportFieldState.Invalid)
        if (value.count { it == '.' } > 1 || value.count { it == ',' } > 1 && !value.matches(Regex("\\d{1,3}(,\\d{3})+([.]\\d+)?"))) return ImportValue(listOf(input), input, state = ImportFieldState.Ambiguous)
        val normalized = when {
            value.contains(',') && value.contains('.') -> if (value.matches(Regex("\\d{1,3}(,\\d{3})+(\\.\\d+)?"))) value.replace(",", "") else return ImportValue(listOf(input), input, state = ImportFieldState.Ambiguous)
            value.contains(',') -> when {
                value.matches(Regex("\\d{1,3}(,\\d{3})+")) -> value.replace(",", "")
                value.substringAfterLast(',').length == config.currencyMinorDigits -> value.replace(',', '.')
                else -> return ImportValue(listOf(input), input, state = ImportFieldState.Ambiguous)
            }
            else -> value
        }
        val minor = runCatching { BigDecimal(normalized).setScale(config.currencyMinorDigits, RoundingMode.UNNECESSARY).movePointRight(config.currencyMinorDigits).longValueExact() }.getOrNull()
            ?: return ImportValue(listOf(input), input, state = ImportFieldState.Invalid)
        val currency = detected ?: config.currencyCode.uppercase()
        return ImportValue(listOf(input), input, ImportedMoney(minor, currency, detected), ImportFieldState.Recognized)
    }

    private fun detectCurrencies(value: String): Set<String> = buildSet {
        if (Regex("(?i)\\bEGP\\b|ج\\.?\\s?م\\.?|جنيه(?:\\s+مصري)?").containsMatchIn(value)) add("EGP")
        if (Regex("(?i)\\bUSD\\b|[$]").containsMatchIn(value)) add("USD")
        if (Regex("(?i)\\bEUR\\b|€").containsMatchIn(value)) add("EUR")
        if (Regex("(?i)\\bGBP\\b|£").containsMatchIn(value)) add("GBP")
    }

    private fun normalizeDigits(value: String): String = buildString(value.length) {
        value.forEach { c -> append(when (c) { in '٠'..'٩' -> '0' + (c - '٠'); in '۰'..'۹' -> '0' + (c - '۰'); else -> c }) }
    }

    private fun paymentMethodValue(raw: Map<ImportField, List<String>>, issues: MutableList<ImportIssue>): ImportValue<ImportedPaymentMethod> {
        val values = raw[ImportField.PaymentMethod].orEmpty()
        if (values.isEmpty() || values.all(String::isBlank)) return ImportValue(values, state = ImportFieldState.Missing)
        val mapped = values.map { text ->
            when (text.trim().lowercase().replace("-", " ").replace(Regex("\\s+"), " ")) {
                "cash", "نقد", "نقدي", "كاش" -> PaymentMethod.Cash
                "bank transfer", "bank", "تحويل بنكي", "حوالة بنكية" -> PaymentMethod.BankTransfer
                "instapay", "insta pay", "إنستاباي", "انستاباي", "إنستا باي", "انستا باي" -> PaymentMethod.InstaPay
                "digital wallet", "wallet", "محفظة إلكترونية", "محفظة الكترونية", "محفظة" -> PaymentMethod.DigitalWallet
                "other", "أخرى", "اخرى" -> PaymentMethod.Other
                else -> null
            }
        }
        if (mapped.any { it == null }) {
            issues += ImportIssue("unsupported_payment_method", ImportIssueSeverity.Warning, ImportField.PaymentMethod)
            return ImportValue(values, values.first(), state = ImportFieldState.Unsupported)
        }
        if (mapped.distinct().size > 1) {
            issues += ImportIssue("conflicting_duplicate", ImportIssueSeverity.Blocking, ImportField.PaymentMethod)
            return ImportValue(values, values.first(), state = ImportFieldState.Ambiguous)
        }
        if (values.size > 1) issues += ImportIssue("duplicate_identical", ImportIssueSeverity.Warning, ImportField.PaymentMethod)
        return ImportValue(values, values.first(), ImportedPaymentMethod(mapped.first()!!, values.first()), ImportFieldState.Recognized)
    }

    private fun dateValue(raw: Map<ImportField, List<String>>, issues: MutableList<ImportIssue>): ImportValue<LocalDate> {
        val values = raw[ImportField.DueDate].orEmpty()
        if (values.isEmpty() || values.all(String::isBlank)) return ImportValue(values, state = ImportFieldState.Missing)
        fun parseOne(input: String): Pair<LocalDate?, ImportFieldState> {
            val text = normalizeDigits(input.trim())
            if (Regex("^\\d{1,2}[/-]\\d{1,2}[/-]\\d{4}$").matches(text)) return null to ImportFieldState.Ambiguous
            if (Regex("^\\d{1,2}[/-]\\d{1,2}$").matches(text)) return null to ImportFieldState.Ambiguous
            if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(text)) return null to ImportFieldState.Invalid
            return try { LocalDate.parse(text) to ImportFieldState.Recognized } catch (_: DateTimeException) { null to ImportFieldState.Invalid }
        }
        val parsed = values.map(::parseOne)
        val bad = parsed.firstOrNull { it.second != ImportFieldState.Recognized }
        if (bad != null) {
            val code = if (bad.second == ImportFieldState.Ambiguous) "ambiguous_date" else "invalid_date"
            issues += ImportIssue(code, ImportIssueSeverity.Warning, ImportField.DueDate)
            return ImportValue(values, values.first(), state = bad.second)
        }
        if (parsed.map { it.first }.distinct().size > 1) {
            issues += ImportIssue("conflicting_duplicate", ImportIssueSeverity.Blocking, ImportField.DueDate)
            return ImportValue(values, values.first(), state = ImportFieldState.Ambiguous)
        }
        if (values.size > 1) issues += ImportIssue("duplicate_identical", ImportIssueSeverity.Warning, ImportField.DueDate)
        return ImportValue(values, values.first(), parsed.first().first, ImportFieldState.Recognized)
    }

    private fun limitFailure(source: String, code: String): OrderImportDraft {
        val missing = ImportValue<String>()
        return OrderImportDraft(source, missing, missing, missing, missing, ImportValue(), ImportValue(), ImportValue(), ImportValue(), missing, emptyList(), listOf(ImportIssue(code, ImportIssueSeverity.Blocking)))
    }
}

fun generateOrderRequestTemplate(language: ImportTemplateLanguage, businessName: String = ""): String {
    val name = businessName.trim()
    return when (language) {
        ImportTemplateLanguage.English -> buildList {
            add(if (name.isBlank()) "Please complete and send:" else "$name — please complete and send:")
            addAll(listOf("Name:", "Phone:", "Email:", "Order:", "Amount:", "Paid:", "Payment method:", "Due date (YYYY-MM-DD):", "Notes:"))
        }.joinToString("\n")
        ImportTemplateLanguage.Arabic -> buildList {
            add(if (name.isBlank()) "يرجى إكمال البيانات وإرسالها:" else "$name — يرجى إكمال البيانات وإرسالها:")
            addAll(listOf("الاسم:", "رقم الهاتف:", "البريد الإلكتروني:", "الطلب:", "المبلغ:", "المبلغ المدفوع:", "طريقة الدفع:", "تاريخ الاستحقاق (YYYY-MM-DD):", "ملاحظات:"))
        }.joinToString("\n")
    }
}
