package es.marcrdz.domain.usecases

import arrow.core.Either
import es.marcrdz.domain.DomainContract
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

class ClearUsersUcTest {

    @MockK
    lateinit var repository: DomainContract.UsersRepository

    private val clearUsersUc: UseCase<Nothing, Boolean> by lazy {
        ClearUsersUc(repository)
    }

    @Before
    fun setUp() = MockKAnnotations.init(this, relaxUnitFun = true)

    @Test
    fun `When clearItemsUc is executed returns data`() = runTest {
        //given
        coEvery { repository.clearUsers() } returns Either.right(true)
        //when
        val result = clearUsersUc()
        //then
        assertEquals(Either.right(true), result)
        coVerify(exactly = 1) { repository.clearUsers() }
    }

    @Test
    fun `When clearUsersUc is unsuccessful returns fail`() = runTest {
        //given
        coEvery { repository.clearUsers() } returns Either.left(Fail.Unknown)
        //when
        val result = clearUsersUc()
        //then
        assertTrue((result as? Either.Left)?.a is Fail.Unknown)
        coVerify(exactly = 1) { repository.clearUsers() }
    }

}
