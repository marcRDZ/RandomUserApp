package es.marcrdz.ui.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import es.marcrdz.domain.models.Coordinates
import es.marcrdz.domain.models.Location
import es.marcrdz.domain.models.Login
import es.marcrdz.domain.models.Moment
import es.marcrdz.domain.models.Name
import es.marcrdz.domain.models.Picture
import es.marcrdz.domain.models.Street
import es.marcrdz.domain.models.TimeZone
import es.marcrdz.domain.models.User
import es.marcrdz.ui.theme.RandomUserAppTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class UserCardViewTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun longUserName_wrapsInsteadOfSqueezingUserPhoto() {
        val user = User(
            gender = "female",
            name = Name(title = "Mademoiselle", first = "Sybille", last = "Nguyen"),
            location = Location(
                street = Street(number = 1, name = "Rue Test"),
                city = "Geneva",
                state = "Geneva",
                country = "Switzerland",
                postcode = "1200",
                coordinates = Coordinates(latitude = 46.2044, longitude = 6.1432),
                timezone = TimeZone(offset = "+1:00", description = "Zurich")
            ),
            email = "sybille.nguyen@example.com",
            login = Login(
                uuid = "uuid-long",
                username = "tinymeercat490",
                password = "pw",
                salt = "s",
                md5 = "m",
                sha1 = "s1",
                sha256 = "s256"
            ),
            dob = Moment(date = Date(0L), age = 28),
            registered = Moment(date = Date(0L), age = 4),
            phone = "555-0100",
            cell = "555-0101",
            id = "AVS" to "123",
            picture = Picture(large = "l", medium = "m", thumbnail = "t"),
            nat = "CH"
        )

        composeRule.setContent {
            RandomUserAppTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    UserCardView(user = user)
                }
            }
        }

        val nameNode = composeRule.onNodeWithText(
            "Mademoiselle Sybille Nguyen",
            useUnmergedTree = true
        )
        val photoNode = composeRule.onNodeWithContentDescription(
            "tinymeercat490 photo",
            useUnmergedTree = true
        )

        nameNode.assertIsDisplayed()
        photoNode.assertIsDisplayed().assertWidthIsEqualTo(128.dp)

        val nameBounds = nameNode.getBoundsInRoot()
        val photoBounds = photoNode.getBoundsInRoot()
        assertTrue(
            "Expected wrapped name (${nameBounds.right}) to stay left of photo (${photoBounds.left})",
            nameBounds.right <= photoBounds.left
        )
    }
}
