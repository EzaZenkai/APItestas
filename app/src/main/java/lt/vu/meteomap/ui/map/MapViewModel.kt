package lt.vu.meteomap.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lt.vu.meteomap.data.model.ForecastResponseDto
import lt.vu.meteomap.data.model.PlaceDto
import lt.vu.meteomap.data.repository.AuthRepository
import lt.vu.meteomap.data.repository.MeteoRepository
import lt.vu.meteomap.di.DefaultDispatcher
import javax.inject.Inject

sealed interface ForecastUiState {
    data object Idle : ForecastUiState
    data object Loading : ForecastUiState
    data class Success(val forecast: ForecastResponseDto) : ForecastUiState
    data class Error(val message: String) : ForecastUiState
}

data class MapUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val allPlaces: List<PlaceDto> = emptyList(),
    val filteredPlaces: List<PlaceDto> = emptyList(),
    val clusterItems: List<PlaceClusterItem> = emptyList(),
    val searchQuery: String = "",
    val selectedCountry: String? = null,
    val availableCountries: List<String> = emptyList(),
    val selectedDivision: String? = null,
    val availableDivisions: List<String> = emptyList(),
    val selectedPlace: PlaceDto? = null,
    val forecastState: ForecastUiState = ForecastUiState.Idle,
    val userEmail: String? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class MapViewModel @Inject constructor(
    private val meteoRepository: MeteoRepository,
    private val authRepository: AuthRepository,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MapUiState(userEmail = authRepository.currentUserEmail)
    )
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private val searchQueryFlow = MutableStateFlow("")
    private var filterJob: Job? = null
    private var forecastJob: Job? = null

    init {
        viewModelScope.launch {
            searchQueryFlow
                .debounce(SEARCH_DEBOUNCE_MS)
                .distinctUntilChanged()
                .collectLatest { debouncedQuery ->
                    scheduleFilterUpdate(debouncedQuery)
                }
        }
        loadPlaces()
    }

    fun loadPlaces() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            meteoRepository.getPlaces()
                .onSuccess { places ->
                    val (countries, divisions) = withContext(defaultDispatcher) {
                        val c = places.map { it.countryCode }.distinct().sorted()
                        val d = computeDivisions(places, _uiState.value.selectedCountry)
                        c to d
                    }
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            allPlaces = places,
                            availableCountries = countries,
                            availableDivisions = divisions
                        )
                    }
                    scheduleFilterUpdate(_uiState.value.searchQuery)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Nepavyko užkrauti vietovių iš API."
                        )
                    }
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchQueryFlow.value = query
    }

    fun onCountrySelected(countryCode: String?) {
        val current = _uiState.value
        val nextCountry = if (current.selectedCountry == countryCode) null else countryCode
        val nextDivisions = computeDivisions(current.allPlaces, nextCountry)
        val nextDivision = if (current.selectedDivision != null && current.selectedDivision in nextDivisions) {
            current.selectedDivision
        } else {
            null
        }
        _uiState.update {
            it.copy(
                selectedCountry = nextCountry,
                availableDivisions = nextDivisions,
                selectedDivision = nextDivision
            )
        }
        scheduleFilterUpdate(_uiState.value.searchQuery)
    }

    fun onDivisionSelected(division: String?) {
        _uiState.update { it.copy(selectedDivision = division) }
        scheduleFilterUpdate(_uiState.value.searchQuery)
    }

    fun clearFilters() {
        val allDivisions = computeDivisions(_uiState.value.allPlaces, null)
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedCountry = null,
                selectedDivision = null,
                availableDivisions = allDivisions
            )
        }
        searchQueryFlow.value = ""
        scheduleFilterUpdate("")
    }

    fun onPlaceSelected(place: PlaceDto) {
        _uiState.update {
            it.copy(
                selectedPlace = place,
                forecastState = ForecastUiState.Loading
            )
        }
        loadForecast(place.code)
    }

    fun retryForecast() {
        val place = _uiState.value.selectedPlace ?: return
        _uiState.update { it.copy(forecastState = ForecastUiState.Loading) }
        loadForecast(place.code)
    }

    fun onDismissPlaceSheet() {
        forecastJob?.cancel()
        forecastJob = null
        _uiState.update {
            it.copy(
                selectedPlace = null,
                forecastState = ForecastUiState.Idle
            )
        }
    }

    fun signOut() {
        forecastJob?.cancel()
        authRepository.signOut()
    }

    private fun loadForecast(placeCode: String) {
        forecastJob?.cancel()
        forecastJob = viewModelScope.launch {
            meteoRepository.getLongTermForecast(placeCode)
                .onSuccess { forecast ->
                    if (_uiState.value.selectedPlace?.code == placeCode) {
                        _uiState.update {
                            it.copy(forecastState = ForecastUiState.Success(forecast))
                        }
                    }
                }
                .onFailure { error ->
                    if (_uiState.value.selectedPlace?.code == placeCode) {
                        _uiState.update {
                            it.copy(
                                forecastState = ForecastUiState.Error(
                                    error.message ?: "Nepavyko gauti orų prognozės."
                                )
                            )
                        }
                    }
                }
        }
    }

    private fun scheduleFilterUpdate(queryInput: String) {
        filterJob?.cancel()
        val snapshot = _uiState.value
        val query = queryInput.trim()
        filterJob = viewModelScope.launch {
            val (filtered, items) = withContext(defaultDispatcher) {
                val matched = snapshot.allPlaces.filter { place ->
                    val matchesCountry = snapshot.selectedCountry == null ||
                        place.countryCode == snapshot.selectedCountry
                    val matchesDivision = snapshot.selectedDivision == null ||
                        place.administrativeDivision == snapshot.selectedDivision
                    val matchesQuery = query.isEmpty() ||
                        place.name.contains(query, ignoreCase = true) ||
                        (place.administrativeDivision?.contains(query, ignoreCase = true) == true)
                    matchesCountry && matchesDivision && matchesQuery
                }
                matched to matched.map(::PlaceClusterItem)
            }
            _uiState.update {
                it.copy(
                    filteredPlaces = filtered,
                    clusterItems = items
                )
            }
        }
    }

    private fun computeDivisions(places: List<PlaceDto>, countryCode: String?): List<String> {
        return places
            .asSequence()
            .filter { countryCode == null || it.countryCode == countryCode }
            .mapNotNull { it.administrativeDivision?.takeIf(String::isNotBlank) }
            .distinct()
            .sorted()
            .toList()
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 250L
    }
}
