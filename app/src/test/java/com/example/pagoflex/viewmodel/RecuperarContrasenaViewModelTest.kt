package com.example.pagoflex.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RecuperarContrasenaViewModelTest {

    private lateinit var viewModel: RecuperarContrasenaViewModel

    @Before
    fun preparar() {
        viewModel = RecuperarContrasenaViewModel()
    }

    @Test
    fun validarCorreo_vacio_pideElCorreo() {
        val resultado = viewModel.validarCorreo()

        assertFalse(resultado)
        assertEquals("Ingresa tu correo", viewModel.errorCorreo)
    }

    @Test
    fun validarCorreo_sinFormato_avisaQueNoEsValido() {
        viewModel.cambiarCorreo("camila")

        assertFalse(viewModel.validarCorreo())
        assertEquals("Correo no válido", viewModel.errorCorreo)
    }

    @Test
    fun validarCorreo_correcto_noMuestraError() {
        viewModel.cambiarCorreo(" crojas@correo.ejemplo ")

        assertTrue(viewModel.validarCorreo())
        assertNull(viewModel.errorCorreo)
    }

    @Test
    fun cambiarCodigo_soloGuardaSeisDigitos() {
        viewModel.cambiarCodigo("12a34-5678")

        assertEquals("123456", viewModel.codigo)
    }

    @Test
    fun validarCambio_conCodigoCortoYClaveDebil_muestraLosErrores() {
        viewModel.cambiarCodigo("123")
        viewModel.cambiarNueva("abc")
        viewModel.cambiarConfirmar("abc")

        assertFalse(viewModel.validarCambio())
        assertEquals("Ingresa el código de 6 dígitos", viewModel.errorCodigo)
        assertEquals(
            "La contraseña debe tener al menos 6 caracteres, una mayúscula, una minúscula y un número",
            viewModel.errorNueva
        )
        assertNull(viewModel.errorConfirmar)
    }

    @Test
    fun validarCambio_conConfirmacionDistinta_avisa() {
        viewModel.cambiarCodigo("123456")
        viewModel.cambiarNueva("Nueva2026")
        viewModel.cambiarConfirmar("Nueva2025")

        assertFalse(viewModel.validarCambio())
        assertEquals("Las contraseñas no coinciden", viewModel.errorConfirmar)
    }

    @Test
    fun validarCambio_conDatosCorrectos_devuelveTrue() {
        viewModel.cambiarCodigo("123456")
        viewModel.cambiarNueva("Nueva2026")
        viewModel.cambiarConfirmar("Nueva2026")

        assertTrue(viewModel.validarCambio())
    }

    @Test
    fun alternarConfirmarVisible_soloMuestraLaConfirmacion() {
        viewModel.alternarConfirmarVisible()

        assertTrue(viewModel.confirmarVisible)
        assertFalse(viewModel.nuevaVisible)
    }

    @Test
    fun usarOtroCorreo_vuelveAlPrimerPasoYLimpiaElCodigo() {
        viewModel.cambiarCodigo("123456")

        viewModel.usarOtroCorreo()

        assertFalse(viewModel.codigoEnviado)
        assertEquals("", viewModel.codigo)
    }
}
