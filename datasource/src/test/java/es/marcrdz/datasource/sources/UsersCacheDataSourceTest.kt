package es.marcrdz.datasource.sources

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
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Date

class UsersCacheDataSourceTest {

    private lateinit var cacheDataSource: UsersCacheDataSource

    @Before
    fun setUp() {
        cacheDataSource = UsersCacheDataSource()
    }

    @Test
    fun `getUsers initially returns Left Fail NoData`() = runTest {
        val result = cacheDataSource.getUsers()

        assertTrue((result as? Either.Left)?.a is Fail.NoData)
    }

    @Test
    fun `saveUsers with non-empty list returns Right true and caches users`() = runTest {
        val users = listOf(testUser())

        val saveResult = cacheDataSource.saveUsers(users)
        val getResult = cacheDataSource.getUsers()

        assertEquals(Either.Right(true), saveResult)
        assertEquals(Either.Right(users), getResult)
    }

    @Test
    fun `saveUsers with empty list returns Right false and keeps getUsers as NoData`() = runTest {
        val saveResult = cacheDataSource.saveUsers(emptyList())
        val getResult = cacheDataSource.getUsers()

        assertEquals(Either.Right(false), saveResult)
        assertTrue((getResult as? Either.Left)?.a is Fail.NoData)
    }

    @Test
    fun `clearUsers clears cached users and returns Right true`() = runTest {
        cacheDataSource.saveUsers(listOf(testUser()))

        val clearResult = cacheDataSource.clearUsers()
        val getResult = cacheDataSource.getUsers()

        assertEquals(Either.Right(true), clearResult)
        assertTrue((getResult as? Either.Left)?.a is Fail.NoData)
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
