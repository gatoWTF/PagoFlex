package com.example.pagoflex.data

import com.example.pagoflex.data.remote.ActualizarUsuarioRequest
import com.example.pagoflex.data.remote.CambiarContrasenaRequest
import com.example.pagoflex.data.remote.ConfirmarRecuperacionRequest
import com.example.pagoflex.data.remote.ContactoRequest
import com.example.pagoflex.data.remote.CuentaInternaRequest
import com.example.pagoflex.data.remote.ErrorApi
import com.example.pagoflex.data.remote.LoginRequest
import com.example.pagoflex.data.remote.RecuperacionRequest
import com.example.pagoflex.data.remote.RecuperacionResponse
import com.example.pagoflex.data.remote.RegistroRequest
import com.example.pagoflex.data.remote.RetrofitClient
import com.example.pagoflex.data.remote.UsuarioApi
import com.example.pagoflex.data.remote.aUsuario
import com.example.pagoflex.model.Usuario
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

class UsuarioRepository(
    private val usuarioApi: UsuarioApi = RetrofitClient.usuarioApi
) {

    suspend fun subirFoto(id: Long, jpg: ByteArray): Usuario {
        val cuerpo = jpg.toRequestBody("image/jpeg".toMediaType())
        val archivo = MultipartBody.Part.createFormData("archivo", "perfil.jpg", cuerpo)
        return llamar { usuarioApi.subirFoto(id, archivo) }.aUsuario()
    }

    suspend fun descargarFoto(url: String): ByteArray? = try {
        usuarioApi.descargarFoto(url.removePrefix("/")).bytes()
    } catch (e: HttpException) {
        if (e.code() == 404) null else throw Exception(mensajeDelServidor(e))
    } catch (e: IOException) {
        throw Exception("No se pudo conectar con el servidor")
    }

    suspend fun solicitarRecuperacion(correo: String): RecuperacionResponse =
        llamar { usuarioApi.solicitarRecuperacion(RecuperacionRequest(correo)) }

    suspend fun confirmarRecuperacion(correo: String, codigo: String, nueva: String) =
        llamar { usuarioApi.confirmarRecuperacion(ConfirmarRecuperacionRequest(correo, codigo, nueva)) }

    suspend fun crearCuentaInterna(
        adminId: Long,
        nombre: String,
        rut: String,
        correo: String,
        rolId: Long,
        empresaCodigo: String?,
        contrasena: String
    ): Usuario = llamar {
        usuarioApi.crearCuentaInterna(
            CuentaInternaRequest(adminId, nombre, rut, correo, rolId, empresaCodigo, contrasena)
        )
    }.aUsuario()

    suspend fun listarCuentasInternas(adminId: Long): List<Usuario> =
        llamar { usuarioApi.listarCuentasInternas(adminId) }.map { it.aUsuario() }

    suspend fun iniciarSesion(correo: String, contrasena: String): Usuario =
        llamar { usuarioApi.iniciarSesion(LoginRequest(correo, contrasena)) }.aUsuario()

    suspend fun registrar(nombre: String, rut: String, correo: String, contrasena: String): Usuario =
        llamar { usuarioApi.registrar(RegistroRequest(nombre, rut, correo, contrasena)) }.aUsuario()

    suspend fun obtener(id: Long): Usuario =
        llamar { usuarioApi.obtener(id) }.aUsuario()

    suspend fun buscarNombrePorRut(rut: String): String? = try {
        usuarioApi.buscarTitular(rut).nombre
    } catch (e: HttpException) {
        if (e.code() == 404) null else throw Exception(mensajeDelServidor(e))
    } catch (e: IOException) {
        throw Exception("No se pudo conectar con el servidor")
    }

    suspend fun actualizar(id: Long, nombre: String, rut: String, correo: String): Usuario =
        llamar { usuarioApi.actualizar(id, ActualizarUsuarioRequest(nombre, rut, correo)) }.aUsuario()

    suspend fun guardarContacto(id: Long, correoSecundario: String, telefono: String): Usuario =
        llamar { usuarioApi.guardarContacto(id, ContactoRequest(correoSecundario, telefono)) }.aUsuario()

    suspend fun cambiarContrasena(id: Long, actual: String, nueva: String) =
        llamar { usuarioApi.cambiarContrasena(id, CambiarContrasenaRequest(actual, nueva)) }

    suspend fun eliminar(id: Long) =
        llamar { usuarioApi.eliminar(id) }

    private suspend fun <T> llamar(peticion: suspend () -> T): T = try {
        peticion()
    } catch (e: HttpException) {
        throw Exception(mensajeDelServidor(e))
    } catch (e: SocketTimeoutException) {
        throw Exception("El servidor tardó demasiado en responder. Intenta de nuevo en unos segundos")
    } catch (e: IOException) {
        throw Exception("No se pudo conectar con el servidor")
    }

    private fun mensajeDelServidor(e: HttpException): String {
        val cuerpo = e.response()?.errorBody()?.string()
        val mensaje = try {
            Gson().fromJson(cuerpo, ErrorApi::class.java)?.message
        } catch (ex: Exception) {
            null
        }
        return when {
            !mensaje.isNullOrBlank() -> mensaje
            e.code() >= 500 -> "El servicio de usuarios no está disponible en este momento. Intenta de nuevo en unos minutos"
            else -> "No se pudo completar la operación (código ${e.code()})"
        }
    }
}
