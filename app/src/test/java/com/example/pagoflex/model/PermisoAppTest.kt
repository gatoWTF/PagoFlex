package com.example.pagoflex.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PermisoAppTest {

    @Test
    fun camara_explicaQuePasaConYSinPermiso() {
        assertEquals("Para tomarte la foto de perfil", PermisoApp.CAMARA.detalle(true, RolUsuario.AGENTE))
        assertEquals(
            "Sin permiso: puedes elegir una foto de tu galería",
            PermisoApp.CAMARA.detalle(false, RolUsuario.USUARIO_FINAL)
        )
    }

    @Test
    fun notificaciones_cambiaSegunElRol() {
        assertEquals(
            "Avisos cuando se acerca o vence una cuota",
            PermisoApp.NOTIFICACIONES.detalle(true, RolUsuario.USUARIO_FINAL)
        )
        assertEquals(
            "Sin permiso: no recibirás avisos de tus cuotas",
            PermisoApp.NOTIFICACIONES.detalle(false, RolUsuario.USUARIO_FINAL)
        )
        assertEquals(
            "Para recibir el código si olvidas tu contraseña",
            PermisoApp.NOTIFICACIONES.detalle(true, RolUsuario.EJECUTIVO)
        )
        assertEquals(
            "Sin permiso: el código de recuperación se mostrará en pantalla",
            PermisoApp.NOTIFICACIONES.detalle(false, RolUsuario.ADMINISTRADOR)
        )
    }

    @Test
    fun cadaPermisoTieneSuTitulo() {
        assertEquals(listOf("Cámara", "Notificaciones"), PermisoApp.entries.map { it.titulo })
    }
}
