package lt.vu.meteomap.ui.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import lt.vu.meteomap.data.model.PlaceDto
import java.util.Locale

private val LITHUANIA_CENTER = LatLng(55.1694, 23.8813)

@OptIn(ExperimentalMaterial3Api::class, MapsComposeExperimentalApi::class)
@Composable
fun MapScreen(
    viewModel: MapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LITHUANIA_CENTER, 6.8f)
    }
    val coroutineScope = rememberCoroutineScope()
    var showDivisionPicker by remember { mutableStateOf(false) }

    val clusterItems = uiState.clusterItems

    val hasActiveFilters = uiState.searchQuery.isNotBlank() ||
        uiState.selectedCountry != null ||
        uiState.selectedDivision != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("MeteoMap")
                        val subtitle = buildString {
                            append("${uiState.filteredPlaces.size} vietovės")
                            uiState.userEmail?.let { append(" • $it") }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::loadPlaces,
                        enabled = !uiState.isLoading
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Atnaujinti vietoves")
                    }
                    IconButton(onClick = viewModel::signOut) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Atsijungti"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            FilterHeader(
                searchQuery = uiState.searchQuery,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                availableCountries = uiState.availableCountries,
                selectedCountry = uiState.selectedCountry,
                onCountrySelected = viewModel::onCountrySelected,
                selectedDivision = uiState.selectedDivision,
                onOpenDivisionPicker = { showDivisionPicker = true },
                hasActiveFilters = hasActiveFilters,
                onClearFilters = viewModel::clearFilters
            )

            Box(modifier = Modifier.fillMaxSize()) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState
                ) {
                    Clustering(
                        items = clusterItems,
                        onClusterClick = { cluster ->
                            coroutineScope.launch {
                                val nextZoom = (cameraPositionState.position.zoom + 2f).coerceAtMost(15f)
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(cluster.position, nextZoom)
                                )
                            }
                            true
                        },
                        onClusterItemClick = { item ->
                            viewModel.onPlaceSelected(item.place)
                            true
                        }
                    )
                }

                if (uiState.isLoading) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Kraunamos vietovės...")
                        }
                    }
                }

                if (uiState.errorMessage != null && !uiState.isLoading) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = uiState.errorMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = viewModel::loadPlaces) {
                                Text("Bandyti dar kartą")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDivisionPicker) {
        DivisionPickerDialog(
            divisions = uiState.availableDivisions,
            selectedDivision = uiState.selectedDivision,
            onSelect = { division ->
                viewModel.onDivisionSelected(division)
                showDivisionPicker = false
            },
            onDismiss = { showDivisionPicker = false }
        )
    }

    uiState.selectedPlace?.let { place ->
        PlaceDetailsBottomSheet(
            place = place,
            forecastState = uiState.forecastState,
            onRetryForecast = viewModel::retryForecast,
            onDismiss = viewModel::onDismissPlaceSheet
        )
    }
}

@Composable
private fun FilterHeader(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    availableCountries: List<String>,
    selectedCountry: String?,
    onCountrySelected: (String?) -> Unit,
    selectedDivision: String?,
    onOpenDivisionPicker: () -> Unit,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit
) {
    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Ieškoti pagal pavadinimą arba savivaldybę...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Išvalyti paiešką")
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedDivision != null,
                    onClick = onOpenDivisionPicker,
                    label = {
                        Text(selectedDivision ?: "Savivaldybė")
                    },
                    trailingIcon = {
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )

                availableCountries.forEach { country ->
                    FilterChip(
                        selected = selectedCountry == country,
                        onClick = { onCountrySelected(country) },
                        label = { Text(country) }
                    )
                }

                if (hasActiveFilters) {
                    FilterChip(
                        selected = false,
                        onClick = onClearFilters,
                        label = { Text("Išvalyti") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DivisionPickerDialog(
    divisions: List<String>,
    selectedDivision: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(divisions, query) {
        if (query.isBlank()) divisions
        else divisions.filter { it.contains(query.trim(), ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pasirinkite savivaldybę") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filtruoti sąrašą...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    item {
                        ListItem(
                            headlineContent = {
                                Text(
                                    "Visos savivaldybės",
                                    fontWeight = if (selectedDivision == null) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.clickable { onSelect(null) }
                        )
                        HorizontalDivider()
                    }
                    items(filtered) { division ->
                        ListItem(
                            headlineContent = {
                                Text(
                                    division,
                                    fontWeight = if (selectedDivision == division) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.clickable { onSelect(division) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Uždaryti")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceDetailsBottomSheet(
    place: PlaceDto,
    forecastState: ForecastUiState,
    onRetryForecast: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = listOfNotNull(
                            place.administrativeDivision,
                            place.countryCode
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = String.format(
                    Locale.US,
                    "Kodas: %s  |  Koordinatės: %.4f, %.4f",
                    place.code,
                    place.coordinates.latitude,
                    place.coordinates.longitude
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Artimiausia orų prognozė (meteo.lt)",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))

            when (forecastState) {
                ForecastUiState.Idle, ForecastUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Kraunama prognozė...")
                    }
                }

                is ForecastUiState.Error -> {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = forecastState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onRetryForecast) {
                            Text("Bandyti dar kartą")
                        }
                    }
                }

                is ForecastUiState.Success -> {
                    val current = forecastState.forecast.forecastTimestamps.firstOrNull()
                    if (current == null) {
                        Text("Prognozės duomenų šiuo metu nėra.")
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "${current.airTemperature} °C  •  ${mapConditionCodeToLithuanian(current.conditionCode)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                current.feelsLikeTemperature?.let {
                                    Text("Jutiminė temperatūra: $it °C")
                                }
                                current.windSpeed?.let {
                                    Text("Vėjas: $it m/s" + (current.windGust?.let { g -> " (gūsiai iki $g m/s)" } ?: ""))
                                }
                                current.relativeHumidity?.let {
                                    Text("Santykinė drėgmė: $it %")
                                }
                                current.totalPrecipitation?.let {
                                    Text("Krituliai: $it mm")
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Laikas (UTC): ${current.forecastTimeUtc}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
