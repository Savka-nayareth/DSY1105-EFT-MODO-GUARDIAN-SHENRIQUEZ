package com.example.modoguardian.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.modoguardian.data.remote.*
import com.example.modoguardian.model.User
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

enum class AuthMode {
    LOGIN, REGISTRO, RECUPERAR, RESTABLECER
}

data class AuthState(
    val loading: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
)

data class AuthForm(
    val email: String = "",
    val password: String = "",
    val confirmar: String = "",
    val nombre: String = "",
    val apellido: String = "",
    val domicilio: String = "",
    val telefono: String = "",
    val codigo: String = ""
)

object AuthValidator {

    fun validar(
        mode: AuthMode,
        form: AuthForm
    ): String? {

        if (mode != AuthMode.RESTABLECER &&
            !Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")
                .matches(form.email.trim())
        ) return "Ingresa un correo válido"

        if (mode == AuthMode.LOGIN &&
            form.password.isBlank()
        ) return "Ingresa tu contraseña"

        if (mode == AuthMode.REGISTRO) {

            if (listOf(
                form.nombre, form.apellido,
                form.domicilio, form.telefono
            ).any { it.isBlank() }) {
                return "Completa todos los campos"
            }

            if (!Regex("""^\+?[0-9\s-]{8,16}$""")
                .matches(form.telefono.trim())) {
                return "Ingresa un teléfono válido"
            }
        }

        if (mode == AuthMode.RESTABLECER &&
            form.codigo.isBlank()
        ) return "Ingresa el código de recuperación"

        if (mode == AuthMode.REGISTRO ||
            mode == AuthMode.RESTABLECER
        ) {

            if (form.password.length < 8)
                return "Mínimo 8 caracteres"

            if (form.password != form.confirmar)
                return "Las contraseñas no coinciden"
        }

        return null
    }
}

class LoginViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthState())

    val uiState = _uiState.asStateFlow()

    fun limpiarMensaje() {
        if (!_uiState.value.loading) {
            _uiState.value = AuthState()
        }
    }

    fun enviar(
        mode: AuthMode,
        form: AuthForm,
        url: String,
        key: String,
        onAuthenticated: (User) -> Unit,
        onModeChange: (AuthMode) -> Unit
    ) {

        if (_uiState.value.loading) return

        val error = AuthValidator.validar(mode, form)

        if (error != null) {
            _uiState.value = AuthState(error = error)
            return
        }

        _uiState.value = AuthState(loading = true)

        viewModelScope.launch {

            try {

                RemoteSession.configurar(url, key)

                val api = RemoteSession.api()

                when (mode) {

                    AuthMode.LOGIN -> {

                        val session = api.login(
                            Credenciales(
                                form.email.trim(),
                                form.password
                            )
                        )

                        val user = session.usuario.toUser()
                        RemoteSession.token = session.token
                        _uiState.value = AuthState()
                        onAuthenticated(user)
                    }

                    AuthMode.REGISTRO -> {

                        val session = api.register(
                            RegistroRemoto(
                                form.nombre.trim(),
                                form.apellido.trim(),
                                form.domicilio.trim(),
                                form.telefono.trim(),
                                form.email.trim(),
                                form.password,
                                form.confirmar
                            )
                        )

                        val user = session.usuario.toUser()
                        RemoteSession.token = session.token
                        _uiState.value = AuthState()
                        onAuthenticated(user)
                    }

                    AuthMode.RECUPERAR -> {

                        api.recover(
                            Recuperacion(form.email.trim())
                        )

                        onModeChange(AuthMode.RESTABLECER)

                        _uiState.value = AuthState(
                            mensaje = "Si la cuenta existe, se procesará la recuperación."
                        )
                    }

                    AuthMode.RESTABLECER -> {

                        api.reset(
                            Restablecimiento(
                                form.codigo.trim(),
                                form.password
                            )
                        )

                        onModeChange(AuthMode.LOGIN)

                        _uiState.value = AuthState(
                            mensaje = "Contraseña actualizada"
                        )
                    }
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                val mensaje = when (e) {

                    is HttpException -> when (e.code()) {
                        400 -> "Revisa los datos ingresados"
                        401 -> "Credenciales incorrectas"
                        403 -> "Acceso no autorizado"
                        409 -> "El correo ya está registrado"
                        else -> "Error del servidor"
                    }

                    is IOException ->
                        "No se pudo conectar al servidor"

                    is IllegalArgumentException ->
                        "Revisa la URL y clave del servidor"

                    else -> "Ocurrió un error inesperado"
                }

                _uiState.value = AuthState(error = mensaje)
            }
        }
    }

    fun cerrarSesion() {

        val token = RemoteSession.token

        RemoteSession.token = null

        _uiState.value = AuthState()

        if (token != null) {

            val api = RemoteSession.api()

            viewModelScope.launch {
                try {
                    api.logout("Bearer $token")
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Sesión local cerrada sin conexión.
                }
            }
        }
    }
}
