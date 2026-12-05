package com.example.pagoflex.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagoflex.utils.Validaciones
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class RegistrarCompromisoViewModel : ViewModel() {

    var rut by mutableStateOf("")
        private set
    var deudor by mutableStateOf("")
        private set
    var concepto by mutableStateOf("")
        private set
    var totalCuotas by mutableStateOf("")
        private set
    var cuotaInicial by mutableStateOf("1")
        private set
    var monto by mutableStateOf("")
        private set
    var fecha by mutableStateOf("")
        private set
    var registrando by mutableStateOf(false)
        private set

    private var intentoEnvio by mutableStateOf(false)

    val fechaConGuiones: String get() = fecha.replace("/", "-")

    val fechaCompleta: Boolean get() = Validaciones.fechaValida(fechaConGuiones)

    fun cambiarRut(valor: String) { rut = valor }
    fun cambiarDeudor(valor: String) { deudor = valor }
    fun cambiarConcepto(valor: String) { concepto = valor }
    fun cambiarTotalCuotas(valor: String) { totalCuotas = valor }
    fun cambiarCuotaInicial(valor: String) { cuotaInicial = valor }
    fun cambiarMonto(valor: String) { monto = valor }
    fun detenerEnvio() { registrando = false }

    fun cambiarFecha(valor: String) {
        val digitos = valor.filter { it.isDigit() }.take(8)
        fecha = buildString {
            for (i in digitos.indices) {
                append(digitos[i])
                if ((i == 1 || i == 3) && i != digitos.lastIndex) append('/')
            }
        }
    }

    val errorRut: String?
        get() = when {
            !intentoEnvio -> null
            rut.isBlank() -> "Ingresa el RUT del deudor"
            !Validaciones.rutValido(rut) -> "RUT inválido"
            else -> null
        }

    val errorDeudor: String?
        get() = when {
            !intentoEnvio -> null
            deudor.isBlank() -> "Ingresa el nombre del deudor"
            !Validaciones.nombreSoloLetras(deudor) -> "El nombre no puede llevar números"
            else -> null
        }

    val errorConcepto: String?
        get() = if (intentoEnvio && concepto.isBlank()) "Ingresa el concepto" else null

    val errorTotalCuotas: String?
        get() = if (intentoEnvio && !Validaciones.cantidadCuotasValida(totalCuotas))
            "Ingresa una cantidad entre 1 y ${Validaciones.MAXIMO_CUOTAS}" else null

    val errorCuotaInicial: String?
        get() = if (intentoEnvio && Validaciones.cantidadCuotasValida(totalCuotas) &&
            !Validaciones.cuotaInicialValida(cuotaInicial, totalCuotas))
            "Debe estar entre 1 y la cantidad de cuotas" else null

    val errorMonto: String?
        get() = when {
            !intentoEnvio -> null
            monto.isBlank() -> "Ingresa el monto"
            !Validaciones.montoValido(monto) -> "El monto debe ser un número entero mayor a 0"
            else -> null
        }

    val errorFecha: String?
        get() = when {
            !intentoEnvio -> null
            !fechaCompleta -> "Ingresa una fecha válida (DD/MM/AAAA)"
            !Validaciones.fechaNoAnteriorAHoy(fechaConGuiones) -> "La fecha no puede ser anterior a hoy"
            else -> null
        }

    fun validar(): Boolean {
        intentoEnvio = true
        return listOf(
            errorRut, errorDeudor, errorConcepto, errorTotalCuotas, errorCuotaInicial, errorMonto, errorFecha
        ).all { it == null }
    }

    fun enviar(
        registrar: (
            deudor: String, rut: String, concepto: String,
            totalCuotas: Int, cuotaInicial: Int, montoCuota: Int, fecha: String
        ) -> Unit
    ) {
        if (registrando || !validar()) return
        registrando = true
        viewModelScope.launch {
            delay(1000)
            if (!validar()) {
                registrando = false
                return@launch
            }
            registrar(
                deudor,
                rut,
                concepto,
                totalCuotas.trim().toInt(),
                cuotaInicial.trim().toInt(),
                monto.trim().toInt(),
                fechaConGuiones
            )
        }
    }
}
