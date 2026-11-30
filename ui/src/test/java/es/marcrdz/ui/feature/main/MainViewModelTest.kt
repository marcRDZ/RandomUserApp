package es.marcrdz.ui.feature.main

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
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Date

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @MockK
    lateinit var handler: MainEventHandler

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init collects handleInit and updates screenState on success`() = runTest {
        val users = listOf(testUser(uuid = "u1"))
        coEvery { handler.handleInit() } returns flowOf(
            FailState(null),
            BackgroundState.Loading,
            BackgroundState.Idle,
            ScreenState(MainData(users = users))
        )

        val viewModel = MainViewModel(handler)
        advanceUntilIdle()

        assertEquals(BackgroundState.Idle, viewModel.backgroundState.value)
        assertNull(viewModel.failState.value)
        assertEquals(MainData(users = users, selectedUser = null), viewModel.screenState.value)
        coVerify(exactly = 1) { handler.handleInit() }
    }

    @Test
    fun `init collects handleInit and sets failState on failure`() = runTest {
        coEvery { handler.handleInit() } returns flowOf(
            FailState(null),
            BackgroundState.Loading,
            BackgroundState.Idle,
            FailState(Fail.Network)
        )

        val viewModel = MainViewModel(handler)
        advanceUntilIdle()

        assertEquals(BackgroundState.Idle, viewModel.backgroundState.value)
        assertTrue(viewModel.failState.value is Fail.Network)
        assertEquals(MainData(users = emptyList(), selectedUser = null), viewModel.screenState.value)
    }

    @Test
    fun `init reflects BackgroundState Loading until Idle is emitted`() = runTest {
        val initFlow = MutableSharedFlow<UIState<MainData>>()
        coEvery { handler.handleInit() } returns initFlow

        val viewModel = MainViewModel(handler)
        advanceUntilIdle()
        assertEquals(BackgroundState.Idle, viewModel.backgroundState.value)

        initFlow.emit(BackgroundState.Loading)
        advanceUntilIdle()
        assertEquals(BackgroundState.Loading, viewModel.backgroundState.value)

        initFlow.emit(BackgroundState.Idle)
        advanceUntilIdle()
        assertEquals(BackgroundState.Idle, viewModel.backgroundState.value)
    }

    @Test
    fun `onEvent OnUserSelected sets and clears selectedUser while preserving users`() = runTest {
        val users = listOf(testUser(uuid = "u1"), testUser(uuid = "u2"))
        val selected = users.first()
        coEvery { handler.handleInit() } returns flowOf(ScreenState(MainData(users = users)))
        coEvery { handler.handleEvent(MainEvent.OnUserSelected(selected)) } returns flowOf(
            ScreenState(MainData(selectedUser = selected))
        )
        coEvery { handler.handleEvent(MainEvent.OnUserSelected(null)) } returns flowOf(
            ScreenState(MainData(selectedUser = null))
        )

        val viewModel = MainViewModel(handler)
        advanceUntilIdle()

        viewModel.onEvent(MainEvent.OnUserSelected(selected))
        advanceUntilIdle()
        assertEquals(users, viewModel.screenState.value.users)
        assertEquals(selected, viewModel.screenState.value.selectedUser)

        viewModel.onEvent(MainEvent.OnUserSelected(null))
        advanceUntilIdle()
        assertEquals(users, viewModel.screenState.value.users)
        assertNull(viewModel.screenState.value.selectedUser)
    }

    @Test
    fun `onEvent RefreshOnSwipe replaces screenState with refreshed users`() = runTest {
        val initialUsers = listOf(testUser(uuid = "u1"))
        val refreshedUsers = listOf(testUser(uuid = "u2"))
        coEvery { handler.handleInit() } returns flowOf(
            ScreenState(MainData(users = initialUsers, selectedUser = initialUsers.first()))
        )
        coEvery { handler.handleEvent(MainEvent.RefreshOnSwipe) } returns flowOf(
            FailState(null),
            BackgroundState.Loading,
            BackgroundState.Idle,
            ScreenState(MainData(users = refreshedUsers))
        )

        val viewModel = MainViewModel(handler)
        advanceUntilIdle()

        viewModel.onEvent(MainEvent.RefreshOnSwipe)
        advanceUntilIdle()

        assertEquals(BackgroundState.Idle, viewModel.backgroundState.value)
        assertNull(viewModel.failState.value)
        assertEquals(MainData(users = refreshedUsers, selectedUser = null), viewModel.screenState.value)
    }

    @Test
    fun `onEvent RetryOnError clears failState and updates users on success`() = runTest {
        val recoveredUsers = listOf(testUser(uuid = "u3"))
        coEvery { handler.handleInit() } returns flowOf(FailState(Fail.Unknown))
        coEvery { handler.handleEvent(MainEvent.RetryOnError) } returns flowOf(
            FailState(null),
            BackgroundState.Loading,
            BackgroundState.Idle,
            ScreenState(MainData(users = recoveredUsers))
        )

        val viewModel = MainViewModel(handler)
        advanceUntilIdle()
        assertTrue(viewModel.failState.value is Fail.Unknown)

        viewModel.onEvent(MainEvent.RetryOnError)
        advanceUntilIdle()

        assertNull(viewModel.failState.value)
        assertEquals(MainData(users = recoveredUsers, selectedUser = null), viewModel.screenState.value)
    }

    private fun testUser(uuid: String): User = User(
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
            uuid = uuid,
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
