package com.example.pagoflex.data

import com.example.pagoflex.data.remote.AnularRequest
import com.example.pagoflex.data.remote.CambiarEstadoRequest
import com.example.pagoflex.data.remote.CompromisoApi
import com.example.pagoflex.data.remote.GestionReporteRequest
import com.example.pagoflex.data.remote.NuevoCompromisoRequest
import com.example.pagoflex.data.remote.NuevoReporteRequest
import com.example.pagoflex.data.remote.PagoRequest
import com.example.pagoflex.data.remote.PagoResponse
import com.example.pagoflex.model.CanalPago
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.model.MotivoAnulacion
import com.example.pagoflex.soporte.DatosDePrueba
import com.example.pagoflex.soporte.DatosDePrueba.mensajeDe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class CompromisoRepositoryTest {

    private val api = mockk<CompromisoApi>()
    private val repositorio = CompromisoRepository(api)

    @Test
    fun listar_devuelveLoQueEntregaLaApi() = runTest {
        val lista = listOf(DatosDePrueba.compromiso())
        coEvery { api.listarPorUsuario("1-9") } returns lista
        coEvery { api.listarPorEmpresa("EC-03") } returns lista
        coEvery { api.obtener("CP-1") } returns lista.first()

        assertEquals(lista, repositorio.listarPorUsuario("1-9"))
        assertEquals(lista, repositorio.listarPorEmpresa("EC-03"))
        assertEquals("CP-1", repositorio.obtener("CP-1").folio)
    }

    @Test
    fun registrar_enviaLosDatosDelCompromiso() = runTest {
        val datos = NuevoCompromisoRequest("1-9", "Camila", "EC-03", "Crédito", 12, 1, 10000, "10-12-2026", "EJ-03")
        coEvery { api.registrar(datos) } returns DatosDePrueba.compromiso(folio = "CP-9")

        assertEquals("CP-9", repositorio.registrar(datos).folio)
    }

    @Test
    fun cambiarEstado_enviaElEstadoPedido() = runTest {
        coEvery { api.cambiarEstado("CP-1", CambiarEstadoRequest(EstadoCompromiso.EN_REVISION)) } returns
            DatosDePrueba.compromiso(estado = EstadoCompromiso.EN_REVISION)

        val resultado = repositorio.cambiarEstado("CP-1", EstadoCompromiso.EN_REVISION)

        assertEquals(EstadoCompromiso.EN_REVISION, resultado.estado)
    }

    @Test
    fun anular_conComentarioEnBlanco_loEnviaComoNull() = runTest {
        val esperado = AnularRequest(MotivoAnulacion.REPACTACION, null, "EJ-03", "EC-03")
        coEvery { api.anular("CP-1", esperado) } returns DatosDePrueba.compromiso(estado = EstadoCompromiso.ANULADO)

        repositorio.anular("CP-1", MotivoAnulacion.REPACTACION, "   ", "EJ-03", "EC-03")

        coVerify(exactly = 1) { api.anular("CP-1", esperado) }
    }

    @Test
    fun pagar_usaElCanalApp() = runTest {
        val respuesta = PagoResponse(DatosDePrueba.comprobante(), null)
        coEvery { api.pagar("CP-1", PagoRequest(CanalPago.APP, "Pago simulado")) } returns respuesta

        assertEquals(respuesta, repositorio.pagar("CP-1"))
    }

    @Test
    fun comprobantesYReportes_seListan() = runTest {
        coEvery { api.listarComprobantes("1-9") } returns listOf(DatosDePrueba.comprobante())
        coEvery { api.listarReportes() } returns listOf(DatosDePrueba.reporte(), DatosDePrueba.reporte("RP-2"))
        coEvery { api.listarReportesDe("1-9") } returns listOf(DatosDePrueba.reporte())

        assertEquals(1, repositorio.listarComprobantes("1-9").size)
        assertEquals(2, repositorio.listarReportes().size)
        assertEquals(1, repositorio.listarReportesDe("1-9").size)
    }

    @Test
    fun reportes_seCreanTomanYResuelven() = runTest {
        val reporte = DatosDePrueba.reporte()
        coEvery { api.crearReporte(NuevoReporteRequest("CP-1", "1-9", "Otro", "Detalle")) } returns reporte
        coEvery { api.tomarReporte("RP-1", GestionReporteRequest("AG-01")) } returns reporte
        coEvery { api.resolverReporte("RP-1", GestionReporteRequest("AG-01", "Listo")) } returns reporte

        assertEquals("RP-1", repositorio.crearReporte("CP-1", "1-9", "Otro", "Detalle").numero)
        assertEquals("RP-1", repositorio.tomarReporte("RP-1", "AG-01").numero)
        assertEquals("RP-1", repositorio.resolverReporte("RP-1", "AG-01", "Listo").numero)
    }

    @Test
    fun errorDelServidor_muestraSuMensaje() = runTest {
        coEvery { api.pagar(any(), any()) } throws
            DatosDePrueba.errorHttp(409, """{"message":"Este compromiso no se puede pagar"}""")

        assertEquals("Este compromiso no se puede pagar", mensajeDe { repositorio.pagar("CP-1") })
    }

    @Test
    fun errorDelServidorSinMensaje_explicaSegunElCodigo() = runTest {
        coEvery { api.listarReportes() } throws DatosDePrueba.errorHttp(500, "no es json")
        coEvery { api.obtener("CP-0") } throws DatosDePrueba.errorHttp(404, "no es json")

        assertEquals(
            "El servicio de compromisos no está disponible en este momento. Intenta de nuevo en unos minutos",
            mensajeDe { repositorio.listarReportes() }
        )
        assertEquals("No se pudo completar la operación (código 404)", mensajeDe { repositorio.obtener("CP-0") })
    }

    @Test
    fun sinConexion_avisaSegunElProblema() = runTest {
        coEvery { api.obtener("lento") } throws SocketTimeoutException()
        coEvery { api.obtener("caido") } throws IOException()

        assertTrue(mensajeDe { repositorio.obtener("lento") }!!.contains("tardó demasiado"))
        assertEquals("No se pudo conectar con el servidor de compromisos", mensajeDe { repositorio.obtener("caido") })
    }

    @Test
    fun sinConexion_seDistingueDeUnErrorDelServidor() = runTest {
        coEvery { api.obtener("caido") } throws IOException()
        coEvery { api.obtener("rechazado") } throws DatosDePrueba.errorHttp(409, "{}")

        val sinRed = runCatching { repositorio.obtener("caido") }.exceptionOrNull()
        val delServidor = runCatching { repositorio.obtener("rechazado") }.exceptionOrNull()

        assertTrue(sinRed is SinConexionException)
        assertFalse(delServidor is SinConexionException)
    }
}
