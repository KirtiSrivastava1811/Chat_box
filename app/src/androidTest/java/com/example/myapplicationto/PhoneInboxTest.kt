package com.example.myapplicationto

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.*
import com.example.myapplicationto.ui.theme.MyApplicationToTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PhoneInboxTest {
    @get:Rule val ui = createComposeRule()
    private val chat = ChatPreview("one", "Long display name for the narrow phone test", "Open conversation", "19:08")
    private var selected = ""
    private var reads = 0

    private fun show(width: Int, height: Int, hidden: Boolean = false) {
        ui.setContent {
            val context = LocalContext.current
            val preferences = remember {
                ChatPreferences(context, "ui-test-inbox").apply { this["hide"] = if (hidden) "yes" else "" }
            }
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                MyApplicationToTheme {
                    Box(Modifier.size(width.dp, height.dp)) {
                        ChatList(prefs = preferences, archived = false, chats = listOf(chat),
                            onConnect = {}, filter = "All", preview = { reads++; "Latest message" },
                            onChatClick = { selected = it.id })
                    }
                }
            }
        }
    }

    @Test fun narrowRowOpensCorrectConversation() {
        show(320, 480)
        ui.waitForIdle()
        ui.onNodeWithText("19:08").assertIsDisplayed()
        ui.onNodeWithText("Latest message").assertIsDisplayed().performClick()
        ui.runOnIdle { assertEquals(chat.id, selected) }
    }

    @Test fun shortWindowRespectsHiddenPreviews() {
        show(480, 240, hidden = true)
        ui.onNodeWithText("Private chat").assertIsDisplayed()
        ui.runOnIdle { assertEquals(0, reads) }
    }
}
