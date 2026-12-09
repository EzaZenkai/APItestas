package lt.vu.meteomap.data.repository

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import lt.vu.meteomap.data.model.ForecastResponseDto
import lt.vu.meteomap.data.model.PlaceDto
import lt.vu.meteomap.data.remote.MeteoApiService
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

interface MeteoRepository {
    suspend fun getPlaces(): Result<List<PlaceDto>>
    suspend fun getLongTermForecast(placeCode: String): Result<ForecastResponseDto>
}

@Singleton
class MeteoRepositoryImpl @Inject constructor(
    private val apiService: MeteoApiService,
    private val firebaseAuth: FirebaseAuth
) : MeteoRepository {

    override suspend fun getPlaces(): Result<List<PlaceDto>> = safeApiCall {
        requireAuthenticated()
        apiService.getPlaces()
    }

    override suspend fun getLongTermForecast(placeCode: String): Result<ForecastResponseDto> = safeApiCall {
        requireAuthenticated()
        apiService.getLongTermForecast(placeCode)
    }

    private fun requireAuthenticated() {
        if (firebaseAuth.currentUser == null) {
            throw SecurityException("API užklausos leidžiamos tik prisijungusiems vartotojams.")
        }
    }

    private suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Result.failure(e)
        } catch (e: SocketTimeoutException) {
            Result.failure(Exception("Serveris neatsakė laiku. Patikrinkite interneto ryšį ir bandykite dar kartą.", e))
        } catch (e: IOException) {
            Result.failure(Exception("Tinklo klaida. Patikrinkite interneto ryšį.", e))
        } catch (e: HttpException) {
            val message = when (e.code()) {
                404 -> "Pasirinktos vietovės duomenys nerasti."
                429 -> "Per daug užklausų į serverį. Pabandykite vėliau."
                in 500..599 -> "Laikina meteo.lt serverio klaida. Pabandykite vėliau."
                else -> "Nepavyko gauti duomenų iš serverio (kodas: ${e.code()})."
            }
            Result.failure(Exception(message, e))
        } catch (e: SerializationException) {
            Result.failure(Exception("Nepavyko apdoroti serverio atsakymo.", e))
        } catch (e: Exception) {
            Result.failure(Exception("Netikėta klaida gaunant duomenis.", e))
        }
    }
}
