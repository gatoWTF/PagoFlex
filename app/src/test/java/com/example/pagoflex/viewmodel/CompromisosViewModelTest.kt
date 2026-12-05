package com.example.pagoflex.viewmodel

import com.example.pagoflex.data.CompromisoRepository
import com.example.pagoflex.data.SinConexionException
import com.example.pagoflex.data.local.DatosSemilla
import com.example.pagoflex.data.local.PagoFlexDatabase
import com.example.pagoflex.data.local.dao.CompromisoGuardadoDao
import com.example.pagoflex.data.local.dao.EmpresaClienteDao
import com.example.pagoflex.data.local.entity.CompromisoGuardadoEntity
import com.example.pagoflex.data.local.entity.EmpresaClienteEntity
import com.example.pagoflex.data.remote.PagoResponse
import com.example.pagoflex.model.Comprobante
import com.example.pagoflex.model.Compromiso
import com.example.pagoflex.model.EstadoCarga
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.model.EstadoReporte
import com.example.pagoflex.model.MotivoAnulacion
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
import java.util.Calendar

class CompromisosViewModelTest {

    @get:Rule
    val regla = ReglaCorrutinas()

    private val repositorio = mockk<CompromisoRepository>()
    private val empresaDao = mockk<EmpresaClienteDao>()
    private val copia = mockk<CompromisoGuardadoDao>(relaxUnitFun = true)
    private val db = mockk<PagoFlexDatabase>()
    private val empresas = MutableStateFlow(DatosSemilla.empresas)

    private lateinit var viewModel: CompromisosViewModel

    @Before
    fun preparar() {
        every { db.empresaClienteDao() } returns empresaDao
        every { db.compromisoGuardadoDao() } returns copia
        every { empresaDao.observarTodas() } returns empresas
        coEvery { copia.listarDelUsuario(any()) } returns emptyList()
        coEvery { repositorio.listarPorUsuario(RUT_CAMILA) } returns listOf(
            DatosDePrueba.compromiso("CP-1", EstadoCompromiso.PENDIENTE, monto = 10000, fecha = "10-01-2027"),
            DatosDePrueba.compromiso("CP-2", EstadoCompromiso.VENCIDO, monto = 5000, recargo = 2000, fecha = "01-11-2026"),
            DatosDePrueba.compromiso("CP-3", EstadoCompromiso.PENDIENTE, monto = 3000, fecha = "20-12-2026"),
            DatosDePrueba.compromiso("CP-4", EstadoCompromiso.PAGADO, cuota = 12, total = 12),
            DatosDePrueba.compromiso(
                "CP-5",
                EstadoCompromiso.ANULADO,
                motivo = MotivoAnulacion.OTRO,
                comentario = "Cobro duplicado"
            )
        )
        coEvery { repositorio.listarComprobantes(RUT_CAMILA) } returns listOf(
            DatosDePrueba.comprobante("CPR-1", "CP-4", "01-10-2026 10:00", aTiempo = true),
            DatosDePrueba.comprobante("CPR-2", "CP-99", "01-11-2026 09:00", aTiempo = false)
        )
        coEvery { repositorio.listarReportesDe(RUT_CAMILA) } returns listOf(
            DatosDePrueba.reporte("RP-1", "CP-1", EstadoReporte.RESUELTO, respuesta = "Primera respuesta"),
            DatosDePrueba.reporte("RP-2", "CP-1", EstadoReporte.RESUELTO, respuesta = "Ya fue corregido"),
            DatosDePrueba.reporte("RP-3", "CP-2", EstadoReporte.ABIERTO)
        )
        viewModel = CompromisosViewModel(mockk(), db, repositorio)
    }

    @Test
    fun cargarUsuario_traeLosCompromisosConElNombreDeLaEmpresa() {
        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals(5, viewModel.compromisos.size)
        assertEquals("Crédito Andino", viewModel.buscarPorFolio("CP-1")?.empresa)
        assertEquals("Otro: Cobro duplicado", viewModel.buscarPorFolio("CP-5")?.motivoAnulacion)
        assertFalse(viewModel.cargando)
        assertFalse(viewModel.errorCarga)
    }

