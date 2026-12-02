package com.example.pagoflex.viewmodel

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CambiarContrasenaViewModelTest {

    private lateinit var viewModel: CambiarContrasenaViewModel

    @Before
    fun preparar() {
        viewModel = CambiarContrasenaViewModel()
    }

    @Test
    fun alternarNuevaVisible_soloMuestraLaNueva() {
        viewModel.alternarNuevaVisible()

        assertTrue(viewModel.nuevaVisible)
        assertFalse(viewModel.actualVisible)
        assertFalse(viewModel.confirmarVisible)
    }
}