package com.example.pagoflex.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagoflex.data.CompromisoRepository
import com.example.pagoflex.data.local.PagoFlexDatabase
import com.example.pagoflex.data.remote.ReporteResponse
import com.example.pagoflex.model.EstadoCarga
import com.example.pagoflex.model.EstadoReporte
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class ReporteGestion(
    val numero: String,
    val usuario: String,
    val folio: String,
    val empresa: String,
    val detalleCompromiso: String,
    val montoCuota: Int?,
    val motivo: String,
    val comentario: String,
    val fecha: String,
    val estado: EstadoReporte,
    val agente: String?,
    val esMio: Boolean
)

class AgenteViewModel @JvmOverloads constructor(
    app: Application,
    private val db: PagoFlexDatabase = PagoFlexDatabase.obtener(app),
    private val repositorio: CompromisoRepository = CompromisoRepository()
) : AndroidViewModel(app) {

    private var agenteCodigo: String? = null
    private var rutAgente: String = ""

    var reportes by mutableStateOf<List<ReporteGestion>>(emptyList())
        private set
    var mensaje by mutableStateOf<String?>(null)
        private set
    var mensajeEsError by mutableStateOf(false)
        private set

    var estado by mutableStateOf<EstadoCarga>(EstadoCarga.Listo)
        private set

    val cantidadAbiertos: Int get() = reportes.count { it.estado == EstadoReporte.ABIERTO }

    fun cargarAgente(rut: String) {
        rutAgente = rut
        agenteCodigo = null
        reportes = emptyList()
        estado = EstadoCarga.Cargando
        viewModelScope.launch {
            codigoDelAgente()
            recargar()
        }
    }

    private suspend fun codigoDelAgente(): String {
        agenteCodigo?.let { return it }
        val rutSinFormato = rutAgente.trim().uppercase().replace(".", "").replace("-", "")
        withTimeoutOrNull(5000) { db.agenteDao().observarTodos().first { it.isNotEmpty() } }
        val codigo = db.agenteDao().buscarPorRut(rutSinFormato)?.codigo ?: rutSinFormato
        agenteCodigo = codigo
        return codigo
    }

    fun actualizar() {
        if (estado == EstadoCarga.Cargando) return
        if (reportes.isEmpty()) estado = EstadoCarga.Cargando
        viewModelScope.launch { recargar() }
    }

    fun tomar(numero: String) {
        viewModelScope.launch {
            val codigo = codigoDelAgente()
            try {
                repositorio.tomarReporte(numero, codigo)
                mensaje = "Reporte tomado"
            } catch (e: Exception) {
                avisarError(e.message)
            }
            recargar()
        }
    }

    fun resolver(numero: String, respuesta: String) {
        viewModelScope.launch {
            val codigo = codigoDelAgente()
            try {
                repositorio.resolverReporte(numero, codigo, respuesta.trim())
                mensaje = "Reporte resuelto"
            } catch (e: Exception) {
                avisarError(e.message)
            }
            recargar()
        }
    }

    fun consumirMensaje() {
        mensaje = null
        mensajeEsError = false
    }

    private fun avisarError(texto: String?) {
        mensajeEsError = true
        mensaje = texto
    }

    private suspend fun recargar() {
        try {
            reportes = repositorio.listarReportes().map { it.aGestion() }
            estado = EstadoCarga.Listo
        } catch (e: Exception) {
            if (reportes.isEmpty()) estado = EstadoCarga.Error()
            avisarError(e.message)
        }
    }

    private fun ReporteResponse.aGestion(): ReporteGestion {
        val cuota = if (cuotaActual != null && totalCuotas != null) "cuota $cuotaActual de $totalCuotas" else null
        return ReporteGestion(
            numero = numero,
            usuario = nombreUsuario ?: rutUsuario,
            folio = compromisoFolio,
            empresa = empresaNombre ?: "Compromiso no encontrado",
            detalleCompromiso = listOfNotNull(concepto, cuota).joinToString(" · "),
            montoCuota = montoCuota,
            motivo = motivo,
            comentario = comentario,
            fecha = fecha,
            estado = estado,
            agente = agenteResponsable,
            esMio = agenteResponsable != null && agenteResponsable == agenteCodigo
        )
    }
}
