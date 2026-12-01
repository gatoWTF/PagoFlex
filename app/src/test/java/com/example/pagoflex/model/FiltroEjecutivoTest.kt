package com.example.pagoflex.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltroEjecutivoTest {

    private fun compromiso(folio: String, deudor: String, rut: String, estado: EstadoCompromiso) =
        CompromisoEmpresa(
            folio = folio,
            deudor = deudor,
            rutDeudor = rut,
            concepto = "Crédito",
            cuotaActual = 1,
            totalCuotas = 12,
            monto = 15000,
            fechaVencimiento = "10-12-2026",
            estado = estado
        )

    private val lista = listOf(
        compromiso("CP-1", "Camila Rojas", "15.834.207-3", EstadoCompromiso.PENDIENTE),
        compromiso("CP-2", "Benjamín Araya", "18.704.396-4", EstadoCompromiso.VENCIDO),
        compromiso("CP-3", "Camila Rojas", "15.834.207-3", EstadoCompromiso.ANULADO),
        compromiso("CP-4", "Andrés Lagos", "16.248.317-K", EstadoCompromiso.PENDIENTE)
    )

    @Test
    fun filtrar_sinBusqueda_devuelveTodosLosDelEstado() {
        val resultado = filtrarCompromisos(lista, FiltroEjecutivo.TODOS, "")

        assertEquals(4, resultado.size)
    }

    @Test
    fun filtrar_porNombre_devuelveSoloLosDeEseCliente() {
        val resultado = filtrarCompromisos(lista, FiltroEjecutivo.TODOS, "camila")

        assertEquals(listOf("CP-1", "CP-3"), resultado.map { it.folio }.sorted())
    }

    @Test
    fun filtrar_porNombreSinTilde_encuentraElNombreConTilde() {
        val resultado = filtrarCompromisos(lista, FiltroEjecutivo.TODOS, "Benjamin")

        assertEquals("CP-2", resultado.single().folio)
    }

    @Test
    fun filtrar_porRutSinPuntos_encuentraAlCliente() {
        val resultado = filtrarCompromisos(lista, FiltroEjecutivo.TODOS, "187043964")

        assertEquals("CP-2", resultado.single().folio)
    }

    @Test
    fun filtrar_porNombreConK_noConfundeConRutTerminadoEnK() {
        val resultado = filtrarCompromisos(lista, FiltroEjecutivo.TODOS, "K")

        assertTrue(resultado.isEmpty())
    }

    @Test
    fun filtrar_clienteYVigentes_dejaFueraLosAnulados() {
        val resultado = filtrarCompromisos(lista, FiltroEjecutivo.VIGENTES, "Camila")

        assertEquals("CP-1", resultado.single().folio)
    }

    @Test
    fun contarClientes_cuentaCadaRutUnaVez() {
        assertEquals(3, contarClientes(lista))
    }
}
