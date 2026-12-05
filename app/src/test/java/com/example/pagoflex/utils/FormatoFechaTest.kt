package com.example.pagoflex.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatoFechaTest {

    @Test
    fun paraMostrar_cambiaLosGuionesPorBarras() {
        assertEquals("05/12/2026", FormatoFecha.paraMostrar("05-12-2026"))
    }

    @Test
    fun paraMostrar_conservaLaHora() {
        assertEquals("09/10/2026 14:32", FormatoFecha.paraMostrar("09-10-2026 14:32"))
    }
}
