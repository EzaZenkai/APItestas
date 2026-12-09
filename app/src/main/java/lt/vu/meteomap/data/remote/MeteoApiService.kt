package lt.vu.meteomap.data.remote

import lt.vu.meteomap.data.model.ForecastResponseDto
import lt.vu.meteomap.data.model.PlaceDto
import retrofit2.http.GET
import retrofit2.http.Path

interface MeteoApiService {
    @GET("v1/places")
    suspend fun getPlaces(): List<PlaceDto>

    @GET("v1/places/{placeCode}/forecasts/long-term")
    suspend fun getLongTermForecast(@Path("placeCode") placeCode: String): ForecastResponseDto
}
