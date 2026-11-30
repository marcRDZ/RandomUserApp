package es.marcrdz.datasource.client

import arrow.core.Either
import es.marcrdz.datasource.models.UserResponseDto
import es.marcrdz.datasource.services.UsersService
import es.marcrdz.domain.models.Fail
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Timeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type

class EitherCallAdapterFactoryTest {

    private val factory = EitherCallAdapterFactory()
    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://example.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .addCallAdapterFactory(factory)
        .build()

    @Suppress("unused")
    private interface TestSignatures {
        fun nonCall(): String
        fun callNonEither(): Call<String>
        fun callWrongLeft(): Call<Either<String, UserResponseDto>>
        fun validCall(): Call<Either<Fail, UserResponseDto>>
    }

    @Test
    fun `get returns null when return type is not Call`() {
        val returnType = TestSignatures::class.java.getMethod("nonCall").genericReturnType
        assertNull(factory.get(returnType, emptyArray(), retrofit))
    }

    @Test(expected = IllegalStateException::class)
    fun `get throws when Call is not parameterized`() {
        factory.get(Call::class.java, emptyArray(), retrofit)
    }

    @Test
    fun `get returns null when Call inner type is not Either`() {
        val returnType = TestSignatures::class.java.getMethod("callNonEither").genericReturnType
        assertNull(factory.get(returnType, emptyArray(), retrofit))
    }

    @Test(expected = IllegalStateException::class)
    fun `get throws when Either is not parameterized`() {
        val rawEitherInCall = object : ParameterizedType {
            override fun getActualTypeArguments(): Array<Type> = arrayOf(Either::class.java)
            override fun getRawType(): Type = Call::class.java
            override fun getOwnerType(): Type? = null
        }
        factory.get(rawEitherInCall, emptyArray(), retrofit)
    }

    @Test
    fun `get returns null when Either left type is not Fail`() {
        val returnType = TestSignatures::class.java.getMethod("callWrongLeft").genericReturnType
        assertNull(factory.get(returnType, emptyArray(), retrofit))
    }

    @Test
    fun `get returns adapter with success responseType for Call of Either Fail R`() {
        val returnType = TestSignatures::class.java.getMethod("validCall").genericReturnType
        val adapter = factory.get(returnType, emptyArray(), retrofit)

        assertNotNull(adapter)
        assertEquals(UserResponseDto::class.java, adapter?.responseType())
    }

    @Test
    fun `enqueue emits Right when response is successful with non-null body`() {
        val result = executeEnqueue(String::class.java) { callback ->
            callback.onResponse(mockk(), Response.success("payload"))
        }

        assertEquals(Either.Right("payload"), result)
    }

    @Test
    fun `enqueue emits Right Unit when response is 204 with null body and successType is Unit`() {
        val result = executeEnqueue(Unit::class.java) { callback ->
            callback.onResponse(mockk(), Response.success<Unit>(204, null))
        }

        assertEquals(Either.Right(Unit), result)
    }

    @Test
    fun `enqueue emits Left Fail Unknown when response is 200 with null body for non-Unit type`() {
        val result = executeEnqueue(String::class.java) { callback ->
            callback.onResponse(mockk(), Response.success<String>(200, null))
        }

        assertTrue((result as? Either.Left)?.a is Fail.Unknown)
    }

    @Test
    fun `enqueue maps HTTP 401 to Fail Unauthorized`() {
        val result = executeEnqueue(String::class.java) { callback ->
            callback.onResponse(mockk(), errorResponse(401, "unauthorized"))
        }

        assertTrue((result as? Either.Left)?.a is Fail.Unauthorized)
    }

    @Test
    fun `enqueue maps HTTP 403 to Fail Forbidden`() {
        val result = executeEnqueue(String::class.java) { callback ->
            callback.onResponse(mockk(), errorResponse(403, "forbidden"))
        }

        assertTrue((result as? Either.Left)?.a is Fail.Forbidden)
    }

    @Test
    fun `enqueue maps HTTP 404 to Fail NoData`() {
        val result = executeEnqueue(String::class.java) { callback ->
            callback.onResponse(mockk(), errorResponse(404, "not found"))
        }

        assertTrue((result as? Either.Left)?.a is Fail.NoData)
    }

