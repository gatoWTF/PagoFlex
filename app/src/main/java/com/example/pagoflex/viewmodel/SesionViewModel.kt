package com.example.pagoflex.viewmodel

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagoflex.data.UsuarioRepository
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.model.Usuario
import com.example.pagoflex.utils.Validaciones
import kotlinx.coroutines.launch

class SesionViewModel(
    private val repositorio: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    var idUsuario by mutableStateOf<Long?>(null)
        private set
    var nombre by mutableStateOf("")
        private set
    var rut by mutableStateOf("")
        private set
    var correo by mutableStateOf("")
        private set
    var rol by mutableStateOf<RolUsuario?>(null)
        private set

    var correoSecundario by mutableStateOf("")
        private set
    var telefono by mutableStateOf("")
        private set

    var fotoPerfil by mutableStateOf<Bitmap?>(null)
        private set
    var fotoUrl by mutableStateOf<String?>(null)
        private set
    val tieneFotoEnServidor: Boolean get() = fotoUrl != null
    val iniciales: String
        get() {
            val partes = nombre.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            val elegidas = if (partes.size >= 4) listOf(partes[0], partes[2]) else partes.take(2)
            return elegidas.joinToString("") { it.first().uppercaseChar().toString() }
        }
    var subiendoFoto by mutableStateOf(false)
        private set

    var errorCorreoSecundario by mutableStateOf<String?>(null)
        private set
    var errorTelefono by mutableStateOf<String?>(null)
        private set
    var mensaje by mutableStateOf<String?>(null)
        private set
    var mensajeEsError by mutableStateOf(false)
        private set
    var guardandoContacto by mutableStateOf(false)
        private set

    var bienvenida by mutableStateOf<String?>(null)
        private set

    var eliminandoCuenta by mutableStateOf(false)
        private set
    var cuentaEliminada by mutableStateOf(false)
        private set

    fun iniciarSesion(usuario: Usuario) {
        this.idUsuario = usuario.id
        this.nombre = usuario.nombre
        this.rut = usuario.rut
        this.correo = usuario.correo
        this.rol = usuario.rol
        this.telefono = usuario.telefono
        this.correoSecundario = usuario.correoSecundario
        this.fotoPerfil = null
        this.fotoUrl = usuario.fotoUrl
        this.bienvenida = "Ingresaste como ${usuario.rol.etiqueta}"
        limpiarErrores()
    }

    fun subirFoto(foto: Bitmap, jpg: ByteArray) {
        val id = idUsuario ?: return
        if (subiendoFoto) return
        subiendoFoto = true
        viewModelScope.launch {
            try {
                val actualizado = repositorio.subirFoto(id, jpg)
                fotoPerfil = foto
                fotoUrl = actualizado.fotoUrl
                mensaje = "Foto de perfil guardada en el servidor"
            } catch (e: Exception) {
                mensajeEsError = true
                mensaje = e.message
            } finally {
                subiendoFoto = false
            }
        }
    }

    fun cargarFoto(decodificar: (ByteArray) -> Bitmap?) {
        val url = fotoUrl ?: return
        if (fotoPerfil != null) return
        viewModelScope.launch {
            try {
                fotoPerfil = repositorio.descargarFoto(url)?.let(decodificar)
            } catch (e: Exception) {
                mensajeEsError = true
                mensaje = "No se pudo descargar la foto de perfil"
            }
        }
    }

    fun cambiarCorreoSecundario(nuevo: String) {
        correoSecundario = nuevo
        errorCorreoSecundario = null
    }

    fun cambiarTelefono(nuevo: String) {
        telefono = nuevo
        errorTelefono = null
    }

    fun actualizarDatos(usuario: Usuario) {
        nombre = usuario.nombre
        rut = usuario.rut
        correo = usuario.correo
        mensaje = "Datos actualizados"
    }

    fun validarContacto(): Boolean {
        val correo2 = correoSecundario.trim()
        errorCorreoSecundario =
            if (correo2.isEmpty() || Validaciones.correoValido(correo2)) null
            else "Correo no válido"
        errorTelefono =
            if (telefono.isBlank() || Validaciones.telefonoValido(telefono)) null
            else "Teléfono no válido"
        return errorCorreoSecundario == null && errorTelefono == null
    }

    fun guardarContacto() {
        if (!validarContacto()) return
        val id = idUsuario ?: return
        guardandoContacto = true
        viewModelScope.launch {
            try {
                val usuario = repositorio.guardarContacto(id, correoSecundario.trim(), telefono.trim())
                correoSecundario = usuario.correoSecundario
                telefono = usuario.telefono
                mensaje = "Datos de contacto guardados"
            } catch (e: Exception) {
                mensajeEsError = true
                mensaje = e.message
            } finally {
                guardandoContacto = false
            }
        }
    }

    fun eliminarCuenta() {
        val id = idUsuario ?: return
        if (eliminandoCuenta) return
        eliminandoCuenta = true
        viewModelScope.launch {
            try {
                repositorio.eliminar(id)
                cuentaEliminada = true
            } catch (e: Exception) {
                mensajeEsError = true
                mensaje = e.message
            } finally {
                eliminandoCuenta = false
            }
        }
    }

    fun consumirCuentaEliminada() { cuentaEliminada = false }

    fun consumirMensaje() {
        mensaje = null
        mensajeEsError = false
    }

    fun consumirBienvenida() { bienvenida = null }
    private fun limpiarErrores() {
        errorCorreoSecundario = null
        errorTelefono = null
        mensaje = null
        mensajeEsError = false
    }
}
