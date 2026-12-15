package com.example.modoguardian

import com.example.modoguardian.data.EventsRepository
import com.example.modoguardian.data.GuardianRepository
import com.example.modoguardian.model.*
import com.example.modoguardian.ui.state.UiState
import com.example.modoguardian.viewmodel.EventsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class EventsViewModelTest {

    private val evento = Event(
        id = "EVT-TEST",
        titulo = "Alarma de prueba",
        descripcion = "Movimiento detectado",
        ubicacion = "Acceso principal",
        prioridad = Prioridad.ALTA,
        estado = EstadoEvento.PENDIENTE,
        fechaHora = "2026-12-15 12:00"
    )

    private fun usuario(rol: Role) =
        User("test", "Usuario prueba", "test@guardian.test", rol)

    private inner class FakeRepository : EventsRepository {

        var actualizaciones = 0
        var reportes = 0
        var errorCarga = false
        var resultado = true

        override suspend fun inicializarEventos() {
            if (errorCarga) error("Error de prueba")
        }

        override fun observarEventos() = flowOf(listOf(evento))

        override suspend fun registrarReporte(
            evento: Event, usuario: User
        ): Boolean {
            reportes++
            return resultado
        }

        override suspend fun actualizarEstadoEvento(
            usuario: User?,
            eventoId: String,
            nuevoEstado: EstadoEvento,
            fotoUri: String?,
            motivoCierre: MotivoCierre?
        ): Boolean {
            actualizaciones++
            return resultado
        }
    }

    @Before
    fun preparar() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun cargaEventos() = runTest {
        val vm = EventsViewModel(FakeRepository())
        advanceUntilIdle()
        assertEquals(
            UiState.Success(listOf(evento)),
            vm.eventsState.value
        )
    }

    @Test
    fun seleccionaEvento() = runTest {
        val vm = EventsViewModel(FakeRepository())
        advanceUntilIdle()
        vm.seleccionarEventoPorId(evento.id)
        assertEquals(evento, vm.selectedEvent.value)
        vm.limpiarSeleccion()
        assertNull(vm.selectedEvent.value)
    }

    @Test
    fun auditorNoModifica() = runTest {
        val repo = FakeRepository()
        val vm = EventsViewModel(repo)
        advanceUntilIdle()
        vm.confirmarAlerta(usuario(Role.AUDITOR), evento.id)
        advanceUntilIdle()
        assertEquals(0, repo.actualizaciones)
        assertNotNull(vm.operationError.value)
    }

    @Test
    fun operadorConfirmaAlerta() = runTest {
        val repo = FakeRepository()
        val vm = EventsViewModel(repo)
        advanceUntilIdle()
        vm.confirmarAlerta(usuario(Role.OPERADOR), evento.id)
        advanceUntilIdle()
        assertEquals(1, repo.actualizaciones)
        assertEquals(
            "Alerta confirmada correctamente",
            vm.operationMessage.value
        )
    }

    @Test
    fun supervisorCreaReporte() = runTest {
        val repo = FakeRepository()
        val vm = EventsViewModel(repo)
        advanceUntilIdle()
        vm.registrarReporte(evento, usuario(Role.SUPERVISOR))
        advanceUntilIdle()
        assertEquals(1, repo.reportes)
        assertNotNull(vm.operationMessage.value)
    }

    @Test
    fun operadorNoCreaReporte() = runTest {
        val repo = FakeRepository()
        val vm = EventsViewModel(repo)
        advanceUntilIdle()
        vm.registrarReporte(evento, usuario(Role.OPERADOR))
        assertEquals(0, repo.reportes)
        assertNotNull(vm.operationError.value)
    }

    @Test
    fun manejaErrorDeCarga() = runTest {
        val repo = FakeRepository()
        repo.errorCarga = true
        val vm = EventsViewModel(repo)
        advanceUntilIdle()
        assertTrue(vm.eventsState.value is UiState.Error)
    }

    @Test
    fun manejaActualizacionFallida() = runTest {
        val repo = FakeRepository()
        repo.resultado = false
        val vm = EventsViewModel(repo)
        advanceUntilIdle()
        vm.confirmarAlerta(usuario(Role.OPERADOR), evento.id)
        advanceUntilIdle()
        assertNotNull(vm.operationError.value)
        assertFalse(vm.saving.value)
    }

    @Test
    fun repositorioRechazaAuditor() = runTest {
        assertFalse(
            GuardianRepository().actualizarEstadoEvento(
                usuario(Role.AUDITOR),
                evento.id,
                EstadoEvento.RESUELTO
            )
        )
    }
}
