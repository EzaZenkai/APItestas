package lt.vu.meteomap.ui.auth

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import lt.vu.meteomap.data.repository.AuthRepository
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val authRepository: AuthRepository = mockk()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `submit validates invalid email and short password`() = runTest {
        val viewModel = AuthViewModel(authRepository)
        viewModel.onEmailChange("bad-email")
        viewModel.onPasswordChange("123")
        viewModel.submit()

        assertNotNull(viewModel.uiState.value.emailError)
        assertNotNull(viewModel.uiState.value.passwordError)
        coVerify(exactly = 0) { authRepository.signIn(any(), any()) }
    }

    @Test
    fun `submit calls signIn when valid in login mode`() = runTest {
        coEvery { authRepository.signIn("user@vu.lt", "secret123") } returns Result.success(Unit)
        val viewModel = AuthViewModel(authRepository)

        viewModel.onEmailChange("user@vu.lt")
        viewModel.onPasswordChange("secret123")
        viewModel.submit()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.errorMessage)
        coVerify(exactly = 1) { authRepository.signIn("user@vu.lt", "secret123") }
    }
}
