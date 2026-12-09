package lt.vu.meteomap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import lt.vu.meteomap.data.repository.AuthRepository
import lt.vu.meteomap.ui.auth.AuthScreen
import lt.vu.meteomap.ui.map.MapScreen
import lt.vu.meteomap.ui.theme.MeteoMapTheme
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    authRepository: AuthRepository
) : ViewModel() {
    val isAuthenticated: StateFlow<Boolean> = authRepository.isAuthenticatedFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = authRepository.currentUserEmail != null
        )
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MeteoMapTheme {
                val mainViewModel: MainViewModel = hiltViewModel()
                val isAuthenticated by mainViewModel.isAuthenticated.collectAsStateWithLifecycle()

                if (isAuthenticated) {
                    MapScreen()
                } else {
                    AuthScreen()
                }
            }
        }
    }
}
