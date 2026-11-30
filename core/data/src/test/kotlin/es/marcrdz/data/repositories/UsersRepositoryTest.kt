package es.marcrdz.data.repositories

import arrow.core.Either
import es.marcrdz.data.DataContract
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
import io.mockk.coVerifySequence
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import java.util.Date

class UsersRepositoryTest {

    @MockK
    lateinit var cacheDataSource: DataContract.UserDataSource.Cache

    @MockK
    lateinit var remoteDataSource: DataContract.UserDataSource.Remote

    private val repository: DomainContract.UsersRepository by lazy {
        UsersRepository(
            remoteDataSource,
            cacheDataSource
        )
    }

    @Before
    fun setUp() = MockKAnnotations.init(this, relaxUnitFun = true)

    @Test
    fun `When items are cached fetchUsers returns cached data without calling remote`() = runTest {
        //given
        val cachedUsers = listOf(testUser(uuid = "cached-1"))
        coEvery { cacheDataSource.getUsers() } returns Either.right(cachedUsers)
        //when
        val result = repository.fetchUsers()
        //then
        Assert.assertEquals(Either.right(cachedUsers), result)
        coVerify(exactly = 1) { cacheDataSource.getUsers() }
        coVerify(exactly = 0) { remoteDataSource.loadUsers() }
        coVerify(exactly = 0) { cacheDataSource.saveUsers(any()) }
    }

    @Test
    fun `When no items are cached, loadUsers is successful, saveItem executed and fetchUsers returns data`() =
        runTest {
            //given
            val remoteUsers = listOf(testUser(uuid = "remote-1"))
            coEvery { cacheDataSource.getUsers() } returns Either.left(Fail.NoData)
            coEvery { remoteDataSource.loadUsers() } returns Either.right(remoteUsers)
            coEvery { cacheDataSource.saveUsers(remoteUsers) } returns Either.right(true)
            //when
            val result = repository.fetchUsers()
            //then
            Assert.assertEquals(Either.right(remoteUsers), result)
            coVerifySequence {
                cacheDataSource.getUsers()
                remoteDataSource.loadUsers()
                cacheDataSource.saveUsers(remoteUsers)
            }
        }

    @Test
    fun `When no items are cached, loadUsers is successful and saveUsers fails, fetchUsers still returns remote data`() =
        runTest {
            //given
            val remoteUsers = listOf(testUser(uuid = "remote-1"))
            coEvery { cacheDataSource.getUsers() } returns Either.left(Fail.NoData)
            coEvery { remoteDataSource.loadUsers() } returns Either.right(remoteUsers)
            coEvery { cacheDataSource.saveUsers(remoteUsers) } returns Either.left(Fail.Unknown)
            //when
            val result = repository.fetchUsers()
            //then
            Assert.assertEquals(Either.right(remoteUsers), result)
            coVerifySequence {
                cacheDataSource.getUsers()
                remoteDataSource.loadUsers()
                cacheDataSource.saveUsers(remoteUsers)
            }
        }

    @Test
    fun `When no items are cached, loadUsers is unsuccessful, saveItem is not executed and fetchUsers returns fail`() =
        runTest {
            //given
            coEvery { cacheDataSource.getUsers() } returns Either.left(Fail.NoData)
            coEvery { remoteDataSource.loadUsers() } returns Either.left(Fail.Network)
            //when
            val result = repository.fetchUsers()
            //then
            Assert.assertTrue((result as? Either.Left)?.a is Fail.Network)
            coVerifySequence {
                cacheDataSource.getUsers()
                remoteDataSource.loadUsers()
            }
            coVerify(exactly = 0) { cacheDataSource.saveUsers(any()) }
        }

    @Test
    fun `When clearUsers is executed returns data`() = runTest {
        //given
        coEvery { cacheDataSource.clearUsers() } returns Either.right(true)
        //when
        val result = repository.clearUsers()
        //then
        Assert.assertEquals(Either.right(true), result)
        coVerify(exactly = 1) { cacheDataSource.clearUsers() }
    }

    @Test
    fun `When clearUsers fails returns fail`() = runTest {
        //given
        coEvery { cacheDataSource.clearUsers() } returns Either.left(Fail.Unknown)
        //when
        val result = repository.clearUsers()
        //then
        Assert.assertTrue((result as? Either.Left)?.a is Fail.Unknown)
        coVerify(exactly = 1) { cacheDataSource.clearUsers() }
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
