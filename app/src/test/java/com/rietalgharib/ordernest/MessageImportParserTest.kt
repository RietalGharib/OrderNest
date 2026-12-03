package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.data.PaymentMethod
import com.rietalgharib.ordernest.importing.*
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class MessageImportParserTest {
    private val egp = ImportParserConfig(currencyCode = "EGP", locale = Locale.forLanguageTag("ar-EG"))

    @Test fun completeEnglishTemplateParses() {
        val result = parse("""Name: Mariam Hassan
Phone: 01012345678
Email: mariam@example.com
Order: Chocolate birthday cake
Amount: 850 EGP
Paid: 300
Payment method: InstaPay
Due date: 2026-09-12
Notes: Write “Happy Birthday Salma”""")
        assertEquals("Mariam Hassan", result.customerName.value)
        assertEquals(85_000L, result.totalAmount.value?.minorUnits)
        assertEquals(30_000L, result.paidAmount.value?.minorUnits)
        assertEquals(PaymentMethod.InstaPay, result.paymentMethod.value?.method)
        assertEquals(LocalDate.of(2026, 9, 12), result.dueDate.value)
        assertTrue(result.blockingErrors.isEmpty())
    }

    @Test fun completeArabicTemplateAndArabicDigitsParse() {
        val result = parse("""الاسم： مريم حسن
رقم الهاتف: ٠١٠١٢٣٤٥٦٧٨
البريد الإلكتروني: mariam@example.com
الطلب: كعكة عيد ميلاد
المبلغ: ٨٥٠ جنيه
المبلغ المدفوع: ٣٠٠
طريقة الدفع: إنستاباي
تاريخ الاستحقاق: ٢٠٢٦-٠٩-١٢
ملاحظات: كتابة العبارة""")
        assertEquals(85_000L, result.totalAmount.value?.minorUnits)
        assertEquals(30_000L, result.paidAmount.value?.minorUnits)
        assertEquals(PaymentMethod.InstaPay, result.paymentMethod.value?.method)
        assertEquals(LocalDate.of(2026, 9, 12), result.dueDate.value)
    }

    @Test fun mixedLabelsLatinNumbersAndDifferentOrderWork() {
        val result = parse("Amount: 850\nالطلب: Cake\nName: Mariam")
        assertEquals("Cake", result.orderTitle.value)
        assertEquals(85_000L, result.totalAmount.value?.minorUnits)
        assertTrue(result.blockingErrors.isEmpty())
    }

    @Test fun missingOptionalFieldsAreNotErrors() {
        val result = parse("Name: Mariam\nOrder: Cake\nAmount: 850")
        assertEquals(ImportFieldState.Missing, result.phone.state)
        assertEquals(ImportFieldState.Missing, result.paidAmount.state)
        assertTrue(result.blockingErrors.isEmpty())
    }

    @Test fun missingRequiredAndEmptyRequiredFieldsAreBlocking() {
        val missing = parse("Phone: 010\nNotes: hello")
        assertEquals(3, missing.blockingErrors.count { it.code == "required_field_missing" })
        val empty = parse("Name: \nOrder: \nAmount:")
        assertEquals(3, empty.blockingErrors.count { it.code == "required_field_missing" })
    }

    @Test fun unknownLinesArePreserved() {
        val result = parse("Name: Mariam\nOrder: Cake\nAmount: 850\nDeliver after 5 PM")
        assertEquals(listOf("Deliver after 5 PM"), result.unrecognizedLines)
        assertTrue(result.warnings.any { it.code == "unrecognized_text" })
    }

    @Test fun indentedMultilineNotesArePreservedWithoutAbsorbingFields() {
        val result = parse("Name: M\nNotes: first line\n  second line\nAmount: 10\nOrder: Cake")
        assertEquals("first line\nsecond line", result.notes.value)
        assertEquals(1_000L, result.totalAmount.value?.minorUnits)
    }

    @Test fun identicalDuplicatesWarnAndConflictsAreAmbiguous() {
        val same = parse("Name: M\nName: M\nOrder: Cake\nAmount: 10")
        assertEquals(ImportFieldState.Recognized, same.customerName.state)
        assertTrue(same.warnings.any { it.code == "duplicate_identical" })
        val conflict = parse("Name: M\nOrder: Cake\nAmount: 10\nAmount: 20")
        assertEquals(ImportFieldState.Ambiguous, conflict.totalAmount.state)
        assertTrue(conflict.blockingErrors.any { it.code == "conflicting_duplicate" })
    }

    @Test fun integerDecimalsCurrencyPositionAndThousandsParseExactly() {
        listOf("850" to 85_000L, "850.00" to 85_000L, "EGP 850" to 85_000L,
            "850 EGP" to 85_000L, "1,250.50 EGP" to 125_050L, "١٬٢٥٠٫٥٠ جنيه" to 125_050L
        ).forEach { (amount, expected) -> assertEquals(amount, expected, parseMoney(amount).totalAmount.value?.minorUnits) }
    }

    @Test fun configuredCurrencyIsDefaultAndConflictIsVisible() {
        val defaulted = parseMoney("850")
        assertEquals("EGP", defaulted.totalAmount.value?.currencyCode)
        val conflict = parseMoney("USD 850")
        assertEquals("USD", conflict.totalAmount.value?.detectedCurrencyCode)
        assertTrue(conflict.warnings.any { it.code == "currency_conflict" })
    }

    @Test fun precisionNegativeAmbiguousCurrencyAndOverflowAreRejected() {
        listOf("10.001", "-10", "999999999999999999999", "10 USD EGP", "1,23,4")
            .forEach { assertNotEquals(it, ImportFieldState.Recognized, parseMoney(it).totalAmount.state) }
    }

    @Test fun paidMustBePositiveAndCanBeOverpaymentByCurrentLedgerRules() {
        assertEquals(ImportFieldState.Invalid, parse("Name:M\nOrder:O\nAmount:10\nPaid:0").paidAmount.state)
        assertEquals(ImportFieldState.Invalid, parse("Name:M\nOrder:O\nAmount:10\nPaid:-1").paidAmount.state)
        assertTrue(parse("Name:M\nOrder:O\nAmount:10\nPaid:20").blockingErrors.isEmpty())
        val forbidden = MessageImportParser.parse("Name:M\nOrder:O\nAmount:10\nPaid:20", egp.copy(allowOverpayment = false))
        assertTrue(forbidden.blockingErrors.any { it.code == "payment_exceeds_total" })
    }

    @Test fun paidWithoutMethodWarnsAboutFutureCashDefault() {
        val result = parse("Name:M\nOrder:O\nAmount:10\nPaid:5")
        assertTrue(result.warnings.any { it.code == "payment_method_will_default_to_cash" })
        assertEquals(ImportFieldState.Missing, result.paymentMethod.state)
    }

    @Test fun englishAndArabicPaymentMethodsMapToExistingEnum() {
        mapOf("Cash" to PaymentMethod.Cash, "Bank transfer" to PaymentMethod.BankTransfer,
            "InstaPay" to PaymentMethod.InstaPay, "Digital wallet" to PaymentMethod.DigitalWallet,
            "Other" to PaymentMethod.Other, "كاش" to PaymentMethod.Cash,
            "تحويل بنكي" to PaymentMethod.BankTransfer, "محفظة إلكترونية" to PaymentMethod.DigitalWallet,
            "أخرى" to PaymentMethod.Other
        ).forEach { (text, expected) ->
            assertEquals(text, expected, parse("Name:M\nOrder:O\nAmount:10\nPayment method:$text").paymentMethod.value?.method)
        }
    }

    @Test fun unknownPaymentMethodIsPreservedAsUnsupported() {
        val result = parse("Name:M\nOrder:O\nAmount:10\nPayment method:Cheque")
        assertEquals("Cheque", result.paymentMethod.input)
        assertEquals(ImportFieldState.Unsupported, result.paymentMethod.state)
    }

    @Test fun datesAreSafeAndNeverGuessed() {
        assertEquals(LocalDate.of(2026, 9, 12), parseDate("2026-09-12").dueDate.value)
        assertEquals(ImportFieldState.Invalid, parseDate("2026-02-30").dueDate.state)
        assertEquals(ImportFieldState.Ambiguous, parseDate("03/04/2026").dueDate.state)
        assertEquals(ImportFieldState.Ambiguous, parseDate("03/04").dueDate.state)
    }

    @Test fun crlfAndLfProduceEquivalentDrafts() {
        val lf = parse("Name:M\nOrder:O\nAmount:10")
        val crlf = parse("Name:M\r\nOrder:O\r\nAmount:10")
        assertEquals(lf.customerName.value, crlf.customerName.value)
        assertEquals(lf.totalAmount.value, crlf.totalAmount.value)
    }

    @Test fun excessiveInputAndLineCountFailWithoutThrowing() {
        assertTrue(MessageImportParser.parse("x".repeat(101), egp.copy(maxMessageLength = 100)).blockingErrors.any { it.code == "message_too_long" })
        assertTrue(MessageImportParser.parse("x\nx\nx", egp.copy(maxLineCount = 2)).blockingErrors.any { it.code == "too_many_lines" })
    }

    @Test fun generatedTemplatesRoundTripThroughParser() {
        for (language in ImportTemplateLanguage.entries) {
            val template = generateOrderRequestTemplate(language, "Mariam Studio")
            val result = MessageImportParser.parse(template, egp)
            assertEquals(ImportFieldState.Missing, result.customerName.state)
            assertEquals(ImportFieldState.Missing, result.orderTitle.state)
            assertEquals(ImportFieldState.Missing, result.totalAmount.state)
            assertTrue(template.contains("Mariam Studio"))
        }
    }

    @Test fun malformedArbitraryTextNeverThrowsOrEchoesSensitiveDataInIssues() {
        val secret = "mariam@example.com 01012345678 <script>alert(1)</script>"
        val result = MessageImportParser.parse(secret, egp)
        assertEquals(listOf(secret), result.unrecognizedLines)
        assertTrue(result.issues.none { it.code.contains("mariam") || it.code.contains("010") })
    }

    private fun parse(text: String) = MessageImportParser.parse(text, egp)
    private fun parseMoney(value: String) = parse("Name:M\nOrder:O\nAmount:$value")
    private fun parseDate(value: String) = parse("Name:M\nOrder:O\nAmount:10\nDue date:$value")
}
