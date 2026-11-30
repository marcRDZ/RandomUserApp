package es.marcrdz.datasource.sources

import arrow.core.Either
import es.marcrdz.datasource.models.CoordinatesDto
import es.marcrdz.datasource.models.LocationDto
import es.marcrdz.datasource.models.LoginDto
import es.marcrdz.datasource.models.MomentDto
import es.marcrdz.datasource.models.NameDto
import es.marcrdz.datasource.models.PictureDto
import es.marcrdz.datasource.models.StreetDto
import es.marcrdz.datasource.models.TimeZoneDto
import es.marcrdz.datasource.models.UserDto
import es.marcrdz.datasource.models.UserResponseDto
import es.marcrdz.datasource.services.UsersService
import es.marcrdz.domain.models.Fail
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class UsersRemoteDataSourceTest {

    @MockK
    lateinit var usersService: UsersService

    private val remoteDataSource by lazy { UsersRemoteDataSource(usersService) }

    @Before
    fun setUp() = MockKAnnotations.init(this)

    @Test
    fun `loadUsers requests 100 results and maps DTOs to domain users`() = runTest {
        val dto = UserDto(
            gender = "male",
            name = NameDto(title = "Mr", first = "John", last = "Smith"),
            location = LocationDto(
                street = StreetDto(number = 42, name = "Oak Ave"),
                city = "Austin",
                state = "TX",
                country = "USA",
                postcode = "73301",
                coordinates = CoordinatesDto(latitude = "30.2672", longitude = "-97.7431"),
                timezone = TimeZoneDto(offset = "-6:00", description = "Central Time")
            ),
            email = "john.smith@example.com",
            login = LoginDto(
                uuid = "uuid-42",
                username = "jsmith",
                password = "pw",
                salt = "s",
                md5 = "m",
                sha1 = "s1",
                sha256 = "s256"
            ),
            dob = MomentDto(date = "1990-01-15T10:20:30.000Z", age = 35),
            registered = MomentDto(date = "2020-05-01T00:00:00.000Z", age = 5),
            phone = "123-456",
            cell = "789-012",
            id = "SSN" to "000-00-0000",
            picture = PictureDto(large = "l", medium = "m", thumbnail = "t"),
            nat = "US"
        )
        coEvery { usersService.getUsers(100) } returns Either.Right(
            UserResponseDto(results = listOf(dto), info = null)
        )

        val result = remoteDataSource.loadUsers()

        assertTrue(result.isRight())
        val users = (result as Either.Right).b
        assertEquals(1, users.size)
        assertEquals("Mr John Smith", users.first().name.toString())
        assertEquals(30.2672, users.first().location.coordinates.latitude, 0.0001)
        assertEquals("US", users.first().nat)
        coVerify(exactly = 1) { usersService.getUsers(100) }
    }

    @Test
    fun `loadUsers returns empty list when response results is null`() = runTest {
        coEvery { usersService.getUsers(100) } returns Either.Right(
            UserResponseDto(results = null, info = null)
        )

        val result = remoteDataSource.loadUsers()

        assertEquals(Either.Right(emptyList<Any>()), result)
        coVerify(exactly = 1) { usersService.getUsers(100) }
    }

    @Test
    fun `loadUsers propagates service failure`() = runTest {
        coEvery { usersService.getUsers(100) } returns Either.Left(Fail.Network)

        val result = remoteDataSource.loadUsers()

        assertTrue((result as? Either.Left)?.a is Fail.Network)
        coVerify(exactly = 1) { usersService.getUsers(100) }
    }
}