    @Test
    fun `enqueue maps other HTTP errors to Fail Exception with code and body`() {
        val result = executeEnqueue(String::class.java) { callback ->
            callback.onResponse(mockk(), errorResponse(503, "service unavailable"))
        }

        val fail = (result as? Either.Left)?.a
        assertEquals(Fail.Exception(code = "503", msg = "service unavailable"), fail)
    }

    @Test
    fun `enqueue maps IOException failure to Fail Network`() {
        val result = executeEnqueue<String>(String::class.java) { callback ->
            callback.onFailure(mockk<Call<String>>(), IOException("timeout"))
        }

        assertTrue((result as? Either.Left)?.a is Fail.Network)
    }

    @Test
    fun `enqueue maps non-IOException failure to Fail Unknown`() {
        val result = executeEnqueue<String>(String::class.java) { callback ->
            callback.onFailure(mockk<Call<String>>(), IllegalStateException("unexpected"))
        }

        assertTrue((result as? Either.Left)?.a is Fail.Unknown)
    }

    @Test(expected = UnsupportedOperationException::class)
    fun `execute throws UnsupportedOperationException`() {
        val delegate = mockk<Call<String>>(relaxed = true)
        EitherCall(delegate, String::class.java).execute()
    }

    @Test
    fun `call control methods delegate to underlying call`() {
        val delegate = mockk<Call<String>>()
        val clonedDelegate = mockk<Call<String>>()
        val request = Request.Builder().url("https://example.com/").build()
        val timeout = Timeout()

        every { delegate.isExecuted } returns true
        every { delegate.isCanceled } returns false
        every { delegate.cancel() } just runs
        every { delegate.clone() } returns clonedDelegate
        every { delegate.request() } returns request
        every { delegate.timeout() } returns timeout

        val eitherCall = EitherCall(delegate, String::class.java)

        assertTrue(eitherCall.isExecuted)
        assertTrue(!eitherCall.isCanceled)
        assertSame(request, eitherCall.request())
        assertSame(timeout, eitherCall.timeout())

        eitherCall.cancel()
        verify(exactly = 1) { delegate.cancel() }

        val cloned = eitherCall.clone()
        verify(exactly = 1) { delegate.clone() }
        assertTrue(cloned is EitherCall)
    }

    @Test
    fun `suspend Retrofit UsersService call adapts 200 JSON and 404 responses`() = runTest {
        var nextCode = 200
        var nextBody = """{"results":[],"info":{"seed":"abc","results":0,"page":1,"version":"1.4"}}"""

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                okhttp3.Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(nextCode)
                    .message("HTTP $nextCode")
                    .body(nextBody.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val service = Retrofit.Builder()
            .baseUrl("https://example.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .addCallAdapterFactory(EitherCallAdapterFactory())
            .build()
            .create(UsersService::class.java)

        val successResult = service.getUsers(100)
        assertTrue(successResult.isRight())
        assertEquals("abc", (successResult as Either.Right).b.info?.seed)

        nextCode = 404
        nextBody = "Not Found"
        val errorResult = service.getUsers(100)
        assertTrue((errorResult as? Either.Left)?.a is Fail.NoData)
    }

    private fun <R> executeEnqueue(
        successType: Type,
        trigger: (Callback<R>) -> Unit
    ): Either<Fail, R>? {
        val delegate = mockk<Call<R>>()
        val callbackSlot = slot<Callback<R>>()
        every { delegate.enqueue(capture(callbackSlot)) } just runs

        var capturedResult: Either<Fail, R>? = null
        val eitherCall = EitherCall(delegate, successType)
        eitherCall.enqueue(object : Callback<Either<Fail, R>> {
            override fun onResponse(
                call: Call<Either<Fail, R>>,
                response: Response<Either<Fail, R>>
            ) {
                capturedResult = response.body()
            }

            override fun onFailure(call: Call<Either<Fail, R>>, t: Throwable) {
                throw AssertionError("EitherCall should deliver failures via onResponse", t)
            }
        })

        trigger(callbackSlot.captured)
        return capturedResult
    }

    private fun errorResponse(code: Int, body: String): Response<String> =
        Response.error(code, body.toResponseBody("text/plain".toMediaType()))
}