    @Test
    fun resumenDelMes_sumaSoloLoQueFaltaPorPagar() {
        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals(3, viewModel.porPagar.size)
        assertEquals(20000, viewModel.totalPorPagar)
        assertEquals(1, viewModel.cantidadVencidos)
        assertEquals("20-12-2026", viewModel.proximoVencimiento)
    }

    @Test
    fun porVencerDentroDe_usaLosDiasDeAnticipacionElegidos() {
        viewModel.cargarUsuario(RUT_CAMILA)
        val hoy = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 18) }

        assertEquals(emptyList<String>(), viewModel.porVencerDentroDe(1, hoy).map { it.folio })
        assertEquals(listOf("CP-3"), viewModel.porVencerDentroDe(3, hoy).map { it.folio })
        assertEquals(listOf("CP-3"), viewModel.porVencerDentroDe(5, hoy).map { it.folio })
        val finDeAno = Calendar.getInstance().apply { set(2027, Calendar.JANUARY, 5) }
        assertEquals(listOf("CP-1"), viewModel.porVencerDentroDe(5, finDeAno).map { it.folio })
    }

    @Test
    fun porcentajeCumplimiento_cuentaLosPagosATiempo() {
        assertEquals(100, viewModel.porcentajeCumplimiento)

        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals(50, viewModel.porcentajeCumplimiento)
    }

    @Test
    fun comprobantes_quedanDelMasNuevoAlMasAntiguo() {
        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals(listOf("CPR-2", "CPR-1"), viewModel.comprobantes.map { it.folio })
        assertEquals("Crédito Andino", viewModel.buscarComprobante("CPR-2")?.concepto)
        assertTrue(viewModel.buscarComprobante("CPR-1")!!.creditoTerminado)
    }

    @Test
    fun cargarUsuario_sinEmpresasEnRoom_muestraElCodigo() {
        empresas.value = emptyList<EmpresaClienteEntity>()

        viewModel.cargarUsuario(RUT_CAMILA)
        regla.dispatcher.scheduler.advanceUntilIdle()

        assertEquals("EC-03", viewModel.buscarPorFolio("CP-1")?.empresa)
    }

    @Test
    fun cargarUsuario_cuandoRoomTerminaDeSembrar_cambiaElCodigoPorElNombre() {
        empresas.value = emptyList<EmpresaClienteEntity>()
        viewModel.cargarUsuario(RUT_CAMILA)
        regla.dispatcher.scheduler.advanceUntilIdle()

        empresas.value = DatosSemilla.empresas
        regla.dispatcher.scheduler.advanceUntilIdle()

        val esperado = DatosSemilla.empresas.first { it.codigo == "EC-03" }.nombreFantasia
        assertEquals(esperado, viewModel.buscarPorFolio("CP-1")?.empresa)
    }

    @Test
    fun cargarUsuario_conElServidorCaido_avisaYPermiteReintentar() {
        coEvery { repositorio.listarPorUsuario(RUT_CAMILA) } throws
            Exception("Sin conexión") andThen listOf(DatosDePrueba.compromiso())

        viewModel.cargarUsuario(RUT_CAMILA)

        assertTrue(viewModel.errorCarga)
        assertTrue(viewModel.mensajeEsError)
        assertFalse(viewModel.resumenDisponible)
        assertEquals("Sin conexión", viewModel.mensaje)

        viewModel.consumirMensaje()
        viewModel.reintentar()

        assertFalse(viewModel.errorCarga)
        assertNull(viewModel.mensaje)
        assertTrue(viewModel.resumenDisponible)
        assertEquals(1, viewModel.compromisos.size)
    }

    @Test
    fun pagar_entregaElComprobanteConLaSiguienteCuota() {
        coEvery { repositorio.pagar("CP-1") } returns PagoResponse(
            DatosDePrueba.comprobante("CPR-9", "CP-1"),
            DatosDePrueba.compromiso("CP-6", cuota = 2)
        )
        viewModel.cargarUsuario(RUT_CAMILA)
        var recibido: Comprobante? = null

        viewModel.pagar("CP-1") { recibido = it }

        assertEquals("CPR-9", recibido?.folio)
        assertEquals("2 de 12", recibido?.siguienteCuota?.cuota)
        assertTrue(viewModel.esPagoRecien("CPR-9"))
        assertEquals(recibido, viewModel.buscarComprobante("CPR-9"))
    }

    @Test
    fun pagar_conError_noEntregaComprobante() {
        coEvery { repositorio.pagar("CP-4") } throws Exception("Este compromiso no se puede pagar")
        viewModel.cargarUsuario(RUT_CAMILA)
        var recibido: Comprobante? = null

        viewModel.pagar("CP-4") { recibido = it }

        assertNull(recibido)
        assertFalse(viewModel.pagando)
        assertEquals("Este compromiso no se puede pagar", viewModel.errorPago)
        coVerify(exactly = 2) { repositorio.listarPorUsuario(RUT_CAMILA) }

        viewModel.consumirErrorPago()

        assertNull(viewModel.errorPago)
    }

    @Test
    fun pagar_sinConexion_avisaSinVolverACargar() {
        coEvery { repositorio.pagar("CP-1") } throws
            SinConexionException("No se pudo conectar con el servidor de compromisos")
        viewModel.cargarUsuario(RUT_CAMILA)
        var recibido: Comprobante? = null

        viewModel.pagar("CP-1") { recibido = it }

        assertNull(recibido)
        assertFalse(viewModel.pagando)
        assertEquals("No se pudo conectar con el servidor de compromisos", viewModel.errorPago)
        coVerify(exactly = 1) { repositorio.listarPorUsuario(RUT_CAMILA) }
    }

    @Test
    fun pagar_marcaLaCuotaComoPagadaEnLaCopiaLocal() {
        coEvery { repositorio.pagar("CP-1") } returns PagoResponse(DatosDePrueba.comprobante("CPR-9", "CP-1"), null)
        viewModel.cargarUsuario(RUT_CAMILA)

        viewModel.pagar("CP-1") {}

        coVerify { copia.actualizarEstado("CP-1", EstadoCompromiso.PAGADO) }
        assertFalse(viewModel.pagando)
        assertNull(viewModel.errorPago)
    }

    @Test
    fun cargarUsuario_guardaUnaCopiaLocalDeLosCompromisos() {
        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals(EstadoCarga.Listo, viewModel.estado)
        coVerify { copia.borrarDelUsuario(RUT_CAMILA) }
        coVerify { copia.guardarTodos(match { lista -> lista.size == 5 && lista.all { it.rutUsuario == RUT_CAMILA } }) }
    }

    @Test
    fun cargarUsuario_sinConexion_muestraLaUltimaCopiaGuardada() {
        val guardado = CompromisoGuardadoEntity.desde(
            Compromiso(
                folio = "CP-1",
                empresa = "Crédito Andino",
                rubro = "Financiera",
                concepto = "Crédito de consumo",
                cuotaActual = 3,
                totalCuotas = 12,
                monto = 10000,
                fechaVencimiento = "10-01-2027",
                estado = EstadoCompromiso.PENDIENTE
            ),
            RUT_CAMILA
        )
        coEvery { repositorio.listarPorUsuario(RUT_CAMILA) } throws Exception("Sin conexión")
        coEvery { copia.listarDelUsuario(RUT_CAMILA) } returns listOf(guardado)

        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals(EstadoCarga.CopiaLocal, viewModel.estado)
        assertFalse(viewModel.errorCarga)
        assertTrue(viewModel.resumenDisponible)
        assertEquals("Crédito Andino", viewModel.buscarPorFolio("CP-1")?.empresa)
        assertEquals(10000, viewModel.totalPorPagar)
    }

    @Test
    fun cargarUsuario_sinConexion_ordenaLaCopiaPorFechaYNoPorDia() {
        fun guardado(folio: String, fecha: String) = CompromisoGuardadoEntity.desde(
            Compromiso(
                folio = folio,
                empresa = "Club Los Halcones",
                rubro = "Club deportivo",
                concepto = "Cuota social",
                cuotaActual = 1,
                totalCuotas = 12,
                monto = 15000,
                fechaVencimiento = fecha,
                estado = EstadoCompromiso.VENCIDO
            ),
            RUT_CAMILA
        )
        coEvery { repositorio.listarPorUsuario(RUT_CAMILA) } throws Exception("Sin conexión")
        coEvery { copia.listarDelUsuario(RUT_CAMILA) } returns listOf(
            guardado("CP-NOV", "05-11-2026"),
            guardado("CP-OCT-10", "10-10-2026"),
            guardado("CP-ENE", "02-01-2027"),
            guardado("CP-OCT-25", "25-10-2026")
        )

        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals(EstadoCarga.CopiaLocal, viewModel.estado)
        assertEquals(
            listOf("CP-OCT-10", "CP-OCT-25", "CP-NOV", "CP-ENE"),
            viewModel.compromisos.map { it.folio }
        )
    }

    @Test
    fun reportarProblema_avisaElNumeroDelReporte() {
        coEvery { repositorio.crearReporte("CP-1", RUT_CAMILA, "Otro", "Detalle") } returns DatosDePrueba.reporte("RP-7")
        viewModel.cargarUsuario(RUT_CAMILA)

        viewModel.reportarProblema("CP-1", "Otro", "Detalle")

        assertEquals("Reporte RP-7 enviado", viewModel.mensaje)
        assertFalse(viewModel.mensajeEsError)
    }

    @Test
    fun reportarProblema_conErrorOSinSesion() {
        coEvery { repositorio.crearReporte(any(), any(), any(), any()) } throws Exception("Ya hay un reporte abierto")

        viewModel.reportarProblema("CP-1", "Otro", "Detalle")
        coVerify(exactly = 0) { repositorio.crearReporte(any(), any(), any(), any()) }

        viewModel.cargarUsuario(RUT_CAMILA)
        viewModel.reportarProblema("CP-1", "Otro", "Detalle")
        assertEquals("Ya hay un reporte abierto", viewModel.mensaje)
    }

    @Test
    fun textoAviso_sinDatosNoArmaAviso() {
        coEvery { repositorio.listarPorUsuario(RUT_CAMILA) } throws Exception("Sin conexión")
        viewModel.cargarUsuario(RUT_CAMILA)

        assertNull(viewModel.textoAviso(3))
    }

    @Test
    fun textoAviso_conVencidosLosPonePrimero() {
        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals("Tienes 1 pago vencido. Total por pagar: \$20.000", viewModel.textoAviso(3))
    }

    @Test
    fun textoAviso_segunLosDiasDeAnticipacion() {
        coEvery { repositorio.listarPorUsuario(RUT_CAMILA) } returns listOf(
            DatosDePrueba.compromiso("CP-1", EstadoCompromiso.PENDIENTE, monto = 10000, fecha = "10-01-2027"),
            DatosDePrueba.compromiso("CP-3", EstadoCompromiso.PENDIENTE, monto = 3000, fecha = "20-12-2026"),
            DatosDePrueba.compromiso("CP-6", EstadoCompromiso.PENDIENTE, monto = 1000, fecha = "19-12-2026")
        )
        viewModel.cargarUsuario(RUT_CAMILA)
        val hoy = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 18) }
        val inicioDeMes = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 1) }

        assertEquals(
            "1 pago vence hoy o mañana: \$1.000. Total por pagar: \$14.000",
            viewModel.textoAviso(1, hoy)
        )
        assertEquals(
            "2 pagos vencen en los próximos 3 días. Total por pagar: \$14.000",
            viewModel.textoAviso(3, hoy)
        )
        assertEquals(
            "Tu próximo pago vence el 19/12/2026. Total por pagar: \$14.000",
            viewModel.textoAviso(1, inicioDeMes)
        )
    }

    @Test
    fun textoAviso_sinPendientesLoDice() {
        coEvery { repositorio.listarPorUsuario(RUT_CAMILA) } returns listOf(
            DatosDePrueba.compromiso("CP-4", EstadoCompromiso.PAGADO, cuota = 12, total = 12)
        )
        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals("No tienes pagos pendientes.", viewModel.textoAviso(3))
    }

    @Test
    fun respuestaDeSoporte_muestraLaDelUltimoReporteResuelto() {
        viewModel.cargarUsuario(RUT_CAMILA)

        assertEquals("Ya fue corregido", viewModel.respuestaDeSoporte("CP-1"))
        assertNull(viewModel.respuestaDeSoporte("CP-2"))
    }
}
