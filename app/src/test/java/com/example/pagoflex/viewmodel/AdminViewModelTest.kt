package com.example.pagoflex.viewmodel

import com.example.pagoflex.data.UsuarioRepository
import com.example.pagoflex.data.local.DatosSemilla
import com.example.pagoflex.data.local.dao.EmpresaClienteDao
import com.example.pagoflex.data.local.entity.EmpresaClienteEntity
import com.example.pagoflex.model.EstadoCarga
import com.example.pagoflex.model.FiltroCuentas
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.model.Usuario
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

class AdminViewModelTest {

    @get:Rule
    val regla = ReglaCorrutinas()

    private val repositorio = mockk<UsuarioRepository>()
    private val paula = Usuario(30, "Paula Saavedra", "14.629.853-2", "psaavedra@altosmaipo.ejemplo", RolUsuario.EJECUTIVO, empresaCodigo = "EC-01")

    private lateinit var viewModel: AdminViewModel

    @Before
    fun preparar() {
        viewModel = AdminViewModel(repositorio)
    }

    private fun llenarDatosValidos() {
        viewModel.cambiarNombre("Paula Saavedra")
        viewModel.cambiarRut("14.629.853-2")
        viewModel.cambiarCorreo("psaavedra@altosmaipo.ejemplo")
        viewModel.cambiarContrasena("Pagoflex1")
    }

    @Test
    fun validar_formularioVacio_muestraTodosLosErrores() {
        val resultado = viewModel.validar()

        assertFalse(resultado)
        assertEquals("Ingresa el nombre", viewModel.errorNombre)
        assertEquals("Ingresa el RUT", viewModel.errorRut)
        assertEquals("Ingresa el correo", viewModel.errorCorreo)
        assertEquals("Ingresa una contraseña inicial", viewModel.errorContrasena)
        assertEquals("Elige la empresa del ejecutivo", viewModel.errorEmpresa)
    }

    @Test
    fun validar_ejecutivoSinEmpresa_pideLaEmpresa() {
        llenarDatosValidos()

        assertFalse(viewModel.validar())
        assertEquals("Elige la empresa del ejecutivo", viewModel.errorEmpresa)
    }

    @Test
    fun validar_ejecutivoConEmpresa_esValido() {
        llenarDatosValidos()
        viewModel.elegirEmpresa("EC-01")

        assertTrue(viewModel.validar())
    }

    @Test
    fun validar_agenteSinEmpresa_esValido() {
        llenarDatosValidos()
        viewModel.elegirRol(RolUsuario.AGENTE)

        assertTrue(viewModel.validar())
        assertNull(viewModel.errorEmpresa)
    }

    @Test
    fun elegirRol_agente_borraLaEmpresaElegida() {
        viewModel.elegirEmpresa("EC-01")

        viewModel.elegirRol(RolUsuario.AGENTE)

        assertNull(viewModel.empresaCodigo)
    }

    @Test
    fun cargarEmpresas_recienInstalada_esperaQueRoomLasTenga() {
        val guardadas = MutableStateFlow(emptyList<EmpresaClienteEntity>())
        val dao = mockk<EmpresaClienteDao>()
        every { dao.observarTodas() } returns guardadas

        viewModel.cargarEmpresas(dao)
        guardadas.value = DatosSemilla.empresas
        regla.dispatcher.scheduler.advanceUntilIdle()

        assertEquals(8, viewModel.empresas.size)
        assertEquals("Altos del Maipo", viewModel.nombreEmpresa("EC-01"))
    }

    @Test
    fun crearCuenta_correcta_avisaCierraElFormularioYRecargaLaLista() {
        coEvery { repositorio.listarCuentasInternas(21) } returns emptyList() andThen listOf(paula)
        coEvery {
            repositorio.crearCuentaInterna(
                21, "Paula Saavedra", "14.629.853-2", "psaavedra@altosmaipo.ejemplo", 2, "EC-01", "Pagoflex1"
            )
        } returns paula
        viewModel.cargar(21)
        viewModel.abrirFormulario()
        llenarDatosValidos()
        viewModel.elegirEmpresa("EC-01")

        viewModel.crearCuenta()

        assertEquals("Cuenta creada: Paula Saavedra (Ejecutivo de empresa)", viewModel.mensaje)
        assertFalse(viewModel.formularioAbierto)
        assertEquals("", viewModel.contrasena)
        assertEquals(listOf(paula), viewModel.cuentas)

        viewModel.consumirMensaje()
        assertNull(viewModel.mensaje)
    }

