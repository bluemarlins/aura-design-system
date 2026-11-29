package io.github.bluemarlins.aura.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import io.github.bluemarlins.aura.foundation.theme.AuraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Behaviors added while aligning the components with their specs (spec SSOT review). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp")
class SpecAlignmentBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `slider exposes its value and range to accessibility services`() {
        var value by mutableFloatStateOf(0.25f)
        composeTestRule.setContent {
            AuraTheme { AuraSlider(value = value, onValueChange = { value = it }, steps = 3) }
        }

        composeTestRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(current = 0.25f, range = 0f..1f, steps = 3),
                ),
            )
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.75f) }
        composeTestRule.waitForIdle()
        assertEquals(0.75f, value, 0.001f)
    }

    @Test
    fun `display-only checkbox and switch still announce role and state`() {
        composeTestRule.setContent {
            AuraTheme {
                androidx.compose.foundation.layout.Column {
                    AuraCheckbox(checked = true, onCheckedChange = null)
                    AuraSwitch(checked = false, onCheckedChange = null)
                }
            }
        }

        composeTestRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox) and
                SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On),
        ).assertExists()
        composeTestRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch) and
                SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off),
        ).assertExists()
    }

    @Test
    fun `badge content description replaces the bare count`() {
        composeTestRule.setContent {
            AuraTheme { AuraBadge(count = 3, contentDescription = "3 unread") }
        }
        composeTestRule.onNodeWithContentDescription("3 unread").assertExists()
        composeTestRule.onNodeWithText("3").assertDoesNotExist()
    }

    @Test
    fun `date picker day cells are selectable radio buttons announced with the full date`() {
        composeTestRule.setContent {
            AuraTheme {
                AuraDateTimePicker(selectedYear = 2026, selectedMonth = 11, selectedDay = 15, onDateChange = { _, _, _ -> })
            }
        }
        composeTestRule.onNode(hasContentDescription("2026-11-15")).assertIsSelected()
        composeTestRule.onNode(
            hasContentDescription("2026-11-14") and SemanticsMatcher.expectValue(SemanticsProperties.Selected, false),
        ).assertExists()
    }

    @Test
    fun `minute stepper snaps to the five minute grid`() {
        assertEquals(10, stepMinute(7, 1))
        assertEquals(5, stepMinute(7, -1))
        assertEquals(0, stepMinute(55, 1))
        assertEquals(55, stepMinute(0, -1))
        assertEquals(15, stepMinute(10, 1))
    }

    @Test
    fun `list item merges its texts into one selectable button`() {
        var clicks = 0
        composeTestRule.setContent {
            AuraTheme {
                AuraListItem(headline = "Account", supportingText = "Primary", selected = true, onClick = { clicks++ })
            }
        }
        val row = composeTestRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button),
        )
        row.assertIsSelected()
        row.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `bottom sheet shows content and its scrim dismisses`() {
        var visible by mutableStateOf(true)
        var dismissed = false
        composeTestRule.setContent {
            AuraTheme {
                Box(Modifier.fillMaxSize()) {
                    AuraBottomSheet(
                        visible = visible,
                        onDismissRequest = {
                            dismissed = true
                            visible = false
                        },
                    ) {
                        AuraText("Quick log")
                    }
                }
            }
        }

        composeTestRule.onNodeWithText("Quick log").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Dismiss").performClick()
        composeTestRule.waitForIdle()
        assertTrue(dismissed)
        composeTestRule.mainClock.advanceTimeBy(2_000)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Quick log").assertDoesNotExist()
    }

    @Test
    fun `bottom sheet handle offers a dismiss accessibility action`() {
        var dismissed = false
        composeTestRule.setContent {
            AuraTheme {
                AuraBottomSheet(visible = true, onDismissRequest = { dismissed = true }) { AuraText("Filters") }
            }
        }
        val handle = composeTestRule.onNodeWithContentDescription("Drag handle")
        val actions = handle.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertTrue(actions.any { it.label == "Dismiss" })
        assertFalse(dismissed)
        actions.first { it.label == "Dismiss" }.action()
        assertTrue(dismissed)
    }

    @Test
    fun `read-only text field keeps error semantics but announces its label`() {
        composeTestRule.setContent {
            AuraTheme {
                AuraTextField(value = "42", onValueChange = {}, label = "Amount", errorText = "Too high", readOnly = true)
            }
        }
        composeTestRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Error) and
                SemanticsMatcher("merges label") { node ->
                    node.config.getOrElseNullable(SemanticsProperties.Text) { null }
                        ?.any { it.text == "Amount" } == true
                },
        ).assertExists()
    }
}
