package com.example.pagoflex.model

data class Usuario(
    val id: Long,
    val nombre: String,
    val rut: String,
    val correo: String,
    val rol: RolUsuario,
    val correoSecundario: String = "",
    val telefono: String = "",
    val empresaCodigo: String? = null,
    val fotoUrl: String? = null
) {
    val tieneFoto: Boolean get() = !fotoUrl.isNullOrBlank()
}
