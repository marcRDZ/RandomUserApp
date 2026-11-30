package es.marcrdz.domain.usecases

import arrow.core.Either
import es.marcrdz.domain.DomainContract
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
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Date

class FetchUsersUcTest{

    @MockK
    lateinit var repository: DomainContract.UsersRepository

    private val fetchItemsUc: UseCase<Nothing, List<User>> by lazy {
        FetchUsersUc(repository)
    }

    @Before
    fun setUp() = MockKAnnotations.init(this, relaxUnitFun = true)

    @Test
    fun `When fetchItemsUc is successful returns data`() = runTest {
        //given
        val expectedUsers = listOf(testUser())
        coEvery { repository.fetchUsers() } returns Either.right(expectedUsers)
        //when
        val result = fetchItemsUc()
        //then
        assertEquals(Either.right(expectedUsers), result)
        coVerify(exactly = 1) { repository.fetchUsers() }
    }

    @Test
    fun `When fetchItemsUc is unsuccessful returns fail`() = runTest {
        //given
        coEvery { repository.fetchUsers() } returns Either.left(Fail.Unknown)
        //when
        val result = fetchItemsUc()
        //then
        assertTrue((result as? Either.Left)?.a is Fail.Unknown)
        coVerify(exactly = 1) { repository.fetchUsers() }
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
