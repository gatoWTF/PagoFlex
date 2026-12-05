package com.example.pagoflex.viewmodel

import android.app.Application
import android.content.SharedPreferences
import com.example.pagoflex.model.ModoTema
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ConfiguracionViewModelTest {

    private val app = mockk<Application>()
    private val prefs = mockk<SharedPreferences>()
    private val editor = mockk<SharedPreferences.Editor>(relaxed = true)

    @Before
    fun preparar() {
        every { app.getSharedPreferences("pagoflex_prefs", any()) } returns prefs
        every { prefs.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.putBoolean(any(), any()) } returns editor
        every { editor.putInt(any(), any()) } returns editor
        every { prefs.getString("modo_tema", any()) } returns "OSCURO"
        every { prefs.getBoolean("avisos_activos", any()) } returns true
        every { prefs.getInt("dias_aviso", any()) } returns 5
    }

    @Test
    fun alAbrir_leeLoGuardadoEnElTelefono() {
        val viewModel = ConfiguracionViewModel(app)

        assertEquals(ModoTema.OSCURO, viewModel.modoTema)
        assertTrue(viewModel.avisosActivos)
        assertEquals(5, viewModel.diasAviso)
    }

    @Test
    fun alAbrir_conUnTemaDesconocidoOElAntiguoSegunElSistema_usaElClaro() {
        every { prefs.getString("modo_tema", any()) } returns "MORADO" andThen "SISTEMA"

        assertFalse(ConfiguracionViewModel(app).temaOscuro)
        assertEquals(ModoTema.CLARO, ConfiguracionViewModel(app).modoTema)
    }

    @Test
    fun interruptorDeTema_alternaEntreClaroYOscuro() {
        val viewModel = ConfiguracionViewModel(app)

        viewModel.cambiarTemaOscuro(false)
        assertEquals(ModoTema.CLARO, viewModel.modoTema)

        viewModel.cambiarTemaOscuro(true)
        assertTrue(viewModel.temaOscuro)
        verify { editor.putString("modo_tema", "OSCURO") }
    }

    @Test
    fun avisosDisponibles_necesitanElPermisoYElInterruptor() {
        val viewModel = ConfiguracionViewModel(app)

        assertTrue(viewModel.avisosDisponibles(permisoNotificaciones = true))
        assertFalse(viewModel.avisosDisponibles(permisoNotificaciones = false))

        viewModel.cambiarAvisos(false)
        assertFalse(viewModel.avisosDisponibles(permisoNotificaciones = true))
    }

    @Test
    fun cambiar_actualizaLaPantallaYGuardaEnElTelefono() {
        val viewModel = ConfiguracionViewModel(app)

        viewModel.cambiarModoTema(ModoTema.CLARO)
        viewModel.cambiarAvisos(false)
        viewModel.cambiarDiasAviso(1)

        assertEquals(ModoTema.CLARO, viewModel.modoTema)
        assertFalse(viewModel.avisosActivos)
        assertEquals(1, viewModel.diasAviso)
        verify { editor.putString("modo_tema", "CLARO") }
        verify { editor.putBoolean("avisos_activos", false) }
        verify { editor.putInt("dias_aviso", 1) }
    }
}
