package com.example.modoguardian.data

import android.content.Context
import android.util.Base64
import android.util.Patterns
import com.example.modoguardian.data.local.AppDatabase
import com.example.modoguardian.data.local.UserEntity
import com.example.modoguardian.model.Role
import com.example.modoguardian.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class LocalAuthRepository(context: Context) {

    private val userDao =
        AppDatabase.getDatabase(
            context.applicationContext
        ).userDao()

    private val correosDemo = setOf(
        "admin@guardian.test",
        "supervisor@guardian.test",
        "operador@guardian.test", "auditor@guardian.test"
    )

    // REGISTRAR NUEVO USUARIO

    suspend fun registrar(
        email: String,
        password: String,
        confirmarPassword: String
    ): User = withContext(Dispatchers.IO) {

        val correo = email.trim()
            .lowercase(Locale.ROOT)

        // VALIDAR CORREO ELECTRÓNICO

        require(
            Patterns.EMAIL_ADDRESS
                .matcher(correo).matches()
        ) {
            "Ingresa un correo electrónico válido."
        }

        // VALIDAR CONTRASEÑA

        require(password.length >= 8) {
            "La contraseña debe tener al menos 8 caracteres."
        }

        require(password.isNotBlank()) {
            "Ingresa una contraseña válida."
        }

        // VALIDAR CONFIRMACIÓN DE CONTRASEÑA

        require(password == confirmarPassword) {
            "Las contraseñas no coinciden."
        }

        // EVITAR EL REGISTRO DE CORREOS RESERVADOS

        require(correo !in correosDemo) {
            "Este correo está reservado."
        }

        // EVITAR CUENTAS DUPLICADAS

        require(userDao.existeEmail(correo) == 0) {
            "Ya existe una cuenta con este correo."
        }

        // GENERAR SAL DE SEGURIDAD

        val salt = ByteArray(16)

        SecureRandom().nextBytes(salt)

        // GENERAR HASH DE CONTRASEÑA

        val hash = generarHash(password, salt)

        // CREAR NUEVO USUARIO

        val usuario = UserEntity(

            id = UUID.randomUUID().toString(),

            nombre = correo.substringBefore("@"),

            apellido = "",

            domicilio = "",

            telefono = "",

            email = correo,

            passwordHash = Base64.encodeToString(
                hash,
                Base64.NO_WRAP
            ),

            passwordSalt = Base64.encodeToString(
                salt,
                Base64.NO_WRAP
            ),

            rol = Role.OPERADOR.name,

            proveedor = "LOCAL",

            googleId = null,

            fotoPerfilUri = null
        )

        // GUARDAR USUARIO EN ROOM

        userDao.registrarUsuario(usuario)

        convertirUsuario(usuario)
    }

    // INICIAR SESIÓN CON CORREO Y CONTRASEÑA

    suspend fun iniciarSesion(
        email: String,
        password: String
    ): User = withContext(Dispatchers.IO) {

        val correo = email.trim()
            .lowercase(Locale.ROOT)

        require(
            Patterns.EMAIL_ADDRESS
                .matcher(correo).matches()
        ) {
            "Ingresa un correo electrónico válido."
        }

        require(password.isNotBlank()) {
            "Ingresa tu contraseña."
        }

        // BUSCAR USUARIO EN LA BASE DE DATOS

        val usuario = userDao.buscarPorEmail(correo)
            ?: throw IllegalArgumentException(
                "Correo o contraseña incorrectos."
            )

        // VALIDAR PROVEEDOR DE AUTENTICACIÓN

        require(usuario.proveedor == "LOCAL") {
            "Esta cuenta utiliza Google. Selecciona Continuar con Google."
        }

        // RECUPERAR SAL Y HASH ALMACENADOS

        val saltGuardado = usuario.passwordSalt
            ?: throw IllegalArgumentException(
                "Credenciales incorrectas."
            )

        val hashGuardado = usuario.passwordHash
            ?: throw IllegalArgumentException(
                "Credenciales incorrectas."
            )

        val salt = Base64.decode(
            saltGuardado,
            Base64.NO_WRAP
        )

        val hashOriginal = Base64.decode(
            hashGuardado,
            Base64.NO_WRAP
        )

        // COMPROBAR CONTRASEÑA INGRESADA

        val hashIngresado = generarHash(
            password,
            salt
        )

        require(
            MessageDigest.isEqual(
                hashOriginal,
                hashIngresado
            )
        ) {
            "Correo o contraseña incorrectos."
        }

        convertirUsuario(usuario)
    }

    // PROTEGER CONTRASEÑAS CON PBKDF2

    private fun generarHash(
        password: String,
        salt: ByteArray
    ): ByteArray {

        val especificacion = PBEKeySpec(
            password.toCharArray(),
            salt,
            600000,
            256
        )

        return try {

            SecretKeyFactory.getInstance(
                "PBKDF2WithHmacSHA256"
            )
                .generateSecret(especificacion)
                .encoded

        } finally {

            especificacion.clearPassword()
        }
    }

    // CONVERTIR USUARIO ROOM AL MODELO USER

    private fun convertirUsuario(
        usuario: UserEntity
    ): User {

        return User(

            id = usuario.id,

            nombre =
                "${usuario.nombre} ${usuario.apellido}".trim(),

            email = usuario.email,

            rol = Role.OPERADOR,

            fotoPerfilUri = usuario.fotoPerfilUri
        )
    }
}