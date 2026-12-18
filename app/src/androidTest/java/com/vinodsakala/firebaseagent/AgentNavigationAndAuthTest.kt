package com.vinodsakala.firebaseagent


import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.vinodsakala.firebaseagent.core.theme.FirebaseAgentTheme
import com.vinodsakala.firebaseagent.feature.auth.AuthScreen
import com.vinodsakala.firebaseagent.feature.auth.AuthUiState
import com.vinodsakala.firebaseagent.feature.home.AgentDrawerScaffold
import com.vinodsakala.firebaseagent.feature.home.AgentFeature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AgentNavigationAndAuthTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun authScreen_togglesBetweenLoginAndRegister_andSubmits() {
        var submittedEmail = ""
        var registeredName = ""

        composeTestRule.setContent {
            FirebaseAgentTheme {
                AuthScreen(
                    uiState = AuthUiState(),
                    onLoginClick = { email, _ -> submittedEmail = email },
                    onRegisterClick = { name, email, _ ->
                        registeredName = name
                        submittedEmail = email
                    }
                )
            }
        }

        // Verify initial Login state
        composeTestRule.onNodeWithText("Welcome Back").assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_name").assertDoesNotExist()

        // Switch to Register mode
        composeTestRule.onNodeWithTag("btn_toggle_auth_mode").performClick()
        composeTestRule.onNodeWithText("Create AI Account").assertIsDisplayed()

        // Fill form and submit
        composeTestRule.onNodeWithTag("input_name").performTextInput("Alex Dev")
        composeTestRule.onNodeWithTag("input_email").performTextInput("alex@example.com")
        composeTestRule.onNodeWithTag("input_password").performTextInput("Secret123")
        composeTestRule.onNodeWithTag("btn_auth_submit").performClick()

        assertEquals("Alex Dev", registeredName)
        assertEquals("alex@example.com", submittedEmail)
    }

    @Test
    fun drawerScaffold_opensMenu_switchesFeature_andTriggersVoiceFab() {
        var activeFeature = AgentFeature.CHATBOT
        var voiceTriggered = false

        composeTestRule.setContent {
            FirebaseAgentTheme {
                AgentDrawerScaffold(
                    userName = "Alex Dev",
                    userEmail = "alex@example.com",
                    selectedFeature = activeFeature,
                    isListeningVoice = false,
                    onFeatureSelected = { activeFeature = it },
                    onVoiceFabClick = { voiceTriggered = true },
                    onSignOutClick = {}
                ) {}
            }
        }

        // Open Navigation Drawer
        composeTestRule.onNodeWithTag("btn_open_drawer").performClick()
        composeTestRule.onNodeWithTag("drawer_item_TRAVEL_ADVISOR").assertIsDisplayed().performClick()

        assertEquals(AgentFeature.TRAVEL_ADVISOR, activeFeature)

        // Click Voice Assistant FAB
        composeTestRule.onNodeWithTag("fab_voice_assistant").performClick()
        assertTrue(voiceTriggered)
    }
}