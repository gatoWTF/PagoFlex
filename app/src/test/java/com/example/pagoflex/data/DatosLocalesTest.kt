package com.example.pagoflex.data

import com.example.pagoflex.data.local.Converters
import com.example.pagoflex.data.local.DatosSemilla
import com.example.pagoflex.model.AreaAgente
import com.example.pagoflex.model.CanalPago
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.model.EstadoReporte
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.utils.Validaciones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatosLocalesTest {

    private val converters = Converters()

    @Test
    fun converters_guardanCadaEnumComoTextoYLoRecuperan() {
        EstadoCompromiso.entries.forEach {
            assertEquals(it, converters.textoAEstadoCompromiso(converters.estadoCompromisoATexto(it)))
        }
        CanalPago.entries.forEach { assertEquals(it, converters.textoACanalPago(converters.canalPagoATexto(it))) }
        AreaAgente.entries.forEach { assertEquals(it, converters.textoAAreaAgente(converters.areaAgenteATexto(it))) }
        EstadoReporte.entries.forEach {
            assertEquals(it, converters.textoAEstadoReporte(converters.estadoReporteATexto(it)))
        }
        RolUsuario.entries.forEach { assertEquals(it, converters.textoARolUsuario(converters.rolUsuarioATexto(it))) }
    }

    @Test
    fun semilla_todosLosRutSonValidos() {
        val ruts = DatosSemilla.usuariosFinales.map { it.rut } +
            DatosSemilla.empresas.map { it.rut } +
            DatosSemilla.agentes.map { it.rut } +
            DatosSemilla.ejecutivos.map { it.rut }

        assertEquals(emptyList<String>(), ruts.filterNot { Validaciones.rutValido(it) })
    }

    @Test
    fun semilla_cadaCompromisoApuntaAUnaEmpresaYUnaPersonaQueExisten() {
        val empresas = DatosSemilla.empresas.map { it.codigo }
        val personas = DatosSemilla.usuariosFinales.map { it.codigo }

        assertTrue(DatosSemilla.compromisos.isNotEmpty())
        assertTrue(DatosSemilla.compromisos.all { it.empresaCodigo in empresas && it.usuarioCodigo in personas })
        assertTrue(DatosSemilla.ejecutivos.all { it.empresaCodigo in empresas })
    }
}
