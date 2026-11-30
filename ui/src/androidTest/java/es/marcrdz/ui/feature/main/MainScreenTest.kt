package es.marcrdz.ui.feature.main

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import es.marcrdz.domain.models.Coordinates
import es.marcrdz.domain.models.Fail
import es.marcrdz.domain.models.Location
import es.marcrdz.domain.models.Login
import es.marcrdz.domain.models.Moment
import es.marcrdz.domain.models.Name
import es.marcrdz.domain.models.Picture
import es.marcrdz.domain.models.Street
import es.marcrdz.domain.models.TimeZone
import es.marcrdz.domain.models.User
import es.marcrdz.presentation.handlers.MainData
import es.marcrdz.presentation.handlers.MainEvent
import es.marcrdz.presentation.handlers.MainEventHandler
import es.marcrdz.presentation.models.BackgroundState
import es.marcrdz.presentation.models.FailState
import es.marcrdz.presentation.models.ScreenState
import es.marcrdz.presentation.models.UIState
import es.marcrdz.ui.R
import es.marcrdz.ui.theme.RandomUserAppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class MainScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyUsersList_displaysNoDataPlaceholder() {
        val viewModel = MainViewModel(
            FakeMainEventHandler(
                onInit = { flowOf(ScreenState(MainData(users = emptyList()))) }
            )
        )

        composeRule.setContent {
            RandomUserAppTheme {
                MainScreen(viewModel = viewModel, modifier = Modifier)
            }
        }

        composeRule.onNodeWithText("No Data").assertIsDisplayed()
    }

    @Test
    fun populatedUsersList_displaysUsers_andClickingUserOpensDetailSheet() {
        val user = testUser()
        val viewModel = MainViewModel(
            FakeMainEventHandler(
                onInit = { flowOf(ScreenState(MainData(users = listOf(user)))) },
                onEvent = { event ->
                    when (event) {
                        is MainEvent.OnUserSelected -> flowOf(ScreenState(MainData(selectedUser = event.user)))
                        else -> flowOf()
                    }
                }
            )
        )

        composeRule.setContent {
            RandomUserAppTheme {
                MainScreen(viewModel = viewModel, modifier = Modifier)
            }
        }

        composeRule.onNodeWithText("No Data").assertDoesNotExist()
        composeRule.onNodeWithText("Ms Jane Doe").assertIsDisplayed()
        composeRule.onNodeWithText("janedoe").assertIsDisplayed()
        composeRule.onNodeWithText("ES").assertIsDisplayed()

        composeRule.onNodeWithText("Ms Jane Doe").performClick()

        composeRule.onNodeWithText("Doe, Jane").assertIsDisplayed()
        composeRule.onNodeWithText("jane.doe@example.com").assertIsDisplayed()
        composeRule.onNodeWithText("555-0100").assertIsDisplayed()
        composeRule.onNodeWithText("Main St, 123").assertIsDisplayed()
        composeRule.onNodeWithText("28001").assertIsDisplayed()
        composeRule.onNodeWithText("Madrid, Madrid, Spain").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Email Button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Phone Button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Google Maps Button").assertIsDisplayed()
    }

    @Test
    fun loadingState_showsAndHidesLoadingDialog() {
        val initFlow = MutableSharedFlow<UIState<MainData>>(replay = 1)
        val viewModel = MainViewModel(
            FakeMainEventHandler(onInit = { initFlow })
        )

        composeRule.setContent {
            RandomUserAppTheme {
                MainScreen(viewModel = viewModel, modifier = Modifier)
            }
        }

        initFlow.tryEmit(BackgroundState.Loading)
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()

        initFlow.tryEmit(BackgroundState.Idle)
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertDoesNotExist()
    }

    @Test
    fun failState_displaysSnackbarAndRetryReloadsUsers() {
        val user = testUser()
        var retried = false
        val viewModel = MainViewModel(
            FakeMainEventHandler(
                onInit = { flowOf(FailState(Fail.Network)) },
                onEvent = { event ->
                    if (event is MainEvent.RetryOnError) {
                        retried = true
                        flowOf(
                            FailState(null),
                            ScreenState(MainData(users = listOf(user)))
                        )
                    } else {
                        flowOf()
                    }
                }
            )
        )

        composeRule.setContent {
            RandomUserAppTheme {
                MainScreen(viewModel = viewModel, modifier = Modifier)
            }
        }

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val errorMessage = context.getString(R.string.something_went_wrong)
        val retryLabel = context.getString(R.string.retry)

        composeRule.onNodeWithText(errorMessage).assertIsDisplayed()
        composeRule.onNodeWithText(retryLabel).performClick()

        assertTrue(retried)
        composeRule.onNodeWithText("Ms Jane Doe").assertIsDisplayed()
    }

    private class FakeMainEventHandler(
        private val onInit: suspend () -> Flow<UIState<MainData>>,
        private val onEvent: suspend (MainEvent) -> Flow<UIState<MainData>> = { flowOf() }
    ) : MainEventHandler {
        override suspend fun handleInit(): Flow<UIState<MainData>> = onInit()
        override suspend fun handleEvent(event: MainEvent): Flow<UIState<MainData>> = onEvent(event)
    }

    private fun testUser(): User = User(
        gender = "female",
        name = Name(title = "Ms", first = "Jane", last = "Doe"),
        location = Location(
            street = Street(number = 123, name = "Main St"),
            city = "Madrid",
            state = "Madrid",
            country = "Spain",
            postcode = "28001",
            coordinates = Coordinates(latitude = 40.4168, longitude = -3.7038),
            timezone = TimeZone(offset = "+1:00", description = "Madrid")
        ),
        email = "jane.doe@example.com",
        login = Login(
            uuid = "uuid-1",
            username = "janedoe",
            password = "secret",
            salt = "salt",
            md5 = "md5",
            sha1 = "sha1",
            sha256 = "sha256"
        ),
        dob = Moment(date = Date(0L), age = 30),
        registered = Moment(date = Date(0L), age = 5),
        phone = "555-0100",
        cell = "555-0101",
        id = "DNI" to "12345678A",
        picture = Picture(large = "large.jpg", medium = "medium.jpg", thumbnail = "thumb.jpg"),
        nat = "ES"
    )
}
