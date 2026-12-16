package com.example.modoguardian

import com.example.modoguardian.viewmodel.*
import org.junit.Assert.*
import org.junit.Test

class AuthValidatorTest {

    private val valido = AuthForm(
        email = "prueba@guardian.test",
        password = "Guardian123",
        confirmar = "Guardian123",
        nombre = "Usuario",
        apellido = "Prueba",
        domicilio = "Santiago",
        telefono = "+56912345678",
        codigo = "ABC123"
    )

    @Test
    fun loginValido() {
        assertNull(AuthValidator.validar(AuthMode.LOGIN, valido))
    }

    @Test
    fun correoInvalido() {
        assertNotNull(AuthValidator.validar(
            AuthMode.LOGIN, valido.copy(email = "incorrecto")
        ))
    }

    @Test
    fun claveVacia() {
        assertNotNull(AuthValidator.validar(
            AuthMode.LOGIN, valido.copy(password = "")
        ))
    }

    @Test
    fun registroValido() {
        assertNull(AuthValidator.validar(AuthMode.REGISTRO, valido))
    }

    @Test
    fun registroIncompleto() {
        assertNotNull(AuthValidator.validar(
            AuthMode.REGISTRO, valido.copy(nombre = "")
        ))
    }

    @Test
    fun telefonoInvalido() {
        assertNotNull(AuthValidator.validar(
            AuthMode.REGISTRO, valido.copy(telefono = "ABC")
        ))
    }

    @Test
    fun claveCorta() {
        assertNotNull(AuthValidator.validar(
            AuthMode.REGISTRO, valido.copy(password = "123")
        ))
    }

    @Test
    fun clavesDiferentes() {
        assertNotNull(AuthValidator.validar(
            AuthMode.REGISTRO, valido.copy(confirmar = "OtraClave")
        ))
    }

    @Test
    fun recuperarClave() {
        assertNull(AuthValidator.validar(AuthMode.RECUPERAR, valido))
    }

    @Test
    fun restablecerClave() {
        assertNull(AuthValidator.validar(AuthMode.RESTABLECER, valido))
    }

    @Test
    fun restablecerSinCodigo() {
        assertNotNull(AuthValidator.validar(
            AuthMode.RESTABLECER, valido.copy(codigo = "")
        ))
    }
}
