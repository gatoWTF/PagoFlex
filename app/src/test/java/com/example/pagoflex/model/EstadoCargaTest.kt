package com.example.pagoflex.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EstadoCargaTest {

    @Test
    fun cadaEstadoDiceSiHayDatosYSiSePuedeReintentar() {
        val estados = listOf(EstadoCarga.Cargando, EstadoCarga.Listo, EstadoCarga.Error(), EstadoCarga.CopiaLocal)

        assertEquals(listOf(false, true, false, true), estados.map { it.hayDatos })
        assertEquals(listOf(false, false, true, true), estados.map { it.sePuedeReintentar })
    }

    @Test
    fun soloElEstadoListoNoMuestraAviso() {
        assertNull(EstadoCarga.Listo.aviso)
        assertTrue(EstadoCarga.Cargando.aviso!!.isNotBlank())
        assertTrue(EstadoCarga.CopiaLocal.aviso!!.contains("copia guardada"))
    }

    @Test
    fun elErrorPuedeLlevarSuPropioMensaje() {
        val error = EstadoCarga.Error("No se encontró la empresa")

        assertEquals("No se encontró la empresa", error.aviso)
        assertFalse(error.hayDatos)
        assertTrue(EstadoCarga.Error().aviso.contains("conexión"))
    }
}
