package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.validation.ValidationResult
import com.example.finalprojectgroup4.validation.Validators
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for the login validators (email format, password not empty).
 * They run on the computer, no emulator needed.
 *
 * Kind: unit test class. Owner: Track C (Vraj).
 */
class AuthValidatorsTest {

    private val emailRequired = ValidationResult.Error(R.string.error_email_required)
    private val emailInvalid = ValidationResult.Error(R.string.error_email_invalid)
    private val passwordRequired = ValidationResult.Error(R.string.error_password_required)

    @Test
    fun emailBlankIsRequiredError() {
        assertEquals(emailRequired, Validators.validateEmail(""))
        assertEquals(emailRequired, Validators.validateEmail("   "))
    }

    @Test
    fun emailWithoutValidShapeIsInvalidError() {
        listOf("plain", "no-at.com", "@nouser.com", "user@", "user@domain", "user@@domain.com", "us er@domain.com")
            .forEach { assertEquals(it, emailInvalid, Validators.validateEmail(it)) }
    }

    @Test
    fun validEmailIsSuccess() {
        listOf("a@b.co", "first.last@school.ca", "name+tag@mail.example.com")
            .forEach { assertEquals(it, ValidationResult.Success, Validators.validateEmail(it)) }
    }

    @Test
    fun emailSurroundingSpacesAreIgnored() {
        assertEquals(ValidationResult.Success, Validators.validateEmail("  a@b.co  "))
    }

    @Test
    fun passwordEmptyIsError() {
        assertEquals(passwordRequired, Validators.validatePassword(""))
    }

    @Test
    fun passwordWithAnyCharactersIsSuccess() {
        assertEquals(ValidationResult.Success, Validators.validatePassword("x"))
        assertEquals(ValidationResult.Success, Validators.validatePassword("   "))
    }
}
