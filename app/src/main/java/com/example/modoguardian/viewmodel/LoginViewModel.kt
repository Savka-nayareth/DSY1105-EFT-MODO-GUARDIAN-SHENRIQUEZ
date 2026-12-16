package com.example.modoguardian.viewmodel

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.exceptions.GetCredentialException
import com.example.modoguardian.data.GoogleAuthRepository
import com.example.modoguardian.model.Role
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
    val codigo: String = "",
    val rol: Role = Role.OPERADOR,
    val codigoCargo: String = ""
)

object AuthValidator {

    fun errores(
        mode: AuthMode,
        form: AuthForm
    ): Map<String, String> {
        val errores = linkedMapOf<String, String>()

        if (mode != AuthMode.RESTABLECER &&
            (!Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")
                .matches(form.email.trim()) ||
                form.email.length > 150)
        ) errores["email"] = "Ingresa un correo válido"

        if (mode == AuthMode.LOGIN && form.password.isBlank())
            errores["password"] = "Ingresa tu contraseña"

        if (mode == AuthMode.REGISTRO) {
            if (form.nombre.isBlank() || form.nombre.length > 100)
                errores["nombre"] = "Ingresa un nombre válido"

            if (form.apellido.isBlank() || form.apellido.length > 100)
                errores["apellido"] = "Ingresa un apellido válido"

            if (form.domicilio.isBlank() || form.domicilio.length > 200)
                errores["domicilio"] = "Ingresa tu domicilio"

            if (!Regex("""^\+?[0-9\s-]{8,16}$""")
                .matches(form.telefono.trim()))
                errores["telefono"] = "Ingresa un teléfono válido"

            if (form.rol == Role.AUDITOR)
                errores["rol"] = "Selecciona un cargo válido"

            if (form.rol != Role.OPERADOR &&
                form.rol != Role.AUDITOR &&
                form.codigoCargo.isBlank())
                errores["codigoCargo"] = "Ingresa el código de autorización"
        }

        if (mode == AuthMode.RESTABLECER && form.codigo.isBlank())
            errores["codigo"] = "Ingresa el código de recuperación"

        if (mode == AuthMode.REGISTRO ||
            mode == AuthMode.RESTABLECER) {

            if (form.password.length < 8 ||
                form.password.toByteArray(Charsets.UTF_8).size > 72)
                errores["password"] = "Usa al menos 8 caracteres y hasta 72 bytes"

            if (form.password != form.confirmar)
                errores["confirmar"] = "Las contraseñas no coinciden"
        }

        return errores
    }

    fun validar(mode: AuthMode, form: AuthForm): String? =
        errores(mode, form).values.firstOrNull()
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
                                form.confirmar,
                                form.rol.name,
                                form.codigoCargo.trim().ifBlank { null }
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
                        403 -> if (mode == AuthMode.REGISTRO)
                            "Código de cargo inválido o acceso no autorizado"
                        else "Acceso no autorizado"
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

    fun iniciarGoogle(
        context: Context,
        url: String,
        key: String,
        onAuthenticated: (User) -> Unit
    ) {
        if (_uiState.value.loading) return

        _uiState.value = AuthState(loading = true)

        viewModelScope.launch {
            try {
                RemoteSession.configurar(url, key)

                val user = GoogleAuthRepository(context)
                    .iniciarSesion()

                _uiState.value = AuthState()
                onAuthenticated(user)

            } catch (e: CancellationException) {
                _uiState.value = AuthState()
                throw e

            } catch (e: Exception) {

                val mensaje = when (e) {
                    is GetCredentialCancellationException ->
                        "Inicio con Google cancelado"

                    is NoCredentialException ->
                        "No se encontró una cuenta de Google"

                    is GetCredentialException ->
                        "Revisa la configuración de Google"

                    is HttpException -> when (e.code()) {
                        401 -> "No se pudo verificar Google o la clave del servidor"
                        403 -> "Cuenta no autorizada"
                        409 -> "El correo ya tiene una cuenta registrada"
                        else -> "Error de autenticación"
                    }

                    is IOException ->
                        "No se pudo conectar al servidor"

                    else ->
                        "No fue posible iniciar sesión con Google"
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
