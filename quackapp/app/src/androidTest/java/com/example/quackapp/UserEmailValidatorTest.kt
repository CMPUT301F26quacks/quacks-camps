package com.example.quackapp

import com.example.quackapp.Controller.UserProfileValidator
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Tests Android-based email validation.
 *
 * Supports US 01.07.03.
 */
class UserEmailValidatorTest {

    @Test
    fun validEmailAccepted() {
        assertNull(
            UserProfileValidator.validateEmail("user@example.com")
        )
    }

    @Test
    fun emptyEmailRejected() {
        assertNotNull(
            UserProfileValidator.validateEmail("")
        )
    }

    @Test
    fun invalidEmailRejected() {
        assertNotNull(
            UserProfileValidator.validateEmail("invalid-email")
        )
    }

    @Test
    fun surroundingWhitespaceAccepted() {
        assertNull(
            UserProfileValidator.validateEmail(" user@example.com ")
        )
    }

    @Test
    fun missingDomainRejected() {
        assertNotNull(
            UserProfileValidator.validateEmail("user@")
        )
    }
}