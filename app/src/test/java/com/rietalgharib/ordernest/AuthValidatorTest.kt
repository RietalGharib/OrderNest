package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.auth.AuthValidator
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {
    @Test fun validCredentialsPassValidation() {
        assertNull(AuthValidator.emailError("hello@example.com"))
        assertNull(AuthValidator.passwordError("correct-horse"))
        assertNull(AuthValidator.confirmationError("correct-horse", "correct-horse"))
    }

    @Test fun invalidCredentialsReturnHelpfulErrors() {
        assertNotNull(AuthValidator.emailError("not-an-email"))
        assertNotNull(AuthValidator.passwordError("short"))
        assertNotNull(AuthValidator.confirmationError("one-password", "another-password"))
    }
}
