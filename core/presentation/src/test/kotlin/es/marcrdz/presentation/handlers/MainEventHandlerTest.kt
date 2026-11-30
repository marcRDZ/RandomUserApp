package es.marcrdz.presentation.handlers

import app.cash.turbine.test
import arrow.core.Either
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
import es.marcrdz.domain.usecases.UseCase
import es.marcrdz.presentation.models.BackgroundState
import es.marcrdz.presentation.models.FailState
import es.marcrdz.presentation.models.ScreenState
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifySequence
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import java.util.Date

class MainEventHandlerTest {

    @MockK
    lateinit var clearUsersUc: UseCase<Nothing, Boolean>

    @MockK
    lateinit var fetchUsersUc: UseCase<Nothing, List<User>>

    private val mainEventHandler: MainEventHandler by lazy {
        MainEventHandlerImpl(fetchUsersUc, clearUsersUc)
    }

    @Before
    fun setUp() = MockKAnnotations.init(this, relaxUnitFun = true)

    @Test
    fun `When handleOnInit is executed and fetchItems is successful, flow of data is returned`() =
        runTest {
            //given
            val users = listOf(testUser())
            coEvery { fetchUsersUc() } returns Either.Right(users)
            //when
            val result = mainEventHandler.handleInit()
            //then
            result.test {
                Assert.assertNull((awaitItem() as FailState).fail)
                Assert.assertTrue(awaitItem() is BackgroundState.Loading)
                Assert.assertTrue(awaitItem() is BackgroundState.Idle)
                val screenState = awaitItem() as ScreenState<MainData>
                Assert.assertEquals(MainData(users = users, selectedUser = null), screenState.data)
                awaitComplete()
            }
            coVerify(exactly = 1) { fetchUsersUc() }
        }

    @Test
    fun `When handleOnInit is executed and fetchItems is unsuccessful, flow of fail is returned`() =
        runTest {
            //given
            coEvery { fetchUsersUc() } returns Either.left(Fail.Unknown)
            //when
            val result = mainEventHandler.handleInit()
            //then
            result.test {
                Assert.assertNull((awaitItem() as FailState).fail)
                Assert.assertTrue(awaitItem() is BackgroundState.Loading)
                Assert.assertTrue(awaitItem() is BackgroundState.Idle)
                Assert.assertTrue((awaitItem() as FailState).fail is Fail.Unknown)
                awaitComplete()
            }
            coVerify(exactly = 1) { fetchUsersUc() }
        }

    @Test
    fun `When handleOnEvent is executed for RetryOnError and fetchItems is successful, flow of data is returned`() =
        runTest {
            //given
            val users = listOf(testUser())
            coEvery { fetchUsersUc() } returns Either.Right(users)
            //when
            val result = mainEventHandler.handleEvent(MainEvent.RetryOnError)
            //then
            result.test {
                Assert.assertNull((awaitItem() as FailState).fail)
                Assert.assertTrue(awaitItem() is BackgroundState.Loading)
                Assert.assertTrue(awaitItem() is BackgroundState.Idle)
                val screenState = awaitItem() as ScreenState<MainData>
                Assert.assertEquals(MainData(users = users, selectedUser = null), screenState.data)
                awaitComplete()
            }
            coVerify(exactly = 1) { fetchUsersUc() }
        }

    @Test
    fun `When handleOnEvent is executed for RetryOnError and fetchItems is unsuccessful, flow of data is returned`() =
        runTest {
            //given
            coEvery { fetchUsersUc() } returns Either.left(Fail.Unknown)
            //when
            val result = mainEventHandler.handleEvent(MainEvent.RetryOnError)
            //then
            result.test {
                Assert.assertNull((awaitItem() as FailState).fail)
                Assert.assertTrue(awaitItem() is BackgroundState.Loading)
                Assert.assertTrue(awaitItem() is BackgroundState.Idle)
                Assert.assertTrue((awaitItem() as FailState).fail is Fail.Unknown)
                awaitComplete()
            }
            coVerify(exactly = 1) { fetchUsersUc() }
        }

