package com.example.pagoflex.model

enum class FiltroCuentas(val etiqueta: String) {
    TODOS("Todos"),
    EJECUTIVOS("Ejecutivos"),
    AGENTES("Agentes");

    fun incluye(rol: RolUsuario): Boolean = when (this) {
        TODOS -> true
        EJECUTIVOS -> rol == RolUsuario.EJECUTIVO
        AGENTES -> rol == RolUsuario.AGENTE
    }
}

fun buscarCuentas(
    cuentas: List<Usuario>,
    busqueda: String,
    nombreEmpresa: (String?) -> String
): List<Usuario> {
    val buscado = sinTildes(busqueda.trim())
    if (buscado.isEmpty()) return cuentas
    return cuentas.filter { cuenta ->
        listOf(cuenta.nombre, cuenta.correo, nombreEmpresa(cuenta.empresaCodigo))
            .any { sinTildes(it).contains(buscado, ignoreCase = true) }
    }
}
