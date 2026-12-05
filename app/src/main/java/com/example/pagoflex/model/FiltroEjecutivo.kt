package com.example.pagoflex.model

import java.text.Normalizer

enum class FiltroEjecutivo(val etiqueta: String) {
    TODOS("Todos"),
    VIGENTES("Vigentes"),
    ANULADOS("Anulados");

    fun incluye(estado: EstadoCompromiso): Boolean = when (this) {
        TODOS -> true
        VIGENTES -> estado != EstadoCompromiso.ANULADO
        ANULADOS -> estado == EstadoCompromiso.ANULADO
    }
}

fun filtrarCompromisos(
    compromisos: List<CompromisoEmpresa>,
    filtro: FiltroEjecutivo,
    busquedaCliente: String
): List<CompromisoEmpresa> {
    val nombreBuscado = sinTildes(busquedaCliente.trim())
    val rutBuscado = if (busquedaCliente.any { it.isDigit() }) soloRut(busquedaCliente) else ""
    return compromisos
        .filter { filtro.incluye(it.estado) }
        .filter { compromiso ->
            nombreBuscado.isEmpty() ||
                sinTildes(compromiso.deudor).contains(nombreBuscado, ignoreCase = true) ||
                (rutBuscado.isNotEmpty() && soloRut(compromiso.rutDeudor).contains(rutBuscado))
        }
        .sortedBy { it.estado.prioridadLista }
}

fun contarClientes(compromisos: List<CompromisoEmpresa>): Int =
    compromisos.map { soloRut(it.rutDeudor) }.distinct().size

private fun soloRut(texto: String): String =
    texto.uppercase().filter { it.isDigit() || it == 'K' }

internal fun sinTildes(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
