package com.example.pagoflex.model

enum class PermisoApp(val titulo: String) {
    CAMARA("Cámara"),
    NOTIFICACIONES("Notificaciones");

    fun detalle(concedido: Boolean, rol: RolUsuario?): String = when (this) {
        CAMARA ->
            if (concedido) "Para tomarte la foto de perfil"
            else "Sin permiso: puedes elegir una foto de tu galería"
        NOTIFICACIONES -> when {
            rol == RolUsuario.USUARIO_FINAL && concedido -> "Avisos cuando se acerca o vence una cuota"
            rol == RolUsuario.USUARIO_FINAL -> "Sin permiso: no recibirás avisos de tus cuotas"
            concedido -> "Para recibir el código si olvidas tu contraseña"
            else -> "Sin permiso: el código de recuperación se mostrará en pantalla"
        }
    }
}
