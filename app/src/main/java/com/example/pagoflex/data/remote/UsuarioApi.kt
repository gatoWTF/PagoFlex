package com.example.pagoflex.data.remote

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface UsuarioApi {

    @Multipart
    @PUT("api/usuarios/{id}/foto")
    suspend fun subirFoto(@Path("id") id: Long, @Part archivo: MultipartBody.Part): UsuarioResponse

    @GET("api/usuarios/{id}/foto")
    suspend fun descargarFoto(@Path("id") id: Long): ResponseBody

    @POST("api/usuarios/recuperacion")
    suspend fun solicitarRecuperacion(@Body datos: RecuperacionRequest): RecuperacionResponse

    @POST("api/usuarios/recuperacion/confirmar")
    suspend fun confirmarRecuperacion(@Body datos: ConfirmarRecuperacionRequest)

    @POST("api/usuarios/internos")
    suspend fun crearCuentaInterna(@Body datos: CuentaInternaRequest): UsuarioResponse

    @GET("api/usuarios/internos")
    suspend fun listarCuentasInternas(@Query("adminId") adminId: Long): List<UsuarioResponse>

    @GET("api/usuarios/{id}")
    suspend fun obtener(@Path("id") id: Long): UsuarioResponse

    @GET("api/usuarios/titular")
    suspend fun buscarTitular(@Query("rut") rut: String): TitularResponse

    @POST("api/usuarios")
    suspend fun registrar(@Body datos: RegistroRequest): UsuarioResponse

    @POST("api/usuarios/login")
    suspend fun iniciarSesion(@Body datos: LoginRequest): UsuarioResponse

    @PUT("api/usuarios/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body datos: ActualizarUsuarioRequest): UsuarioResponse

    @PUT("api/usuarios/{id}/contacto")
    suspend fun guardarContacto(@Path("id") id: Long, @Body datos: ContactoRequest): UsuarioResponse

    @PUT("api/usuarios/{id}/contrasena")
    suspend fun cambiarContrasena(@Path("id") id: Long, @Body datos: CambiarContrasenaRequest)

    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Long)
}
