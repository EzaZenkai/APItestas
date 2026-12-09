package lt.vu.meteomap.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ForecastResponseDto(
    val place: PlaceDetailDto? = null,
    val forecastType: String? = null,
    val forecastCreationTimeUtc: String? = null,
    val forecastTimestamps: List<ForecastTimestampDto> = emptyList()
)

@Serializable
data class PlaceDetailDto(
    val code: String,
    val name: String,
    val administrativeDivision: String? = null,
    val country: String? = null,
    val countryCode: String? = null,
    val coordinates: CoordinatesDto
)

@Serializable
data class ForecastTimestampDto(
    val forecastTimeUtc: String,
    val airTemperature: Double,
    val feelsLikeTemperature: Double? = null,
    val windSpeed: Double? = null,
    val windGust: Double? = null,
    val windDirection: Int? = null,
    val cloudCover: Int? = null,
    val seaLevelPressure: Int? = null,
    val relativeHumidity: Int? = null,
    val totalPrecipitation: Double? = null,
    val conditionCode: String? = null
)
