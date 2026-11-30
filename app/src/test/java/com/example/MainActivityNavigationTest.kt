package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `pixieApp preserves active route across state restoration`() {
        val restorationTester = StateRestorationTester(composeTestRule)
        lateinit var currentHasRoadmapRoute: () -> Boolean

        restorationTester.setContent {
            val navController = rememberNavController()
            currentHasRoadmapRoute = {
                navController.currentDestination?.hasRoute<AppRoute.Roadmap>() == true
            }
            PixieApp(navController = navController)
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("header_view_roadmap_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue("Expected Roadmap route after clicking roadmap button", currentHasRoadmapRoute())
        composeTestRule.onNodeWithTag("roadmap_back_button").assertIsDisplayed()

        // Simulate process recreation / configuration change state restoration
        restorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()

        assertTrue("Expected Roadmap route to survive state restoration", currentHasRoadmapRoute())
        composeTestRule.onNodeWithTag("roadmap_back_button").assertIsDisplayed()
    }

    @Test
    fun `roadmap back button returns to menu`() {
        composeTestRule.setContent {
            PixieApp()
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("header_view_roadmap_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("roadmap_back_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("header_view_roadmap_button").assertIsDisplayed()
    }
}
