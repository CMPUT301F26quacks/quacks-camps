package com.example.quackapp

import com.example.quackapp.Controller.UserProfileValidator
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Unit tests for profile information validation.
 *
 * Supports US 01.07.03.
 */
class UserProfileValidatorTest {

    @Test
    fun validNameAccepted() {
        assertNull(
            UserProfileValidator.validateName("Test User")
        )
    }

    @Test
    fun emptyNameRejected() {
        assertNotNull(
            UserProfileValidator.validateName("")
        )
    }

    @Test
    fun whitespaceNameRejected() {
        assertNotNull(
            UserProfileValidator.validateName("   ")
        )
    }

    @Test
    fun validPhoneNumberAccepted() {
        assertNull(
            UserProfileValidator.validatePhoneNumber("7805551234")
        )
    }

    @Test
    fun formattedPhoneNumberAccepted() {
        assertNull(
            UserProfileValidator.validatePhoneNumber("(780) 555-1234")
        )
    }

    @Test
    fun shortPhoneNumberRejected() {
        assertNotNull(
            UserProfileValidator.validatePhoneNumber("780555")
        )
    }

    @Test
    fun longPhoneNumberRejected() {
        assertNotNull(
            UserProfileValidator.validatePhoneNumber("17805551234")
        )
    }

    @Test
    fun phoneNumberWithLettersRejected() {
        assertNotNull(
            UserProfileValidator.validatePhoneNumber("7805551234abc")
        )
    }

    @Test
    fun emptyPhoneNumberRejected() {
        assertNotNull(
            UserProfileValidator.validatePhoneNumber("")
        )
    }
}