    @Test
    fun crearCuenta_rechazadaPorElServidor_conservaLosDatos() {
        coEvery { repositorio.listarCuentasInternas(21) } returns emptyList()
        coEvery { repositorio.crearCuentaInterna(any(), any(), any(), any(), any(), any(), any()) } throws
            Exception("Ya existe una cuenta con este correo")
        viewModel.cargar(21)
        viewModel.abrirFormulario()
        llenarDatosValidos()
        viewModel.elegirRol(RolUsuario.AGENTE)

        viewModel.crearCuenta()

        assertTrue(viewModel.formularioAbierto)
        assertFalse(viewModel.guardando)
        assertEquals("Ya existe una cuenta con este correo", viewModel.errorGeneral)
        assertEquals("Paula Saavedra", viewModel.nombre)
    }

    @Test
    fun crearCuenta_sinSesionDeAdministrador_noLlamaAlServidor() {
        llenarDatosValidos()
        viewModel.elegirRol(RolUsuario.AGENTE)

        viewModel.crearCuenta()

        coVerify(exactly = 0) { repositorio.crearCuentaInterna(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun cargar_conElServidorCaido_avisa() {
        coEvery { repositorio.listarCuentasInternas(21) } throws Exception("Sin conexión")

        viewModel.cargar(21)

        assertTrue(viewModel.mensajeEsError)
        assertEquals("Sin conexión", viewModel.mensaje)
        assertTrue(viewModel.estado is EstadoCarga.Error)

        coEvery { repositorio.listarCuentasInternas(21) } returns listOf(paula)
        viewModel.reintentar()

        assertEquals(EstadoCarga.Listo, viewModel.estado)
        assertEquals(listOf(paula), viewModel.cuentas)
    }

    @Test
    fun reintentar_sinSesionDeAdministrador_noHaceNada() {
        viewModel.reintentar()

        assertEquals(EstadoCarga.Listo, viewModel.estado)
    }

    private val tomas = Usuario(31, "Tomás Peña", "16.203.481-5", "tpena@andino.ejemplo", RolUsuario.EJECUTIVO, empresaCodigo = "EC-03")
    private val daniela = Usuario(32, "Daniela Muñoz", "17.845.302-9", "dmunoz@pagoflex.ejemplo", RolUsuario.AGENTE)

    private fun cargarTresCuentas() {
        coEvery { repositorio.listarCuentasInternas(21) } returns listOf(paula, tomas, daniela)
        viewModel.cargar(21)
    }

    @Test
    fun buscarCuenta_porNombreSinTildesOPorCorreo() {
        cargarTresCuentas()

        viewModel.cambiarBusquedaCuenta("tomas")
        assertEquals(listOf(tomas), viewModel.cuentasVisibles)

        viewModel.cambiarBusquedaCuenta("  @pagoflex  ")
        assertEquals(listOf(daniela), viewModel.cuentasVisibles)

        viewModel.limpiarBusquedaCuenta()
        assertEquals("", viewModel.busquedaCuenta)
        assertEquals(3, viewModel.cuentasVisibles.size)
    }

    @Test
    fun buscarCuenta_porEmpresa_encuentraASusEjecutivos() {
        val dao = mockk<EmpresaClienteDao>()
        every { dao.observarTodas() } returns MutableStateFlow(DatosSemilla.empresas)
        viewModel.cargarEmpresas(dao)
        regla.dispatcher.scheduler.advanceUntilIdle()
        cargarTresCuentas()

        viewModel.cambiarBusquedaCuenta("credito andino")

        assertEquals(listOf(tomas), viewModel.cuentasVisibles)
    }

    @Test
    fun filtroCuentas_muestraSoloElRolElegidoYCuentaSegunLaBusqueda() {
        cargarTresCuentas()
        assertEquals(3, viewModel.cantidadCuentas(FiltroCuentas.TODOS))
        assertEquals(2, viewModel.cantidadCuentas(FiltroCuentas.EJECUTIVOS))
        assertEquals(1, viewModel.cantidadCuentas(FiltroCuentas.AGENTES))

        viewModel.cambiarFiltroCuentas(FiltroCuentas.AGENTES)
        assertEquals(FiltroCuentas.AGENTES, viewModel.filtroCuentas)
        assertEquals(listOf(daniela), viewModel.cuentasVisibles)

        viewModel.cambiarBusquedaCuenta("Paula")
        assertTrue(viewModel.cuentasVisibles.isEmpty())
        assertEquals(1, viewModel.cantidadCuentas(FiltroCuentas.EJECUTIVOS))
        assertEquals(0, viewModel.cantidadCuentas(FiltroCuentas.AGENTES))

        viewModel.cambiarFiltroCuentas(FiltroCuentas.EJECUTIVOS)
        assertEquals(listOf(paula), viewModel.cuentasVisibles)
    }

    @Test
    fun alternarContrasenaVisible_muestraYOculta() {
        viewModel.alternarContrasenaVisible()
        assertTrue(viewModel.contrasenaVisible)

        viewModel.alternarContrasenaVisible()
        assertFalse(viewModel.contrasenaVisible)
    }
}
