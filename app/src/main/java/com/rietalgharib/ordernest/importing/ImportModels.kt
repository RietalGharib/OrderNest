package com.rietalgharib.ordernest.importing

import com.rietalgharib.ordernest.data.PaymentMethod
import java.time.LocalDate
import java.util.Locale

enum class ImportFieldState { Recognized, Missing, Invalid, Ambiguous, Unsupported }
enum class ImportIssueSeverity { Warning, Blocking }

data class ImportIssue(
    val code: String,
    val severity: ImportIssueSeverity,
    val field: ImportField? = null,
)

enum class ImportField { CustomerName, Phone, Email, OrderTitle, TotalAmount, PaidAmount, PaymentMethod, DueDate, Notes }

data class ImportValue<T>(
    val rawValues: List<String> = emptyList(),
    val input: String = rawValues.firstOrNull().orEmpty(),
    val value: T? = null,
    val state: ImportFieldState = ImportFieldState.Missing,
)

data class ImportedMoney(
    val minorUnits: Long,
    val currencyCode: String,
    val detectedCurrencyCode: String? = null,
)

data class ImportedPaymentMethod(
    val method: PaymentMethod,
    val originalText: String,
)

data class OrderImportDraft(
    val sourceText: String,
    val customerName: ImportValue<String>,
    val phone: ImportValue<String>,
    val email: ImportValue<String>,
    val orderTitle: ImportValue<String>,
    val totalAmount: ImportValue<ImportedMoney>,
    val paidAmount: ImportValue<ImportedMoney>,
    val paymentMethod: ImportValue<ImportedPaymentMethod>,
    val dueDate: ImportValue<LocalDate>,
    val notes: ImportValue<String>,
    val unrecognizedLines: List<String>,
    val issues: List<ImportIssue>,
) {
    val blockingErrors: List<ImportIssue> get() = issues.filter { it.severity == ImportIssueSeverity.Blocking }
    val warnings: List<ImportIssue> get() = issues.filter { it.severity == ImportIssueSeverity.Warning }
    val isReadyForReview: Boolean get() = blockingErrors.isEmpty()
}

data class ImportParserConfig(
    val currencyCode: String = "USD",
    val currencyMinorDigits: Int = 2,
    val locale: Locale = Locale.getDefault(),
    val allowOverpayment: Boolean = true,
    val maxMessageLength: Int = 20_000,
    val maxLineCount: Int = 200,
    val maxFieldLength: Int = 2_000,
)

enum class ImportTemplateLanguage { English, Arabic }
