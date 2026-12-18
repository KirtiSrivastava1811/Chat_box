package com.example.myapplicationto

import androidx.compose.ui.test.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.myapplicationto.ui.theme.MyApplicationToTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LoginFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test fun smallPhoneAcceptsPastedNumberWithKeyboardOpen() {
        var submitted = ""
        compose.setContent {
            MyApplicationToTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                    Box(Modifier.size(320.dp, 440.dp)) {
                        LoginScreen(onContinue = { submitted = it })
                    }
                }
            }
        }
        compose.onNodeWithText("Mobile number").performScrollTo().performClick()
            .performTextInput("+91 98765 43210")
        compose.onNodeWithText("Continue").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals("9876543210", submitted) }
    }

    @Test fun shortNumberDoesNotRequestSms() {
        var submitted = ""
        compose.setContent {
            MyApplicationToTheme { LoginScreen(onContinue = { submitted = it }) }
        }
        compose.onNodeWithText("Mobile number").performTextInput("123")
        compose.onNodeWithText("Continue").performClick()
        compose.onNodeWithText("Enter a valid 10-digit phone number").assertExists()
        compose.runOnIdle { assertEquals("", submitted) }
    }

    @Test fun onlySixDigitsCanReachVerificationCallback() {
        var submitted = ""
        compose.setContent {
            MyApplicationToTheme {
                OtpScreen(phoneNumber = "0000000000", onBack = {}, onVerify = { submitted = it })
            }
        }
        val field = compose.onNodeWithText("Verification code")
        field.performTextInput("12a345")
        compose.onNodeWithText("Verify").assertIsNotEnabled()
        field.performTextInput("6")
        compose.onNodeWithText("Verify").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals("123456", submitted) }
        compose.onNodeWithText("Resend code").performClick()
        compose.onNodeWithText("Verify").assertIsNotEnabled()
    }
}
