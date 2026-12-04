package com.example.pagoflex.viewmodel

import com.example.pagoflex.data.CompromisoRepository
import com.example.pagoflex.data.UsuarioRepository
import com.example.pagoflex.data.local.DatosSemilla
import com.example.pagoflex.data.local.PagoFlexDatabase
import com.example.pagoflex.data.local.dao.EjecutivoDao
import com.example.pagoflex.data.local.dao.EmpresaClienteDao
import com.example.pagoflex.model.EstadoCarga
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.model.FiltroEjecutivo
import com.example.pagoflex.model.MotivoAnulacion
import com.example.pagoflex.soporte.DatosDePrueba
import com.example.pagoflex.soporte.DatosDePrueba.RUT_CAMILA
import com.example.pagoflex.soporte.ReglaCorrutinas
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class EjecutivoViewModelTest {

    @get:Rule
    val regla = ReglaCorrutinas()

    private val repositorio = mockk<CompromisoRepository>()
    private val usuarios = mockk<UsuarioRepository>()
    private val db = mockk<PagoFlexDatabase>()
    private val ejecutivoDao = mockk<EjecutivoDao>()
    private val empresaDao = mockk<EmpresaClienteDao>()
    private val claudia = DatosSemilla.ejecutivos.first { it.codigo == "EJ-03" }

    private lateinit var viewModel: EjecutivoViewModel

    @Before
    fun preparar() {
        every { db.ejecutivoDao() } returns ejecutivoDao
        every { db.empresaClienteDao() } returns empresaDao
        coEvery { ejecutivoDao.buscarPorRut(any()) } returns null
        coEvery { ejecutivoDao.buscarPorRut("153709467") } returns claudia
        coEvery { empresaDao.obtenerPorCodigo(any()) } answers {
            DatosSemilla.empresas.firstOrNull { it.codigo == firstArg<String>() }
        }
        coEvery { repositorio.listarPorEmpresa("EC-03") } returns listOf(
            DatosDePrueba.compromiso("CP-1", EstadoCompromiso.PAGADO, monto = 10000, recargo = 500),
            DatosDePrueba.compromiso("CP-2", EstadoCompromiso.PENDIENTE, monto = 8000),
            DatosDePrueba.compromiso(
                "CP-3", EstadoCompromiso.VENCIDO, monto = 4000, recargo = 1000,
                nombre = "Luis Muñoz", rut = "12.476.318-5"
            ),
            DatosDePrueba.compromiso(
                "CP-4", EstadoCompromiso.ANULADO,
                nombre = "Luis Muñoz", rut = "12.476.318-5", motivo = MotivoAnulacion.REPACTACION
            )
        )
        viewModel = EjecutivoViewModel(mockk(), db, repositorio, usuarios)
    }

    private fun entrarComoClaudia() = viewModel.cargarEjecutivo("15.370.946-7", "EC-03")

    private fun registrar(alTerminar: () -> Unit = {}) = viewModel.registrarCompromiso(
        deudor = " Camila Rojas ",
        rutDeudor = "158342073",
        concepto = "Crédito",
        totalCuotas = 12,
        cuotaInicial = 1,
        montoCuota = 10000,
        fechaVencimiento = "10-12-2026",
        alTerminar = alTerminar
    )

    @Test
    fun cargarEjecutivo_muestraLaEmpresaYElResumenDeCobranza() {
        entrarComoClaudia()

        assertEquals("Crédito Andino", viewModel.empresa)
        assertEquals(4, viewModel.compromisos.size)
        assertEquals(10500, viewModel.totalRecaudado)
        assertEquals(13000, viewModel.totalPorCobrar)
        assertEquals(33, viewModel.tasaCobranza)
    }

    @Test
    fun cargarEjecutivo_sinEmpresaEnLaCuenta_usaLaDeRoom() {
        viewModel.cargarEjecutivo("15.370.946-7")

        assertEquals("Crédito Andino", viewModel.empresa)
    }

    @Test
    fun cargarEjecutivo_creadoPorElAdministrador_entraConSuEmpresa() {
        viewModel.cargarEjecutivo("20.531.784-8", "EC-03")
        regla.dispatcher.scheduler.advanceUntilIdle()

        assertEquals("Crédito Andino", viewModel.empresa)
        assertEquals(4, viewModel.compromisos.size)
    }

    @Test
    fun cargarEjecutivo_conElServidorCaido_avisa() {
        coEvery { repositorio.listarPorEmpresa("EC-03") } throws Exception("Sin conexión")

        entrarComoClaudia()

        assertTrue(viewModel.mensajeEsError)
        assertEquals("Sin conexión", viewModel.mensaje)
        assertEquals(0, viewModel.tasaCobranza)
        assertTrue(viewModel.estado is EstadoCarga.Error)

        viewModel.consumirMensaje()
        assertNull(viewModel.mensaje)
    }

    @Test
    fun reintentar_despuesDeUnError_cargaLaCobranza() {
        coEvery { repositorio.listarPorEmpresa("EC-03") } throws Exception("Sin conexión") andThen emptyList()
        entrarComoClaudia()

        viewModel.reintentar()

        assertEquals(EstadoCarga.Listo, viewModel.estado)
        assertTrue(viewModel.estado.hayDatos)
    }

    @Test
    fun cargarEjecutivo_sinEmpresaEnNingunLado_loExplicaYPermiteReintentar() {
        viewModel.cargarEjecutivo("11.111.111-1")
        regla.dispatcher.scheduler.advanceUntilIdle()

        assertEquals("No se encontró la empresa de tu cuenta. Cierra sesión y vuelve a entrar.", viewModel.estado.aviso)

        viewModel.reintentar()
        assertEquals(EstadoCarga.Cargando, viewModel.estado)
        regla.dispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.estado is EstadoCarga.Error)
    }

    @Test
    fun buscadorDeCliente_filtraPorNombreRutYEstado() {
        entrarComoClaudia()
        assertEquals(2, viewModel.clientesVisibles)

        viewModel.cambiarBusquedaCliente("munoz")
        assertEquals(setOf("CP-3", "CP-4"), viewModel.compromisosVisibles.map { it.folio }.toSet())

        viewModel.cambiarFiltro(FiltroEjecutivo.VIGENTES)
        assertEquals(listOf("CP-3"), viewModel.compromisosVisibles.map { it.folio })

        viewModel.limpiarBusquedaCliente()
        assertEquals(3, viewModel.compromisosVisibles.size)
    }

    @Test
    fun buscarDeudor_soloConsultaConUnRutValido() {
        coEvery { usuarios.buscarNombrePorRut(RUT_CAMILA) } returns "Camila Rojas"

        viewModel.buscarDeudor("15.834")
        assertNull(viewModel.nombreDeudor)

        viewModel.buscarDeudor(RUT_CAMILA)
        assertEquals("Camila Rojas", viewModel.nombreDeudor)

        viewModel.limpiarDeudor()
        assertNull(viewModel.nombreDeudor)
        coVerify(exactly = 1) { usuarios.buscarNombrePorRut(any()) }
    }

    @Test
    fun buscarDeudor_conError_dejaElNombreLibre() {
        coEvery { usuarios.buscarNombrePorRut(any()) } throws Exception("Sin conexión")

        viewModel.buscarDeudor(RUT_CAMILA)

        assertNull(viewModel.nombreDeudor)
    }

    @Test
    fun registrarCompromiso_enviaElRutConFormatoYAvisa() {
        coEvery { repositorio.registrar(any()) } returns DatosDePrueba.compromiso("CP-9")
        entrarComoClaudia()
        var termino = false

        registrar { termino = true }

        assertTrue(termino)
        assertEquals("Crédito registrado: cuota 1 de 12", viewModel.mensaje)
        coVerify {
            repositorio.registrar(match {
                it.rutUsuario == RUT_CAMILA && it.nombreUsuario == "Camila Rojas" &&
                    it.empresaCodigo == "EC-03" && it.registradoPor == "EJ-03"
            })
        }
    }

    @Test
    fun registrarCompromiso_conError_seQuedaEnElFormulario() {
        coEvery { repositorio.registrar(any()) } throws Exception("Esa cuota ya está registrada")
        entrarComoClaudia()
        var termino = false

        registrar { termino = true }

        assertFalse(termino)
        assertEquals("Esa cuota ya está registrada", viewModel.errorRegistro)

        viewModel.limpiarErrorRegistro()
        assertNull(viewModel.errorRegistro)
    }

    @Test
    fun registrarCompromiso_sinEmpresa_pideVolverAEntrar() {
        registrar()

        assertTrue(viewModel.errorRegistro!!.startsWith("No se encontró la empresa"))
    }

    @Test
    fun anular_avisaElMotivo() {
        coEvery { repositorio.anular("CP-2", MotivoAnulacion.REPACTACION, "", "EJ-03", "EC-03") } returns
            DatosDePrueba.compromiso("CP-2", EstadoCompromiso.ANULADO)
        entrarComoClaudia()

        viewModel.anular("CP-2", MotivoAnulacion.REPACTACION, "")

        assertEquals("Compromiso anulado: Repactación", viewModel.mensaje)
    }

    @Test
    fun anular_conError_muestraElMensajeDelServidor() {
        coEvery { repositorio.anular(any(), any(), any(), any(), any()) } throws
            Exception("Un compromiso pagado nunca se anula")
        entrarComoClaudia()

        viewModel.anular("CP-1", MotivoAnulacion.OTRO, "Prueba")

        assertTrue(viewModel.mensajeEsError)
        assertEquals("Un compromiso pagado nunca se anula", viewModel.mensaje)
    }
}
