package lt.vu.meteomap.data.repository

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

interface AuthRepository {
    val currentUserEmail: String?
    val isAuthenticatedFlow: Flow<Boolean>
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun register(email: String, password: String): Result<Unit>
    fun signOut()
}

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : AuthRepository {

    override val currentUserEmail: String?
        get() = firebaseAuth.currentUser?.email

    override val isAuthenticatedFlow: Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser != null)
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    override suspend fun signIn(email: String, password: String): Result<Unit> {
        return try {
            firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirebaseError(e)))
        }
    }

    override suspend fun register(email: String, password: String): Result<Unit> {
        return try {
            firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirebaseError(e)))
        }
    }

    override fun signOut() {
        firebaseAuth.signOut()
    }

    private fun mapFirebaseError(exception: Exception): String {
        if (exception is FirebaseNetworkException) {
            return "Tinklo klaida. Patikrinkite interneto ryšį."
        }
        if (exception is FirebaseAuthException) {
            return when (exception.errorCode) {
                "ERROR_INVALID_EMAIL" -> "Neteisingas el. pašto formatas."
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                    "Neteisingas el. paštas arba slaptažodis."
                "ERROR_USER_NOT_FOUND" -> "Vartotojas su šiuo el. paštu nerastas."
                "ERROR_EMAIL_ALREADY_IN_USE" -> "Šis el. paštas jau užregistruotas."
                "ERROR_WEAK_PASSWORD" -> "Slaptažodis per silpnas (mažiausiai 6 simboliai)."
                "ERROR_TOO_MANY_REQUESTS" -> "Per daug bandymų. Pabandykite vėliau."
                "ERROR_USER_DISABLED" -> "Ši paskyra yra išjungta."
                else -> exception.localizedMessage ?: "Autentifikacijos klaida."
            }
        }
        return exception.localizedMessage ?: "Nepavyko atlikti autentifikacijos."
    }
}
