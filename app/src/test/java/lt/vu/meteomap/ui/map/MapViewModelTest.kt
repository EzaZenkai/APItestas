package lt.vu.meteomap.ui.map

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import lt.vu.meteomap.data.model.CoordinatesDto
import lt.vu.meteomap.data.model.ForecastResponseDto
import lt.vu.meteomap.data.model.ForecastTimestampDto
import lt.vu.meteomap.data.model.PlaceDto
import lt.vu.meteomap.data.repository.AuthRepository
import lt.vu.meteomap.data.repository.MeteoRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val meteoRepository: MeteoRepository = mockk()
    private val authRepository: AuthRepository = mockk(relaxed = true)

    private val samplePlaces = listOf(
        PlaceDto("vilnius", "Vilnius", "Vilniaus miesto savivaldybė", "LT", CoordinatesDto(54.68, 25.27)),
        PlaceDto("kaunas", "Kaunas", "Kauno miesto savivaldybė", "LT", CoordinatesDto(54.89, 23.90)),
        PlaceDto("ryga", "Ryga", "Rygos savivaldybė", "LV", CoordinatesDto(56.94, 24.10))
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { authRepository.currentUserEmail } returns "test@vu.lt"
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads places and filters by country, division and search query`() = runTest {
        coEvery { meteoRepository.getPlaces() } returns Result.success(samplePlaces)

        val viewModel = MapViewModel(meteoRepository, authRepository, testDispatcher)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(3, viewModel.uiState.value.filteredPlaces.size)
        assertEquals(3, viewModel.uiState.value.clusterItems.size)

        viewModel.onCountrySelected("LT")
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.filteredPlaces.size)

        viewModel.onDivisionSelected("Kauno miesto savivaldybė")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredPlaces.size)
        assertEquals("kaunas", viewModel.uiState.value.filteredPlaces.first().code)

        viewModel.clearFilters()
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.filteredPlaces.size)

        viewModel.onSearchQueryChange("viln")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredPlaces.size)
        assertEquals("vilnius", viewModel.uiState.value.filteredPlaces.first().code)
        assertEquals(1, viewModel.uiState.value.clusterItems.size)
    }

    @Test
    fun `onPlaceSelected loads forecast for selected place`() = runTest {
        coEvery { meteoRepository.getPlaces() } returns Result.success(samplePlaces)
        val forecast = ForecastResponseDto(
            forecastTimestamps = listOf(
                ForecastTimestampDto(
                    forecastTimeUtc = "2026-12-09 10:00:00",
                    airTemperature = 1.5,
                    conditionCode = "clear"
                )
            )
        )
        coEvery { meteoRepository.getLongTermForecast("vilnius") } returns Result.success(forecast)

        val viewModel = MapViewModel(meteoRepository, authRepository, testDispatcher)
        advanceUntilIdle()

        viewModel.onPlaceSelected(samplePlaces.first())
        advanceUntilIdle()

        val forecastState = viewModel.uiState.value.forecastState
        assertTrue(forecastState is ForecastUiState.Success)
        assertEquals(1.5, (forecastState as ForecastUiState.Success).forecast.forecastTimestamps.first().airTemperature, 0.01)
    }
}
