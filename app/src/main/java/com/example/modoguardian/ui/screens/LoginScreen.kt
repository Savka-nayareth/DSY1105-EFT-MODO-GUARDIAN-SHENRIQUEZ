package com.example.modoguardian.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.modoguardian.data.remote.RemoteSession
import com.example.modoguardian.model.User
import com.example.modoguardian.ui.utils.WindowSizeClass
import com.example.modoguardian.ui.utils.rememberWindowSizeClass
import com.example.modoguardian.viewmodel.*

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    windowSize: WindowSizeClass = rememberWindowSizeClass(),
    onAuthenticated: (User) -> Unit = {}
) {

    val state by viewModel.uiState.collectAsState()

    var mode by remember {
        mutableStateOf(AuthMode.LOGIN)
    }

    var form by remember {
        mutableStateOf(AuthForm())
    }

    var url by remember {
        mutableStateOf(RemoteSession.baseUrl)
    }

    var key by remember {
        mutableStateOf(RemoteSession.gatewayKey)
    }

    var showConfig by remember {
        mutableStateOf(url.isBlank() || key.isBlank())
    }

    fun cambiarModo(nuevo: AuthMode) {
        mode = nuevo
        form = form.copy(password = "", confirmar = "")
        viewModel.limpiarMensaje()
    }

    BackHandler(
        mode != AuthMode.LOGIN && !state.loading
    ) {
        cambiarModo(AuthMode.LOGIN)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "Modo Guardián",
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Text(
                "MODO GUARDIÁN",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                when (mode) {
                    AuthMode.LOGIN -> "Iniciar sesión"
                    AuthMode.REGISTRO -> "Crear una cuenta"
                    AuthMode.RECUPERAR -> "Recuperar contraseña"
                    AuthMode.RESTABLECER -> "Restablecer contraseña"
                },
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedButton(
                onClick = { showConfig = !showConfig },
                enabled = !state.loading
            ) {
                Text("Configurar servidor")
            }

            AnimatedVisibility(showConfig) {

                Card(Modifier.fillMaxWidth()) {

                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {

                        CampoAuth(
                            "URL HTTPS del servidor",
                            url,
                            enabled = !state.loading
                        ) { url = it }

                        CampoAuth(
                            "Clave del servidor",
                            key,
                            secreto = true,
                            enabled = !state.loading
                        ) { key = it }
                    }
                }
            }

            if (mode == AuthMode.REGISTRO) {

                CampoAuth("Nombre", form.nombre) {
                    form = form.copy(nombre = it)
                }

                CampoAuth("Apellido", form.apellido) {
                    form = form.copy(apellido = it)
                }

                CampoAuth("Domicilio", form.domicilio) {
                    form = form.copy(domicilio = it)
                }

                CampoAuth(
                    "Teléfono",
                    form.telefono,
                    tipo = KeyboardType.Phone
                ) {
                    form = form.copy(telefono = it)
                }
            }

            if (mode != AuthMode.RESTABLECER) {

                CampoAuth(
                    "Correo electrónico",
                    form.email,
                    tipo = KeyboardType.Email
                ) {
                    form = form.copy(email = it)
                }
            }

            if (mode == AuthMode.RESTABLECER) {

                CampoAuth(
                    "Código de recuperación",
                    form.codigo,
                    secreto = true
                ) {
                    form = form.copy(codigo = it)
                }
            }

            if (mode != AuthMode.RECUPERAR) {

                CampoAuth(
                    "Contraseña",
                    form.password,
                    secreto = true
                ) {
                    form = form.copy(password = it)
                }
            }

            if (mode == AuthMode.REGISTRO ||
                mode == AuthMode.RESTABLECER
            ) {

                CampoAuth(
                    "Confirmar contraseña",
                    form.confirmar,
                    secreto = true
                ) {
                    form = form.copy(confirmar = it)
                }
            }

            state.error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error
                )
            }

            state.mensaje?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.loading,
                onClick = {
                    viewModel.enviar(
                        mode, form, url, key,
                        onAuthenticated
                    ) {
                        mode = it
                        form = form.copy(
                            password = "",
                            confirmar = ""
                        )
                    }
                }
            ) {

                if (state.loading) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )

                } else {

                    Text(
                        when (mode) {
                            AuthMode.LOGIN -> "Iniciar sesión"
                            AuthMode.REGISTRO -> "Registrarse"
                            AuthMode.RECUPERAR -> "Solicitar recuperación"
                            AuthMode.RESTABLECER -> "Cambiar contraseña"
                        }
                    )
                }
            }

            if (mode == AuthMode.LOGIN) {

                TextButton(
                    onClick = {
                        cambiarModo(AuthMode.REGISTRO)
                    },
                    enabled = !state.loading
                ) {
                    Text("Crear una cuenta")
                }

                TextButton(
                    onClick = {
                        cambiarModo(AuthMode.RECUPERAR)
                    },
                    enabled = !state.loading
                ) {
                    Text("¿Olvidaste tu contraseña?")
                }

            } else {

                TextButton(
                    onClick = {
                        cambiarModo(AuthMode.LOGIN)
                    },
                    enabled = !state.loading
                ) {
                    Text("Volver a iniciar sesión")
                }
            }
        }
    }
}

@Composable
private fun CampoAuth(
    label: String,
    value: String,
    secreto: Boolean = false,
    enabled: Boolean = true,
    tipo: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (secreto) {
                KeyboardType.Password
            } else tipo
        ),
        visualTransformation = if (secreto) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        }
    )
}
