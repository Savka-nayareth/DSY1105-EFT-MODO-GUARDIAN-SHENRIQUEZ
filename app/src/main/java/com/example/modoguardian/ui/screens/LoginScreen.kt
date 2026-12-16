package com.example.modoguardian.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.modoguardian.R
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Settings
import com.example.modoguardian.data.remote.ServerConfigStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.example.modoguardian.data.remote.RemoteSession
import com.example.modoguardian.model.Role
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
    val context = LocalContext.current

    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var form by remember { mutableStateOf(AuthForm()) }
    var intento by remember { mutableStateOf(false) }

    var url by remember {
        mutableStateOf(RemoteSession.baseUrl)
    }

    var key by remember {
        mutableStateOf(RemoteSession.gatewayKey)
    }

    var showConfig by remember { mutableStateOf(false) }
    var configReady by remember { mutableStateOf(false) }
    var guardandoConfig by remember { mutableStateOf(false) }

    var urlTemporal by remember { mutableStateOf("") }
    var keyTemporal by remember { mutableStateOf("") }

    var errorConfig by remember {
        mutableStateOf<String?>(null)
    }

    val scope = rememberCoroutineScope()

    fun abrirConfig() {
        urlTemporal = url
        keyTemporal = key
        errorConfig = null
        showConfig = true
    }

    LaunchedEffect(Unit) {
        val guardada = withContext(Dispatchers.IO) {
            ServerConfigStore.cargar(context.applicationContext)
        }

        if (guardada != null) {
            url = guardada.url
            key = guardada.key
        }

        configReady = true

        if (url.isBlank() || key.isBlank()) {
            abrirConfig()
        }
    }

    val errores = if (intento)
        AuthValidator.errores(mode, form)
    else emptyMap()

    val enabled = !state.loading &&
        configReady && !guardandoConfig

    fun cambiarModo(nuevo: AuthMode) {
        mode = nuevo
        intento = false
        form = form.copy(
            password = "",
            confirmar = "",
            codigoCargo = ""
        )
        viewModel.limpiarMensaje()
    }

    BackHandler(mode != AuthMode.LOGIN && enabled) {
        cambiarModo(AuthMode.LOGIN)
    }

    if (showConfig) {
        AlertDialog(
            onDismissRequest = {
                if (!guardandoConfig) showConfig = false
            },
            title = { Text("Conexión al servidor") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Configura la conexión una sola vez."
                    )

                    CampoAuth(
                        "URL HTTPS del servidor",
                        urlTemporal,
                        tipo = KeyboardType.Uri,
                        enabled = !guardandoConfig
                    ) { urlTemporal = it }

                    CampoAuth(
                        "Clave del servidor",
                        keyTemporal,
                        secreto = true,
                        enabled = !guardandoConfig
                    ) { keyTemporal = it }

                    errorConfig?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (guardandoConfig) {
                        LinearProgressIndicator(
                            Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !guardandoConfig,
                    onClick = {
                        guardandoConfig = true
                        errorConfig = null

                        scope.launch {
                            try {
                                RemoteSession.configurar(
                                    urlTemporal,
                                    keyTemporal
                                )

                                RemoteSession.api()
                                    .comprobarServidor()

                                val nuevaUrl = RemoteSession.baseUrl
                                val nuevaKey = RemoteSession.gatewayKey

                                withContext(Dispatchers.IO) {
                                    ServerConfigStore.guardar(
                                        context.applicationContext,
                                        nuevaUrl,
                                        nuevaKey
                                    )
                                }

                                url = nuevaUrl
                                key = nuevaKey

                                viewModel.limpiarMensaje()
                                showConfig = false

                            } catch (e: CancellationException) {
                                throw e

                            } catch (e: Exception) {

                                errorConfig = when {
                                    e is HttpException &&
                                        e.code() == 401 ->
                                        "Clave del servidor inválida"

                                    e is IllegalArgumentException ->
                                        "Revisa la URL HTTPS y la clave"

                                    e is IOException ->
                                        "No se pudo conectar al servidor"

                                    else ->
                                        "No se pudo guardar la conexión"
                                }
                            } finally {
                                guardandoConfig = false
                            }
                        }
                    }
                ) {
                    Text("Guardar conexión")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !guardandoConfig,
                    onClick = { showConfig = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    Box(
        Modifier.fillMaxSize(),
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
            Box(
                Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(
                        id = R.drawable.guardian_logo
                    ),
                    contentDescription = "Logo de Modo Guardián",
                    modifier = Modifier.size(96.dp)
                )

                IconButton(
                    modifier = Modifier.align(Alignment.TopEnd),
                    enabled = enabled,
                    onClick = { abrirConfig() }
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Ajustes de conexión"
                    )
                }
            }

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

            if (mode == AuthMode.REGISTRO) {

                Text(
                    "Selecciona tu cargo",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(
                        Role.ADMINISTRADOR to "Administrador",
                        Role.SUPERVISOR to "Supervisor",
                        Role.OPERADOR to "Operador"
                    ).forEach { (rol, nombre) ->

                        val activo = form.rol == rol

                        OutlinedButton(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics { selected = activo },
                            enabled = enabled,
                            contentPadding = PaddingValues(
                                horizontal = 2.dp,
                                vertical = 8.dp
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (activo)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (activo)
                                    MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent,
                                contentColor = if (activo)
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            onClick = {
                                form = form.copy(
                                    rol = rol,
                                    codigoCargo = ""
                                )
                                viewModel.limpiarMensaje()
                            }
                        ) {
                            Text(
                                nombre,
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                fontWeight = if (activo)
                                    FontWeight.Bold
                                else FontWeight.Medium
                            )
                        }
                    }
                }

                AnimatedVisibility(form.rol != Role.OPERADOR) {
                    Column {
                        Text(
                            "Este cargo requiere autorización.",
                            style = MaterialTheme.typography.bodySmall
                        )

                        CampoAuth(
                            "Código de autorización",
                            form.codigoCargo,
                            secreto = true,
                            enabled = enabled,
                            error = errores["codigoCargo"]
                        ) {
                            form = form.copy(codigoCargo = it)
                        }
                    }
                }

                CampoAuth(
                    "Nombre", form.nombre,
                    enabled = enabled,
                    error = errores["nombre"]
                ) { form = form.copy(nombre = it) }

                CampoAuth(
                    "Apellido", form.apellido,
                    enabled = enabled,
                    error = errores["apellido"]
                ) { form = form.copy(apellido = it) }

                CampoAuth(
                    "Domicilio", form.domicilio,
                    enabled = enabled,
                    error = errores["domicilio"]
                ) { form = form.copy(domicilio = it) }

                CampoAuth(
                    "Teléfono", form.telefono,
                    tipo = KeyboardType.Phone,
                    enabled = enabled,
                    error = errores["telefono"]
                ) { form = form.copy(telefono = it) }
            }

            if (mode != AuthMode.RESTABLECER) {
                CampoAuth(
                    "Correo electrónico", form.email,
                    tipo = KeyboardType.Email,
                    enabled = enabled,
                    error = errores["email"]
                ) { form = form.copy(email = it) }
            }

            if (mode == AuthMode.RESTABLECER) {
                CampoAuth(
                    "Código de recuperación", form.codigo,
                    secreto = true,
                    enabled = enabled,
                    error = errores["codigo"]
                ) { form = form.copy(codigo = it) }
            }

            if (mode != AuthMode.RECUPERAR) {
                CampoAuth(
                    "Contraseña", form.password,
                    secreto = true,
                    enabled = enabled,
                    error = errores["password"]
                ) { form = form.copy(password = it) }
            }

            if (mode == AuthMode.REGISTRO ||
                mode == AuthMode.RESTABLECER) {
                CampoAuth(
                    "Confirmar contraseña", form.confirmar,
                    secreto = true,
                    enabled = enabled,
                    error = errores["confirmar"]
                ) { form = form.copy(confirmar = it) }
            }

            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            state.mensaje?.let {
                Text(it, color = MaterialTheme.colorScheme.primary)
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                onClick = {
                    if (url.isBlank() || key.isBlank()) {
                        abrirConfig()
                    } else {
                        intento = true
                        viewModel.enviar(
                            mode, form, url, key, onAuthenticated
                        ) { cambiarModo(it) }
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

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled,
                    onClick = {
                        if (url.isBlank() || key.isBlank()) {
                            abrirConfig()
                        } else {
                            intento = false
                            viewModel.iniciarGoogle(
                                context, url, key, onAuthenticated
                            )
                        }
                    }
                ) {
                    Text("Continuar con Google")
                }

                TextButton(
                    enabled = enabled,
                    onClick = { cambiarModo(AuthMode.REGISTRO) }
                ) {
                    Text("Crear una cuenta")
                }

                TextButton(
                    enabled = enabled,
                    onClick = { cambiarModo(AuthMode.RECUPERAR) }
                ) {
                    Text("¿Olvidaste tu contraseña?")
                }

            } else {

                TextButton(
                    enabled = enabled,
                    onClick = { cambiarModo(AuthMode.LOGIN) }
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
    error: String? = null,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        enabled = enabled,
        isError = error != null,
        supportingText = if (error != null) {
            { Text(error) }
        } else null,
        trailingIcon = if (error != null) {
            {
                Icon(
                    Icons.Default.Error,
                    contentDescription = "Campo inválido"
                )
            }
        } else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (secreto)
                KeyboardType.Password
            else tipo
        ),
        visualTransformation = if (secreto)
            PasswordVisualTransformation()
        else VisualTransformation.None
    )
}
