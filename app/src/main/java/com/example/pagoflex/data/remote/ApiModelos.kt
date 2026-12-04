package com.example.pagoflex.data.remote

import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.model.Usuario

data class LoginRequest(
    val correo: String,
    val contrasena: String
)

data class RegistroRequest(
    val nombre: String,
    val rut: String,
    val correo: String,
    val contrasena: String
)

data class ActualizarUsuarioRequest(
    val nombre: String,
    val rut: String,
    val correo: String
)

data class CambiarContrasenaRequest(
    val actual: String,
    val nueva: String
)

data class ContactoRequest(
    val correoSecundario: String,
    val telefono: String
)

data class UsuarioResponse(
    val id: Long,
    val nombre: String,
    val rut: String,
    val correo: String,
    val rolId: Long,
    val rolNombre: String,
    val correoSecundario: String?,
    val telefono: String?,
    val empresaCodigo: String? = null,
    val foto: String? = null
)

data class CuentaInternaRequest(
    val adminId: Long,
    val nombre: String,
    val rut: String,
    val correo: String,
    val rolId: Long,
    val empresaCodigo: String?,
    val contrasena: String
)

data class RecuperacionRequest(
    val correo: String
)

data class RecuperacionResponse(
    val mensaje: String,
    val codigo: String?,
    val minutosDeVigencia: Int
)

data class ConfirmarRecuperacionRequest(
    val correo: String,
    val codigo: String,
    val nueva: String
)

data class TitularResponse(
    val rut: String,
    val nombre: String
)

data class ErrorApi(
    val message: String?
)

fun UsuarioResponse.aUsuario(): Usuario {
    val rol = RolUsuario.desdeId(rolId)
        ?: throw IllegalStateException("La cuenta tiene un rol desconocido")
    return Usuario(
        id = id,
        nombre = nombre,
        rut = rut,
        correo = correo,
        rol = rol,
        correoSecundario = correoSecundario ?: "",
        telefono = telefono ?: "",
        empresaCodigo = empresaCodigo,
        fotoUrl = foto?.takeIf { it.isNotBlank() }
    )
}
