package com.rietalgharib.ordernest.importing

const val MaxSharedTextLength = 20_000

enum class IncomingShareRejection { WrongAction, WrongMimeType, MissingText, BlankText, TooLong }

sealed interface IncomingShareValidation {
    data class Accepted(val text: String) : IncomingShareValidation
    data class Rejected(val reason: IncomingShareRejection) : IncomingShareValidation
}

fun validateIncomingShare(action: String?, mimeType: String?, text: CharSequence?): IncomingShareValidation {
    if (action != "android.intent.action.SEND") return IncomingShareValidation.Rejected(IncomingShareRejection.WrongAction)
    if (!mimeType.equals("text/plain", ignoreCase = true)) return IncomingShareValidation.Rejected(IncomingShareRejection.WrongMimeType)
    val value = text?.toString() ?: return IncomingShareValidation.Rejected(IncomingShareRejection.MissingText)
    if (value.isBlank()) return IncomingShareValidation.Rejected(IncomingShareRejection.BlankText)
    if (value.length > MaxSharedTextLength) return IncomingShareValidation.Rejected(IncomingShareRejection.TooLong)
    return IncomingShareValidation.Accepted(value)
}
