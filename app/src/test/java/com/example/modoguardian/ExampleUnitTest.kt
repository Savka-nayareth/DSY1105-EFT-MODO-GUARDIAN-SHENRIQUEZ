package com.example.modoguardian

import com.example.modoguardian.model.Role
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun existenCuatroRoles() {
        assertEquals(4, Role.entries.size)
    }

    @Test
    fun verificarPermisos() {
        assertTrue(Role.ADMINISTRADOR.puedeGestionarIncidentes)
        assertTrue(Role.SUPERVISOR.puedeGestionarIncidentes)
        assertTrue(Role.OPERADOR.puedeGestionarIncidentes)
        assertFalse(Role.AUDITOR.puedeGestionarIncidentes)
    }
}
