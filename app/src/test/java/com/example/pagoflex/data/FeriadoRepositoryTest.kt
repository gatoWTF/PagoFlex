package com.example.pagoflex.data

import com.example.pagoflex.data.remote.FeriadoApi
import com.example.pagoflex.data.remote.FeriadoDto
import com.example.pagoflex.data.remote.FeriadosResponse
import com.example.pagoflex.soporte.DatosDePrueba
import com.example.pagoflex.soporte.DatosDePrueba.mensajeDe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class FeriadoRepositoryTest {

    private val api = mockk<FeriadoApi>()
    private val repositorio = FeriadoRepository(api)

    @Test
    fun feriadosDelAnio_convierteLaFechaAlFormatoDeLaApp() = runTest {
        coEvery { api.feriadosDelAnio(2026) } returns
            FeriadosResponse("success", listOf(FeriadoDto("2026-12-25", "Navidad", true)))

        val feriado = repositorio.feriadosDelAnio(2026).first()

        assertEquals("25-12-2026", feriado.fecha)
        assertEquals("Navidad", feriado.nombre)
        assertTrue(feriado.irrenunciable)
    }

    @Test
    fun feriadosDelAnio_sinDatos_devuelveListaVacia() = runTest {
        coEvery { api.feriadosDelAnio(2026) } returns FeriadosResponse("success", null)

        assertTrue(repositorio.feriadosDelAnio(2026).isEmpty())
    }

    @Test
    fun feriadosDelAnio_conError_avisa() = runTest {
        coEvery { api.feriadosDelAnio(2026) } throws DatosDePrueba.errorHttp(503)
        coEvery { api.feriadosDelAnio(2027) } throws IOException()

        assertEquals(
            "La API de feriados respondió con un error (503)",
            mensajeDe { repositorio.feriadosDelAnio(2026) }
        )
        assertEquals("No se pudieron cargar los feriados", mensajeDe { repositorio.feriadosDelAnio(2027) })
    }
}
