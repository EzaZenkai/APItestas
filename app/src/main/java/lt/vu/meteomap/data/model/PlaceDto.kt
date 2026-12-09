package lt.vu.meteomap.data.model

import kotlinx.serialization.Serializable

@Serializable
data class PlaceDto(
    val code: String,
    val name: String,
    val administrativeDivision: String? = null,
    val countryCode: String,
    val coordinates: CoordinatesDto
)

@Serializable
data class CoordinatesDto(
    val latitude: Double,
    val longitude: Double
)
