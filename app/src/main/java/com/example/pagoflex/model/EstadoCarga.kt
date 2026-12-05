package com.example.pagoflex.model

sealed class EstadoCarga {

    abstract val hayDatos: Boolean
    abstract val aviso: String?
    open val sePuedeReintentar: Boolean = false

    data object Cargando : EstadoCarga() {
        override val hayDatos = false
        override val aviso = "Cargando…"
    }

    data object Listo : EstadoCarga() {
        override val hayDatos = true
        override val aviso: String? = null
    }

    data class Error(
        override val aviso: String = "No se pudo cargar la información. Revisa tu conexión e intenta de nuevo."
    ) : EstadoCarga() {
        override val hayDatos = false
        override val sePuedeReintentar = true
    }

    data object CopiaLocal : EstadoCarga() {
        override val hayDatos = true
        override val aviso = "No se pudo actualizar: estás viendo la última copia guardada en el teléfono."
        override val sePuedeReintentar = true
    }
}
