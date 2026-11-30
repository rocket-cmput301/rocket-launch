package com.example.rl_v1.ui

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.ui.theme.screens.CampsiteEditScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CampsiteEditScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test fun savingGivesTheNewName() {
        var saved: Campsite? = null
        composeRule.setContent { CampsiteEditScreen(hintonPines, onSave = { saved = it }, onCancel = {}) }

        // The first editable field is Name (its "Name" label is a separate Text above it).
        val nameField = composeRule.onAllNodes(hasSetTextAction())[0]
        nameField.performTextClearance()
        nameField.performTextInput("New Name")
        // The form is a LazyColumn, so scroll the list until the Save button is composed.
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Save"))
        composeRule.onNodeWithText("Save").performClick()

        assertEquals("New Name", saved?.name)
    }
}
