package com.example.modoguardian.data.remote

import com.example.modoguardian.model.User
import com.example.modoguardian.model.Role
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import okhttp3.OkHttpClient
import java.net.URI
import java.util.concurrent.TimeUnit

data class UsuarioRemoto(
    val id: String,
    val nombre: String,
    val apellido: String,
    val domicilio: String,
    val telefono: String,
    val email: String,
    val rol: String
) {
    fun toUser() = User(
        id = id,
        nombre = "$nombre $apellido".trim(),
        email = email,
        rol = Role.valueOf(rol)
    )
}

data class SesionRemota(
    val token: String,
    val usuario: UsuarioRemoto
)

data class Credenciales(
    val email: String,
    val password: String
)

data class RegistroRemoto(
    val nombre: String,
    val apellido: String,
    val domicilio: String,
    val telefono: String,
    val email: String,
    val password: String,
    val confirmarPassword: String
)

data class PerfilRemoto(
    val nombre: String,
    val apellido: String,
    val domicilio: String,
    val telefono: String
)

data class Recuperacion(val email: String)

data class Restablecimiento(
    val token: String,
    val password: String
)

interface GuardianApi {

    @POST("auth/login")
    suspend fun login(
        @Body datos: Credenciales
    ): SesionRemota

    @POST("auth/register")
    suspend fun register(
        @Body datos: RegistroRemoto
    ): SesionRemota

    @GET("auth/me")
    suspend fun me(): UsuarioRemoto

    @PUT("auth/profile")
    suspend fun profile(
        @Body datos: PerfilRemoto
    ): UsuarioRemoto

    @POST("auth/recover")
    suspend fun recover(
        @Body datos: Recuperacion
    ): Map<String, String>

    @POST("auth/reset")
    suspend fun reset(
        @Body datos: Restablecimiento
    )

    @POST("auth/logout")
    suspend fun logout(
        @Header("Authorization") authorization: String
    )
}

object RemoteSession {

    private var servicio: GuardianApi? = null

    var baseUrl: String = ""
        private set

    var gatewayKey: String = ""
        private set

    @Volatile
    var token: String? = null

    fun configurar(url: String, key: String) {

        val direccion = url.trim().trimEnd('/')
        val uri = URI(direccion)

        require(
            uri.scheme == "https" &&
            uri.host != null &&
            uri.userInfo == null &&
            uri.query == null &&
            uri.fragment == null &&
            uri.path.isNullOrEmpty()
        ) {
            "Ingresa una URL HTTPS válida"
        }

        require(key.isNotBlank()) {
            "Ingresa la clave del servidor"
        }

        baseUrl = "$direccion/"
        gatewayKey = key.trim()

        val client = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->

                val original = chain.request()

                val request = original.newBuilder()
                    .header("X-Guardian-Key", key.trim())

                if (original.header("Authorization") == null) {
                    token?.let {
                        request.header(
                            "Authorization", "Bearer $it"
                        )
                    }
                }

                chain.proceed(request.build())
            }
            .build()

        servicio = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GuardianApi::class.java)
    }

    fun api(): GuardianApi =
        checkNotNull(servicio) {
            "Falta configurar el servidor"
        }
}
