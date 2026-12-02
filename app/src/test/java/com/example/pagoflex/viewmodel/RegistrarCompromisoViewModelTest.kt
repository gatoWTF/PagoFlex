package com.example.pagoflex.viewmodel

import com.example.pagoflex.soporte.ReglaCorrutinas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class RegistrarCompromisoViewModelTest {

    @get:Rule
    val regla = ReglaCorrutinas()

    private lateinit var viewModel: RegistrarCompromisoViewModel
    private val enviados = mutableListOf<String>()

    @Before
    fun preparar() {
        viewModel = RegistrarCompromisoViewModel()
    }

    private fun llenarDatosValidos() {
        viewModel.cambiarRut("15.834.207-3")
        viewModel.cambiarDeudor("Camila Rojas")
        viewModel.cambiarConcepto("Crédito de consumo")
        viewModel.cambiarTotalCuotas("12")
        viewModel.cambiarMonto("50000")
        viewModel.cambiarFecha("25122099")
    }

    private fun enviar() = viewModel.enviar { deudor, rut, _, total, inicial, monto, fecha ->
        enviados.add("$deudor|$rut|$total|$inicial|$monto|$fecha")
    }

    @Test
    fun alAbrir_noMuestraErrores() {
        assertNull(viewModel.errorRut)
        assertNull(viewModel.errorFecha)
        assertEquals("1", viewModel.cuotaInicial)
    }

    @Test
    fun validar_formularioVacio_muestraUnErrorPorCampo() {
        assertFalse(viewModel.validar())

        assertEquals("Ingresa el RUT del deudor", viewModel.errorRut)
        assertEquals("Ingresa el nombre del deudor", viewModel.errorDeudor)
        assertEquals("Ingresa el concepto", viewModel.errorConcepto)
        assertEquals("Ingresa una cantidad entre 1 y 120", viewModel.errorTotalCuotas)
        assertEquals("Debe estar entre 1 y la cantidad de cuotas", viewModel.errorCuotaInicial)
        assertEquals("Monto inválido (entero positivo)", viewModel.errorMonto)
        assertEquals("Ingresa una fecha válida (DD/MM/AAAA)", viewModel.errorFecha)
    }

    @Test
    fun validar_conValoresIncorrectos_explicaCadaUno() {
        llenarDatosValidos()
        viewModel.cambiarRut("15.834.207-0")
        viewModel.cambiarDeudor("Camila 2")
        viewModel.cambiarCuotaInicial("13")
        viewModel.cambiarFecha("01012020")

        assertFalse(viewModel.validar())
        assertEquals("RUT inválido", viewModel.errorRut)
        assertEquals("El nombre no puede llevar números", viewModel.errorDeudor)
        assertEquals("Debe estar entre 1 y la cantidad de cuotas", viewModel.errorCuotaInicial)
        assertEquals("La fecha no puede ser anterior a hoy", viewModel.errorFecha)
    }

    @Test
    fun cambiarFecha_agregaLasBarrasYCortaEnOchoDigitos() {
        viewModel.cambiarFecha("25")
        assertEquals("25", viewModel.fecha)

        viewModel.cambiarFecha("25122099123")
        assertEquals("25/12/2099", viewModel.fecha)
        assertEquals("25-12-2099", viewModel.fechaConGuiones)
        assertTrue(viewModel.fechaCompleta)
    }

    @Test
    fun enviar_conDatosCorrectos_registraUnaSolaVez() {
        llenarDatosValidos()

        enviar()
        enviar()
        assertTrue(viewModel.registrando)
        regla.dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("Camila Rojas|15.834.207-3|12|1|50000|25-12-2099"), enviados)
    }

    @Test
    fun enviar_siSeBorraUnCampoMientrasEspera_noRegistra() {
        llenarDatosValidos()

        enviar()
        viewModel.cambiarMonto("")
        regla.dispatcher.scheduler.advanceUntilIdle()

        assertTrue(enviados.isEmpty())
        assertFalse(viewModel.registrando)
    }

    @Test
    fun detenerEnvio_despuesDeUnErrorDelServidor_permiteReintentar() {
        llenarDatosValidos()
        enviar()
        regla.dispatcher.scheduler.advanceUntilIdle()

        viewModel.detenerEnvio()

        assertFalse(viewModel.registrando)
    }
}
