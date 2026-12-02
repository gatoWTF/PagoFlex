package com.example.pagoflex.viewmodel

import com.example.pagoflex.data.FeriadoRepository
import com.example.pagoflex.model.Feriado
import com.example.pagoflex.soporte.ReglaCorrutinas
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class FeriadosViewModelTest {

    @get:Rule
    val regla = ReglaCorrutinas()

    private val repositorio = mockk<FeriadoRepository>()
    private val viewModel = FeriadosViewModel(repositorio)
    private val navidad = Feriado("25-12-2026", "Navidad", true)

    @Test
    fun cargar_elMismoAnioDosVeces_consultaUnaSolaVez() {
        coEvery { repositorio.feriadosDelAnio(2026) } returns listOf(navidad)

        viewModel.cargar(2026)
        viewModel.cargar(2026)

        assertEquals(listOf(navidad), viewModel.feriados)
        coVerify(exactly = 1) { repositorio.feriadosDelAnio(2026) }
    }

    @Test
    fun cargar_conError_permiteIntentarDeNuevo() {
        coEvery { repositorio.feriadosDelAnio(2026) } throws Exception("Sin conexión") andThen listOf(navidad)

        viewModel.cargar(2026)
        assertEquals("Sin conexión", viewModel.error)

        viewModel.cargar(2026)
        assertNull(viewModel.error)
        assertEquals(1, viewModel.feriados.size)
    }
}
