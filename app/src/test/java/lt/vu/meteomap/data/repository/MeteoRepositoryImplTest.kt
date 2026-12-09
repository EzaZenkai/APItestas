package lt.vu.meteomap.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import lt.vu.meteomap.data.model.CoordinatesDto
import lt.vu.meteomap.data.model.ForecastResponseDto
import lt.vu.meteomap.data.model.PlaceDto
import lt.vu.meteomap.data.remote.MeteoApiService
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class MeteoRepositoryImplTest {

    private val apiService: MeteoApiService = mockk()
    private val firebaseAuth: FirebaseAuth = mockk()
    private val repository = MeteoRepositoryImpl(apiService, firebaseAuth)

    @Test
    fun `getPlaces fails with SecurityException when user is not logged in`() = runTest {
        every { firebaseAuth.currentUser } returns null

        val result = repository.getPlaces()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SecurityException)
        coVerify(exactly = 0) { apiService.getPlaces() }
    }

    @Test
    fun `getLongTermForecast fails with SecurityException when user is not logged in`() = runTest {
        every { firebaseAuth.currentUser } returns null

        val result = repository.getLongTermForecast("vilnius")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SecurityException)
        coVerify(exactly = 0) { apiService.getLongTermForecast(any()) }
    }

    @Test
    fun `getPlaces calls apiService when user is logged in`() = runTest {
        val mockUser: FirebaseUser = mockk()
        val expected = listOf(
            PlaceDto(
                code = "vilnius",
                name = "Vilnius",
                administrativeDivision = "Vilniaus miesto savivaldybė",
                countryCode = "LT",
                coordinates = CoordinatesDto(54.6872, 25.2797)
            )
        )
        every { firebaseAuth.currentUser } returns mockUser
        coEvery { apiService.getPlaces() } returns expected

        val result = repository.getPlaces()

        assertTrue(result.isSuccess)
        assertEquals(expected, result.getOrNull())
        coVerify(exactly = 1) { apiService.getPlaces() }
    }

    @Test
    fun `getLongTermForecast calls apiService when user is logged in`() = runTest {
        val mockUser: FirebaseUser = mockk()
        val expected = ForecastResponseDto(forecastCreationTimeUtc = "2026-12-09 08:00:00")
        every { firebaseAuth.currentUser } returns mockUser
        coEvery { apiService.getLongTermForecast("vilnius") } returns expected

        val result = repository.getLongTermForecast("vilnius")

        assertTrue(result.isSuccess)
        assertEquals(expected, result.getOrNull())
        coVerify(exactly = 1) { apiService.getLongTermForecast("vilnius") }
    }

    @Test
    fun `getPlaces maps IOException to safe Lithuanian message`() = runTest {
        every { firebaseAuth.currentUser } returns mockk()
        coEvery { apiService.getPlaces() } throws IOException("api.meteo.lt unreachable")

        val result = repository.getPlaces()

        assertTrue(result.isFailure)
        assertEquals("Tinklo klaida. Patikrinkite interneto ryšį.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `getLongTermForecast maps HttpException 404 to safe Lithuanian message`() = runTest {
        every { firebaseAuth.currentUser } returns mockk()
        coEvery { apiService.getLongTermForecast("unknown") } throws
            HttpException(Response.error<Any>(404, "".toResponseBody(null)))

        val result = repository.getLongTermForecast("unknown")

        assertTrue(result.isFailure)
        assertEquals("Pasirinktos vietovės duomenys nerasti.", result.exceptionOrNull()?.message)
    }

    @Test(expected = CancellationException::class)
    fun `getPlaces rethrows CancellationException`() = runTest {
        every { firebaseAuth.currentUser } returns mockk()
        coEvery { apiService.getPlaces() } throws CancellationException("cancelled")

        repository.getPlaces()
    }
}
