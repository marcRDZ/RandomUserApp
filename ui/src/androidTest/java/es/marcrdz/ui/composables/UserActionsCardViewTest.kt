package es.marcrdz.ui.composables

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import es.marcrdz.domain.models.Coordinates
import es.marcrdz.domain.models.Location
import es.marcrdz.domain.models.Street
import es.marcrdz.domain.models.TimeZone
import es.marcrdz.ui.theme.RandomUserAppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserActionsCardViewTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun displaysDistinctActionButtons_andHandlesMissingMapsAppSafely() {
        composeRule.setContent {
            RandomUserAppTheme {
                UserActionsCardView(
                    email = "jane.doe@example.com",
                    phone = "555-0100",
                    location = Location(
                        street = Street(number = 123, name = "Main St"),
                        city = "Madrid",
                        state = "Madrid",
                        country = "Spain",
                        postcode = "28001",
                        coordinates = Coordinates(latitude = 40.4168, longitude = -3.7038),
                        timezone = TimeZone(offset = "+1:00", description = "Madrid")
                    )
                )
            }
        }

        composeRule.onNodeWithContentDescription("Email Button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Phone Button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Google Maps Button")
            .assertIsDisplayed()
            .performClick()
    }
}
