package com.example.modoguardian

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.modoguardian.data.GoogleAuthRepository
import com.example.modoguardian.data.GuardianRepository
import com.example.modoguardian.model.EstadoEvento
import com.example.modoguardian.model.Role
import com.example.modoguardian.navigation.NavigationEvent
import com.example.modoguardian.navigation.Screen
import com.example.modoguardian.ui.screens.*
import com.example.modoguardian.ui.state.UiState
import com.example.modoguardian.ui.theme.ModoGuardianTheme
import com.example.modoguardian.viewmodel.AuthViewModel
import com.example.modoguardian.viewmodel.EventsViewModel
import com.example.modoguardian.viewmodel.LoginViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val camerasViewModel:
        com.example.modoguardian.viewmodel.CamerasViewModel by viewModels()


    private val authViewModel: AuthViewModel by viewModels()
    private val eventsViewModel: EventsViewModel by viewModels()
    private val loginViewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        GuardianRepository.inicializar(applicationContext)

        val googleRepository = GoogleAuthRepository(this)

        val preferences = getSharedPreferences(
            "insercode_profile_preferences",
            Context.MODE_PRIVATE
        )

        val profilePhotos = getSharedPreferences(
            "insercode_profile_photos",
            Context.MODE_PRIVATE
        )

        setContent {

            val camerasState by camerasViewModel.state.collectAsState()

            val perfil by authViewModel.perfil.collectAsState()
            val perfilEstado by authViewModel.perfilEstado.collectAsState()

            val currentUser by
                authViewModel.currentUser.collectAsState()

            val eventsState by
                eventsViewModel.eventsState.collectAsState()

            val saving by
                eventsViewModel.saving.collectAsState()

            val operationError by
                eventsViewModel.operationError.collectAsState()

            val operationMessage by
                eventsViewModel.operationMessage.collectAsState()

            val navController = rememberNavController()

            val backStackEntry by
                navController.currentBackStackEntryAsState()

            val currentRoute =
                backStackEntry?.destination?.route

            val homeRoutes = listOf(
                Screen.HomeAdmin.route,
                Screen.HomeSupervisor.route,
                Screen.HomeOperador.route,
                Screen.HomeAuditor.route
            )

            val homeRoute = when (currentUser?.rol) {
                Role.ADMINISTRADOR ->
                    Screen.HomeAdmin.route

                Role.SUPERVISOR ->
                    Screen.HomeSupervisor.route

                Role.OPERADOR ->
                    Screen.HomeOperador.route

                Role.AUDITOR ->
                    Screen.HomeAuditor.route

                else ->
                    Screen.Login.route
            }

            // CERRAR SESIÓN COMPLETAMENTE

            val cerrarSesionCompleta: () -> Unit = {

                lifecycleScope.launch {
                    runCatching {
                        googleRepository.cerrarSesion()
                    }
                }

                loginViewModel.cerrarSesion()
                authViewModel.cerrarSesion()
                eventsViewModel.cerrarSesion()
                camerasViewModel.limpiar()

                navController.navigate(Screen.Login.route) {
                    popUpTo(0) {
                        inclusive = true
                    }

                    launchSingleTop = true
                }
            }

            var darkTheme by remember {
                mutableStateOf(true)
            }

            DisposableEffect(currentUser?.id) {

                val userId = currentUser?.id

                if (userId != null) {

                    val key = "${userId}_dark_mode"

                    darkTheme = preferences.getBoolean(
                        key,
                        true
                    )

                    val listener =
                        SharedPreferences.OnSharedPreferenceChangeListener {
                            sharedPreferences, changedKey ->

                            if (changedKey == key) {

                                darkTheme =
                                    sharedPreferences.getBoolean(
                                        key,
                                        true
                                    )
                            }
                        }

                    preferences
                        .registerOnSharedPreferenceChangeListener(
                            listener
                        )

                    onDispose {
                        preferences
                            .unregisterOnSharedPreferenceChangeListener(
                                listener
                            )
                    }

                } else {

                    darkTheme = true

                    onDispose {}
                }
            }
           
            LaunchedEffect(currentUser?.id) {

                val userId = currentUser?.id

                if (userId != null) {

                    val photo = profilePhotos.getString(
                        "photo_$userId",
                        null
                    )

                    if (
                        !photo.isNullOrBlank() &&
                        photo != currentUser?.fotoPerfilUri
                    ) {
                        authViewModel.actualizarFotoPerfil(photo)
                    }
                }
            }
            
            LaunchedEffect(currentUser, currentRoute) {

                if (
                    currentRoute != null &&
                    currentRoute != Screen.Login.route &&
                    currentUser == null
                ) {

                    navController.navigate(Screen.Login.route) {

                        popUpTo(0) {
                            inclusive = true
                        }

                        launchSingleTop = true
                    }
                }
            }

            ModoGuardianTheme(darkTheme = darkTheme) {

                // CORRECCIÓN DE LA BARRA INFERIOR
                val showBottomBar =
                    currentUser != null &&
                    (
                        currentRoute in homeRoutes ||
                        currentRoute == "cameras" ||
                        currentRoute == "alerts" ||
                        currentRoute == "report" ||
                        currentRoute == Screen.Events.route ||
                        currentRoute == Screen.Perfil.route
                    )

                fun navigateToTab(route: String) {

                    if (
                        currentUser == null ||
                        route == Screen.Login.route
                    ) {
                        return
                    }

                    navController.navigate(route) {

                        popUpTo(homeRoute) {
                            saveState = true
                        }

                        launchSingleTop = true
                        restoreState = true
                    }
                }

                Scaffold(

                    bottomBar = {

                        if (showBottomBar) {

                            NavigationBar(
                                containerColor =
                                    MaterialTheme.colorScheme.surface
                            ) {

                                // BOTÓN INICIO

                                NavigationBarItem(

                                    selected = currentRoute in homeRoutes,

                                    onClick = {
                                        navigateToTab(homeRoute)
                                    },

                                    icon = {
                                        Icon(
                                            Icons.Default.Home,
                                            contentDescription = "Inicio"
                                        )
                                    },

                                    label = {
                                        Text("Inicio")
                                    }
                                )

                                // BOTÓN CÁMARAS

                                NavigationBarItem(

                                    selected = currentRoute == "cameras",

                                    onClick = {
                                        navigateToTab("cameras")
                                    },

                                    icon = {
                                        Icon(
                                            Icons.Default.Videocam,
                                            contentDescription = "Cámaras"
                                        )
                                    },

                                    label = {
                                        Text("Cámaras")
                                    }
                                )

                                // BOTÓN EVENTOS

                                NavigationBarItem(

                                    selected =
                                        currentRoute == Screen.Events.route,

                                    onClick = {
                                        navigateToTab(Screen.Events.route)
                                    },

                                    icon = {
                                        Icon(
                                            Icons.Default.Event,
                                            contentDescription = "Eventos"
                                        )
                                    },

                                    label = {
                                        Text("Eventos")
                                    }
                                )

                                // BOTÓN ALERTAS
                                NavigationBarItem(

                                    selected = currentRoute == "alerts",

                                    onClick = {
                                        navigateToTab("alerts")
                                    },

                                    icon = {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = "Alertas"
                                        )
                                    },

                                    label = {
                                        Text("Alertas")
                                    }
                                )

                                // BOTÓN REPORTE: EXCLUSIVO PARA SUPERVISORES
                                if (currentUser?.rol == Role.SUPERVISOR) {

                                    NavigationBarItem(

                                        selected = currentRoute == "report",

                                        onClick = {
                                            navigateToTab("report")
                                        },

                                        icon = {
                                            Icon(
                                                Icons.Default.AddCircle,
                                                contentDescription =
                                                    "Crear reporte"
                                            )
                                        },

                                        label = {
                                            Text("Reporte")
                                        }
                                    )
                                }

                                // BOTÓN PERFIL

                                NavigationBarItem(

                                    selected =
                                        currentRoute == Screen.Perfil.route,

                                    onClick = {
                                        navigateToTab(Screen.Perfil.route)
                                    },

                                    icon = {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = "Perfil"
                                        )
                                    },

                                    label = {
                                        Text("Perfil")
                                    }
                                )
                            }
                        }
                    }

                ) { scaffoldPadding ->

                    NavHost(

                        navController = navController,

                        startDestination = Screen.Login.route,

                        modifier = Modifier.padding(scaffoldPadding)

                    ) {

                        // PANTALLA DE INICIO DE SESIÓN

                        composable(Screen.Login.route) {

                            LoginScreen(

                                viewModel = loginViewModel,

                                onAuthenticated = { usuario ->

                                    authViewModel.seleccionarUsuario(usuario)
                                    camerasViewModel.cargar()
                                    eventsViewModel.limpiarSeleccion()
                                    eventsViewModel.cargarEventos()

                                    val destino = when (usuario.rol) {

                                        Role.ADMINISTRADOR ->
                                            Screen.HomeAdmin.route

                                        Role.SUPERVISOR ->
                                            Screen.HomeSupervisor.route

                                        Role.OPERADOR ->
                                            Screen.HomeOperador.route

                                        Role.AUDITOR ->
                                            Screen.HomeAuditor.route
                                    }

                                    navController.navigate(destino) {

                                        popUpTo(Screen.Login.route) {
                                            inclusive = true
                                        }

                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // PANTALLAS PRINCIPALES POR ROL

                        homeRoutes.forEach { route ->

                            composable(route) {

                                HomeScreen(
                                    camarasRemotas = camerasState.camaras,


                                    user = currentUser,

                                    eventsState = eventsState,

                                    onOpenEvents = {
                                        navigateToTab(Screen.Events.route)
                                    },

                                    onOpenProfile = {
                                        navigateToTab(Screen.Perfil.route)
                                    },

                                    onOpenCameras = {
                                        navigateToTab("cameras")
                                    },

                                    onOpenAlerts = {
                                        navigateToTab("alerts")
                                    },

                                    onOpenEvent = { eventId ->

                                        eventsViewModel
                                            .seleccionarEventoPorId(eventId)

                                        navController.navigate(
                                            Screen.EventDetail
                                                .createRoute(eventId)
                                        )
                                    },

                                    onLogout = cerrarSesionCompleta
                                )
                            }
                        }

                        // PANTALLA DE CÁMARAS

                        composable("cameras") {

                            LaunchedEffect(currentUser?.id) {
                                camerasViewModel.cargar()
                            }

                            CamerasScreen(
                                state = camerasState,
                                onActualizar = { camerasViewModel.cargar() },

                                onCrear = if (currentUser?.rol == Role.ADMINISTRADOR) {
                                    { datos ->
                                        camerasViewModel.guardar(
                                            currentUser?.rol, datos, false
                                        )
                                    }
                                } else null,


                                onBack = {
                                    navController.popBackStack()
                                },

                                onCameraClick = { cameraId ->

                                    navController.navigate(
                                        "camera/$cameraId"
                                    )
                                }
                            )
                        }

                        // DETALLE DE CÁMARA

                        composable("camera/{cameraId}") { entry ->

                            val cameraId =
                                entry.arguments
                                    ?.getString("cameraId")
                                    .orEmpty()

                            CameraDetailScreen(
                                state = camerasState,
                                rol = currentUser?.rol,
                                onGuardar = {
                                    camerasViewModel.guardar(currentUser?.rol, it, true)
                                },
                                onCambiarEstado = {
                                    camerasViewModel.cambiarEstado(currentUser?.rol, it)
                                },
                                onEliminar = {
                                    camerasViewModel.eliminar(currentUser?.rol, it)
                                },


                                cameraId = cameraId,

                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        // PANTALLA DE ALERTAS

                        composable("alerts") {

                            AlertsScreen(
                                canEdit = currentUser?.rol?.puedeGestionarIncidentes == true,

                                eventsState = eventsState,

                                onBack = {
                                    navController.popBackStack()
                                },

                                onStatusChange = { eventId, status ->

                                    eventsViewModel.cambiarEstadoEvento(
                                        usuario = currentUser,

                                        eventoId = eventId,

                                        nuevoEstado = status
                                    )
                                },

                                onCloseWithReason = { eventId, reason ->

                                    eventsViewModel.cambiarEstadoEvento(
                                        usuario = currentUser,

                                        eventoId = eventId,

                                        nuevoEstado = EstadoEvento.RESUELTO,

                                        motivoCierre = reason
                                    )
                                },

                                saving = saving,

                                operationError = operationError,

                                operationMessage = operationMessage
                            )
                        }

                        // PANTALLA DE REPORTES

                        composable("report") {

                            if (currentUser?.rol == Role.SUPERVISOR) {

                                ReportIncidentScreen(

                                    currentUser = currentUser,

                                    saving = saving,

                                    operationError = operationError,

                                    operationMessage = operationMessage,

                                    onBack = {
                                        navController.popBackStack()
                                    },

                                    onSave = { evento, usuario ->

                                        eventsViewModel.registrarReporte(

                                            evento = evento,

                                            usuario = usuario
                                        )
                                    }
                                )

                            } else {

                                LaunchedEffect(Unit) {
                                    navController.popBackStack()
                                }
                            }
                        }

                        // PANTALLA DE EVENTOS

                        composable(Screen.Events.route) {

                            EventsScreen(

                                currentUser = currentUser,

                                eventsState = eventsState,

                                onEventClick = { eventId ->

                                    eventsViewModel
                                        .seleccionarEventoPorId(eventId)

                                    navController.navigate(
                                        Screen.EventDetail
                                            .createRoute(eventId)
                                    )
                                },

                                onNavigateToProfile = {
                                    navigateToTab(Screen.Perfil.route)
                                },

                                onNavigateToAdmin = {

                                    if (
                                        currentUser?.rol ==
                                        Role.ADMINISTRADOR
                                    ) {

                                        navController.navigate(
                                            Screen.Admin.route
                                        )
                                    }
                                }
                            )
                        }

                        // DETALLE DE EVENTOS

                        composable(Screen.EventDetail.route) { entry ->

                            val eventId =
                                entry.arguments
                                    ?.getString("eventId")
                                    .orEmpty()

                            val selectedEvent =
                                when (val state = eventsState) {

                                    is UiState.Success ->
                                        state.data.find {
                                            it.id == eventId
                                        }

                                    else -> null
                                }

                            EventDetailScreen(

                                onEditar = if (
                                    currentUser?.rol == Role.ADMINISTRADOR ||
                                    currentUser?.rol == Role.SUPERVISOR
                                ) {
                                    { evento ->
                                        eventsViewModel.editarEvento(
                                            currentUser, evento
                                        )
                                    }
                                } else null,

                                onEliminar = if (
                                    currentUser?.rol == Role.ADMINISTRADOR
                                ) {
                                    {
                                        eventsViewModel.eliminarEvento(
                                            currentUser, eventId
                                        )
                                    }
                                } else null,

                                crudError = operationError,
                                crudMensaje = operationMessage,
                                crudOcupado = saving,

                                canEdit = currentUser?.rol?.puedeGestionarIncidentes == true,

                                event = selectedEvent,

                                onBack = {
                                    navController.popBackStack()
                                },

                                onStatusChange = { status, photoUri ->

                                    eventsViewModel.cambiarEstadoEvento(
                                        usuario = currentUser,

                                        eventoId = eventId,

                                        nuevoEstado = status,

                                        fotoUri = photoUri
                                    )
                                },

                                onCloseWithReason = { reason, photoUri ->

                                    eventsViewModel.cambiarEstadoEvento(
                                        usuario = currentUser,

                                        eventoId = eventId,

                                        nuevoEstado = EstadoEvento.RESUELTO,

                                        motivoCierre = reason,

                                        fotoUri = photoUri
                                    )
                                }
                            )
                        }

                        // PANTALLA DE PERFIL

                        composable(Screen.Perfil.route) {

                            LaunchedEffect(currentUser?.id) {
                                authViewModel.cargarPerfil()
                            }

                            ProfileScreen(
                                perfil = perfil,
                                perfilEstado = perfilEstado,
                                onGuardarPerfil = {
                                    authViewModel.actualizarPerfil(it)
                                },


                                user = currentUser,

                                onBack = {
                                    navController.popBackStack()
                                },

                                onOpenCameras = {
                                    navigateToTab("cameras")
                                },

                                onPhotoUpdated = { uri ->

                                    val userId = currentUser?.id

                                    if (userId != null) {

                                        profilePhotos.edit()

                                            .putString(
                                                "photo_$userId",
                                                uri
                                            )

                                            .apply()
                                    }

                                    authViewModel.actualizarFotoPerfil(uri)
                                },

                                onLogout = cerrarSesionCompleta
                            )
                        }

                        // PANTALLA DE ADMINISTRACIÓN

                        composable(Screen.Admin.route) {

                            if (
                                currentUser?.rol ==
                                Role.ADMINISTRADOR
                            ) {

                                EventsScreen(

                                    currentUser = currentUser,

                                    eventsState = eventsState,

                                    onEventClick = { eventId ->

                                        eventsViewModel
                                            .seleccionarEventoPorId(eventId)

                                        navController.navigate(
                                            Screen.EventDetail
                                                .createRoute(eventId)
                                        )
                                    },

                                    onNavigateToProfile = {
                                        navigateToTab(Screen.Perfil.route)
                                    },

                                    onNavigateToAdmin = {}
                                )

                            } else {

                                LaunchedEffect(Unit) {
                                    navController.popBackStack()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}