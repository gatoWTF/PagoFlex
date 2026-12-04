package com.example.pagoflex.viewmodel

import com.example.pagoflex.data.CompromisoRepository
import com.example.pagoflex.data.local.DatosSemilla
import com.example.pagoflex.data.local.PagoFlexDatabase
import com.example.pagoflex.data.local.dao.AgenteDao
import com.example.pagoflex.model.EstadoCarga
import com.example.pagoflex.model.EstadoReporte
import com.example.pagoflex.soporte.DatosDePrueba
import com.example.pagoflex.soporte.DatosDePrueba.RUT_CAMILA
import com.example.pagoflex.soporte.ReglaCorrutinas
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AgenteViewModelTest {

    @get:Rule
    val regla = ReglaCorrutinas()

    private val repositorio = mockk<CompromisoRepository>()
    private val db = mockk<PagoFlexDatabase>()
    private val agenteDao = mockk<AgenteDao>()
    private val fichas = MutableStateFlow(DatosSemilla.agentes)

    private lateinit var viewModel: AgenteViewModel

    @Before
    fun preparar() {
        every { db.agenteDao() } returns agenteDao
        every { agenteDao.observarTodos() } returns fichas
        coEvery { agenteDao.buscarPorRut(any()) } answers {
            fichas.value.firstOrNull { it.rut.replace(".", "").replace("-", "") == firstArg<String>() }
        }
        coEvery { repositorio.listarReportes() } returns listOf(
            DatosDePrueba.reporte("RP-1"),
            DatosDePrueba.reporte("RP-2", estado = EstadoReporte.EN_GESTION, agente = "AG-01"),
            DatosDePrueba.reporte("RP-3", estado = EstadoReporte.EN_GESTION, agente = "AG-02"),
            DatosDePrueba.reporte("RP-4", nombre = null, empresa = null, cuota = null)
        )
        viewModel = AgenteViewModel(mockk(), db, repositorio)
    }

    @Test
    fun cargarAgente_marcaSoloSusReportesComoPropios() {
        viewModel.cargarAgente("16.248.317-k")

        assertEquals(4, viewModel.reportes.size)
        assertEquals(2, viewModel.cantidadAbiertos)
        assertEquals(listOf("RP-2"), viewModel.reportes.filter { it.esMio }.map { it.numero })
        assertEquals("Crédito de consumo · cuota 1 de 12", viewModel.reportes.first().detalleCompromiso)
    }

    @Test
    fun cargarAgente_recienInstalada_esperaQueRoomTengaLasFichas() {
        fichas.value = emptyList()
        viewModel.cargarAgente("16.248.317-K")

        fichas.value = DatosSemilla.agentes
        regla.dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("RP-2"), viewModel.reportes.filter { it.esMio }.map { it.numero })
    }

    @Test
    fun reporteSinDatosDelCompromiso_muestraLoQueHay() {
        viewModel.cargarAgente("16.248.317-K")

        val reporte = viewModel.reportes.last()

        assertEquals(RUT_CAMILA, reporte.usuario)
        assertEquals("Compromiso no encontrado", reporte.empresa)
        assertEquals("Crédito de consumo", reporte.detalleCompromiso)
    }

    @Test
    fun tomar_usaElCodigoDelAgente() {
        coEvery { repositorio.tomarReporte("RP-1", "AG-01") } returns DatosDePrueba.reporte("RP-1")
        viewModel.cargarAgente("16.248.317-K")

        viewModel.tomar("RP-1")

        assertEquals("Reporte tomado", viewModel.mensaje)
        assertFalse(viewModel.mensajeEsError)
        coVerify(exactly = 2) { repositorio.listarReportes() }
    }

    @Test
    fun tomar_unAgenteCreadoPorElAdministrador_usaSuRut() {
        coEvery { repositorio.tomarReporte("RP-1", "205317848") } returns DatosDePrueba.reporte("RP-1")
        viewModel.cargarAgente("20.531.784-8")

        viewModel.tomar("RP-1")

        assertEquals("Reporte tomado", viewModel.mensaje)
    }

    @Test
    fun resolver_enviaLaRespuestaSinEspacios() {
        coEvery { repositorio.resolverReporte("RP-2", "AG-01", "Corregido") } returns DatosDePrueba.reporte("RP-2")
        viewModel.cargarAgente("16.248.317-K")

        viewModel.resolver("RP-2", "  Corregido ")

        assertEquals("Reporte resuelto", viewModel.mensaje)
    }

    @Test
    fun tomarYResolver_conError_muestranElMensajeDelServidor() {
        coEvery { repositorio.tomarReporte(any(), any()) } throws Exception("El reporte ya fue tomado")
        coEvery { repositorio.resolverReporte(any(), any(), any()) } throws Exception("Escribe una respuesta")
        viewModel.cargarAgente("16.248.317-K")

        viewModel.tomar("RP-3")
        assertEquals("El reporte ya fue tomado", viewModel.mensaje)
        assertTrue(viewModel.mensajeEsError)

        viewModel.resolver("RP-3", "")
        assertEquals("Escribe una respuesta", viewModel.mensaje)

        viewModel.consumirMensaje()
        assertNull(viewModel.mensaje)
    }

    @Test
    fun actualizar_conElServidorCaido_avisa() {
        coEvery { repositorio.listarReportes() } throws Exception("Sin conexión")

        viewModel.actualizar()

        assertEquals("Sin conexión", viewModel.mensaje)
        assertTrue(viewModel.reportes.isEmpty())
        assertTrue(viewModel.estado is EstadoCarga.Error)

        coEvery { repositorio.listarReportes() } returns emptyList()
        viewModel.actualizar()

        assertEquals(EstadoCarga.Listo, viewModel.estado)
    }
}