    @Test
    fun `When handleOnEvent is executed for RefreshOnSwipe and fetchItems is successful, flow of data is returned`() =
        runTest {
            //given
            val users = listOf(testUser())
            coEvery { clearUsersUc() } returns Either.Right(true)
            coEvery { fetchUsersUc() } returns Either.Right(users)
            //when
            val result = mainEventHandler.handleEvent(MainEvent.RefreshOnSwipe)
            //then
            result.test {
                Assert.assertNull((awaitItem() as FailState).fail)
                Assert.assertTrue(awaitItem() is BackgroundState.Loading)
                Assert.assertTrue(awaitItem() is BackgroundState.Idle)
                val screenState = awaitItem() as ScreenState<MainData>
                Assert.assertEquals(MainData(users = users, selectedUser = null), screenState.data)
                awaitComplete()
            }
            coVerifySequence {
                clearUsersUc()
                fetchUsersUc()
            }
        }

    @Test
    fun `When handleOnEvent is executed for RefreshOnSwipe and clearUsers fails, fetchItems still executes and returns data`() =
        runTest {
            //given
            val users = listOf(testUser())
            coEvery { clearUsersUc() } returns Either.left(Fail.Unknown)
            coEvery { fetchUsersUc() } returns Either.Right(users)
            //when
            val result = mainEventHandler.handleEvent(MainEvent.RefreshOnSwipe)
            //then
            result.test {
                Assert.assertNull((awaitItem() as FailState).fail)
                Assert.assertTrue(awaitItem() is BackgroundState.Loading)
                Assert.assertTrue(awaitItem() is BackgroundState.Idle)
                val screenState = awaitItem() as ScreenState<MainData>
                Assert.assertEquals(MainData(users = users, selectedUser = null), screenState.data)
                awaitComplete()
            }
            coVerifySequence {
                clearUsersUc()
                fetchUsersUc()
            }
        }

    @Test
    fun `When handleOnEvent is executed for RefreshOnSwipe and fetchItems is unsuccessful, flow of data is returned`() =
        runTest {
            //given
            coEvery { clearUsersUc() } returns Either.Right(true)
            coEvery { fetchUsersUc() } returns Either.left(Fail.Unknown)
            //when
            val result = mainEventHandler.handleEvent(MainEvent.RefreshOnSwipe)
            //then
            result.test {
                Assert.assertNull((awaitItem() as FailState).fail)
                Assert.assertTrue(awaitItem() is BackgroundState.Loading)
                Assert.assertTrue(awaitItem() is BackgroundState.Idle)
                Assert.assertTrue((awaitItem() as FailState).fail is Fail.Unknown)
                awaitComplete()
            }
            coVerifySequence {
                clearUsersUc()
                fetchUsersUc()
            }
        }

    @Test
    fun `When handleOnEvent is executed for OnUserSelected with user, emits ScreenState with selectedUser`() =
        runTest {
            //given
            val user = testUser()
            //when
            val result = mainEventHandler.handleEvent(MainEvent.OnUserSelected(user))
            //then
            result.test {
                val screenState = awaitItem() as ScreenState<MainData>
                Assert.assertEquals(MainData(users = emptyList(), selectedUser = user), screenState.data)
                awaitComplete()
            }
            coVerify(exactly = 0) {
                fetchUsersUc()
                clearUsersUc()
            }
        }

    @Test
    fun `When handleOnEvent is executed for OnUserSelected with null, emits ScreenState clearing selectedUser`() =
        runTest {
            //when
            val result = mainEventHandler.handleEvent(MainEvent.OnUserSelected(null))
            //then
            result.test {
                val screenState = awaitItem() as ScreenState<MainData>
                Assert.assertEquals(MainData(users = emptyList(), selectedUser = null), screenState.data)
                awaitComplete()
            }
            coVerify(exactly = 0) {
                fetchUsersUc()
                clearUsersUc()
            }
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
