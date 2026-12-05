package com.example.pagoflex.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagoflex.data.UsuarioRepository
import com.example.pagoflex.utils.Validaciones
import kotlinx.coroutines.launch

class RecuperarContrasenaViewModel(
    private val repositorio: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    var correo by mutableStateOf("")
        private set
    var codigo by mutableStateOf("")
        private set
    var nueva by mutableStateOf("")
        private set
    var confirmar by mutableStateOf("")
        private set
    var nuevaVisible by mutableStateOf(false)
        private set
    var confirmarVisible by mutableStateOf(false)
        private set

    var errorCorreo by mutableStateOf<String?>(null)
        private set
    var errorCodigo by mutableStateOf<String?>(null)
        private set
    var errorNueva by mutableStateOf<String?>(null)
        private set
    var errorConfirmar by mutableStateOf<String?>(null)
        private set
    var errorGeneral by mutableStateOf<String?>(null)
        private set
    var cargando by mutableStateOf(false)
        private set

    var codigoEnviado by mutableStateOf(false)
        private set
    var minutosDeVigencia by mutableStateOf(0)
        private set
    var correoSimulado by mutableStateOf<String?>(null)
        private set
    var terminado by mutableStateOf(false)
        private set

    fun cambiarCorreo(valor: String) { correo = valor; errorCorreo = null; errorGeneral = null }
    fun cambiarCodigo(valor: String) {
        codigo = valor.filter { it.isDigit() }.take(LARGO_CODIGO)
        errorCodigo = null
        errorGeneral = null
    }
    fun cambiarNueva(valor: String) { nueva = valor; errorNueva = null }
    fun cambiarConfirmar(valor: String) { confirmar = valor; errorConfirmar = null }
    fun alternarNuevaVisible() { nuevaVisible = !nuevaVisible }
    fun alternarConfirmarVisible() { confirmarVisible = !confirmarVisible }

    fun validarCorreo(): Boolean {
        errorCorreo = when {
            correo.isBlank() -> "Ingresa tu correo"
            !Validaciones.correoValido(correo.trim()) -> "Correo no válido"
            else -> null
        }
        return errorCorreo == null
    }

    fun validarCambio(): Boolean {
        errorCodigo = if (codigo.length != LARGO_CODIGO) "Ingresa el código de $LARGO_CODIGO dígitos" else null
        errorNueva = when {
            nueva.isEmpty() -> "Ingresa una contraseña nueva"
            !Validaciones.contrasenaValida(nueva) || !Validaciones.tieneMayuscula(nueva) ||
                !Validaciones.tieneMinuscula(nueva) || !Validaciones.tieneNumero(nueva) ->
                "La contraseña debe tener al menos ${Validaciones.LARGO_MINIMO_CONTRASENA} caracteres, una mayúscula, una minúscula y un número"
            else -> null
        }
        errorConfirmar = when {
            confirmar.isEmpty() -> "Repite la contraseña"
            confirmar != nueva -> "Las contraseñas no coinciden"
            else -> null
        }
        return errorCodigo == null && errorNueva == null && errorConfirmar == null
    }

    fun pedirCodigo() {
        if (cargando || !validarCorreo()) return
        cargando = true
        errorGeneral = null
        viewModelScope.launch {
            try {
                val respuesta = repositorio.solicitarRecuperacion(correo.trim())
                minutosDeVigencia = respuesta.minutosDeVigencia
                correoSimulado = respuesta.codigo
                codigo = ""
                codigoEnviado = true
            } catch (e: Exception) {
                errorGeneral = e.message
            } finally {
                cargando = false
            }
        }
    }

    fun cambiarContrasena() {
        if (cargando || !validarCambio()) return
        cargando = true
        errorGeneral = null
        viewModelScope.launch {
            try {
                repositorio.confirmarRecuperacion(correo.trim(), codigo, nueva)
                terminado = true
            } catch (e: Exception) {
                errorGeneral = e.message
            } finally {
                cargando = false
            }
        }
    }

    fun consumirCorreoSimulado() { correoSimulado = null }

    fun usarOtroCorreo() {
        codigoEnviado = false
        codigo = ""
        nueva = ""
        confirmar = ""
        errorCodigo = null
        errorNueva = null
        errorConfirmar = null
        errorGeneral = null
    }

    companion object {
        const val LARGO_CODIGO = 6
    }
}
