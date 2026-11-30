package es.marcrdz.datasource.mappers

import es.marcrdz.datasource.models.CoordinatesDto
import es.marcrdz.datasource.models.LocationDto
import es.marcrdz.datasource.models.LoginDto
import es.marcrdz.datasource.models.MomentDto
import es.marcrdz.datasource.models.NameDto
import es.marcrdz.datasource.models.PictureDto
import es.marcrdz.datasource.models.StreetDto
import es.marcrdz.datasource.models.TimeZoneDto
import es.marcrdz.datasource.models.UserDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DataMapperTest {

    @Test
    fun `userDtoMapper maps complete DTO to domain User`() {
        val dto = UserDto(
            gender = "female",
            name = NameDto(title = "Mrs", first = "Loane", last = "Dumas"),
            location = LocationDto(
                street = StreetDto(number = 4487, name = "Rue Paul Bert"),
                city = "Lyon",
                state = "Moselle",
                country = "France",
                postcode = "45512",
                coordinates = CoordinatesDto(latitude = "63.7767", longitude = "-99.6751"),
                timezone = TimeZoneDto(offset = "-8:00", description = "Pacific Time")
            ),
            email = "loane.dumas@example.com",
            login = LoginDto(
                uuid = "uuid-1",
                username = "tinycat670",
                password = "1818",
                salt = "salt",
                md5 = "md5",
                sha1 = "sha1",
                sha256 = "sha256"
            ),
            dob = MomentDto(date = "1968-03-08T15:13:16.688Z", age = 57),
            registered = MomentDto(date = "2010-06-20T09:00:00.000+02:00", age = 16),
            phone = "02-94-58-17-66",
            cell = "06-23-73-26-72",
            id = "INSEE" to "2670030812303 50",
            picture = PictureDto(large = "large.jpg", medium = "med.jpg", thumbnail = "thumb.jpg"),
            nat = "FR"
        )

        val user = userDtoMapper(dto)

        assertEquals("female", user.gender)
        assertEquals("Mrs Loane Dumas", user.name.toString())
        assertEquals(4487, user.location.street.number)
        assertEquals("Rue Paul Bert", user.location.street.name)
        assertEquals("Lyon", user.location.city)
        assertEquals("Moselle", user.location.state)
        assertEquals("France", user.location.country)
        assertEquals("45512", user.location.postcode)
        assertEquals(63.7767, user.location.coordinates.latitude, 0.0001)
        assertEquals(-99.6751, user.location.coordinates.longitude, 0.0001)
        assertEquals("-8:00", user.location.timezone.offset)
        assertEquals("Pacific Time", user.location.timezone.description)
        assertEquals("loane.dumas@example.com", user.email)
        assertEquals("tinycat670", user.login.username)
        assertEquals(57, user.dob.age)
        assertEquals(16, user.registered.age)
        assertEquals("02-94-58-17-66", user.phone)
        assertEquals("06-23-73-26-72", user.cell)
        assertEquals("INSEE" to "2670030812303 50", user.id)
        assertEquals("med.jpg", user.picture.medium)
        assertEquals("FR", user.nat)
    }

    @Test
    fun `userDtoMapper handles null DTO and null nested fields safely`() {
        val nullUser = userDtoMapper(null)

        assertEquals("", nullUser.gender)
        assertEquals("", nullUser.name.first)
        assertEquals(0, nullUser.location.street.number)
        assertEquals(0.0, nullUser.location.coordinates.latitude, 0.0)
        assertEquals(0.0, nullUser.location.coordinates.longitude, 0.0)
        assertEquals(0, nullUser.dob.age)
        assertNotNull(nullUser.dob.date)
        assertEquals("" to "", nullUser.id)

        val partialDto = UserDto(
            gender = null,
            name = null,
            location = null,
            email = null,
            login = null,
            dob = null,
            registered = null,
            phone = null,
            cell = null,
            id = null to "only-value",
            picture = null,
            nat = null
        )

        val partialUser = userDtoMapper(partialDto)
        assertEquals("" to "only-value", partialUser.id)
        assertEquals("", partialUser.email)
    }

    @Test
    fun `coordinatesDtoMapper defaults invalid or null strings to zero`() {
        val invalid = coordinatesDtoMapper(CoordinatesDto(latitude = "not-a-number", longitude = ""))
        assertEquals(0.0, invalid.latitude, 0.0)
        assertEquals(0.0, invalid.longitude, 0.0)

        val valid = coordinatesDtoMapper(CoordinatesDto(latitude = "-23.7377", longitude = "163.2147"))
        assertEquals(-23.7377, valid.latitude, 0.0001)
        assertEquals(163.2147, valid.longitude, 0.0001)
    }

    @Test
    fun `MomentDto getDate parses ISO-8601 Z timestamps and returns null on invalid input`() {
        val parsed = MomentDto(date = "1993-07-20T09:44:18.674Z", age = 31).getDate()

        assertNotNull(parsed)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = parsed!! }
        assertEquals(1993, cal.get(Calendar.YEAR))
        assertEquals(Calendar.JULY, cal.get(Calendar.MONTH))
        assertEquals(20, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(44, cal.get(Calendar.MINUTE))

        assertNull(MomentDto(date = "invalid-date", age = 1).getDate())
        assertNull(MomentDto(date = null, age = 1).getDate())
    }
}
