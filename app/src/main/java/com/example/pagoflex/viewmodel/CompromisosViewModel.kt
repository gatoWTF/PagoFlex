package com.example.pagoflex.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagoflex.data.CompromisoRepository
import com.example.pagoflex.data.local.PagoFlexDatabase
import com.example.pagoflex.data.local.entity.EmpresaClienteEntity
import com.example.pagoflex.data.remote.ComprobanteResponse
import com.example.pagoflex.data.remote.CompromisoResponse
import com.example.pagoflex.data.remote.ReporteResponse
import com.example.pagoflex.data.remote.textoAnulacion
import com.example.pagoflex.model.Comprobante
import com.example.pagoflex.model.Compromiso
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.model.EstadoReporte
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class CompromisosViewModel @JvmOverloads constructor(
    app: Application,
    private val db: PagoFlexDatabase = PagoFlexDatabase.obtener(app),
    private val repositorio: CompromisoRepository = CompromisoRepository()
) : AndroidViewModel(app) {

    private var rutUsuario: String? = null

    var compromisos by mutableStateOf<List<Compromiso>>(emptyList())
        private set

    var comprobantes by mutableStateOf<List<Comprobante>>(emptyList())
        private set

    private var reportes by mutableStateOf<List<ReporteResponse>>(emptyList())

    var cargando by mutableStateOf(false)
        private set

    var errorCarga by mutableStateOf(false)
        private set

    var mensaje by mutableStateOf<String?>(null)
        private set
    var mensajeEsError by mutableStateOf(false)
        private set

    private var empresas: Map<String, EmpresaClienteEntity> = emptyMap()

    private var ultimoComprobante: Comprobante? = null

    fun cargarUsuario(rut: String) {
        rutUsuario = rut
        compromisos = emptyList()
        comprobantes = emptyList()
        reportes = emptyList()
        errorCarga = false
        cargarDeNuevo()
    }

    fun reintentar() {
        if (cargando) return
        cargarDeNuevo()
    }

    private fun cargarDeNuevo() {
        cargando = true
        viewModelScope.launch {
            recargar()
            cargando = false
        }
    }

    private suspend fun recargar() {
        val rut = rutUsuario ?: return
        try {
            cargarEmpresas()
            val lista = repositorio.listarPorUsuario(rut)
            val pagos = repositorio.listarComprobantes(rut)
            compromisos = lista.map { it.aModelo() }
            val compromisoPorFolio = compromisos.associateBy { it.folio }
            comprobantes = pagos
                .map { it.aModelo(compromisoPorFolio) }
                .sortedByDescending { ordenFechaHora(it.fechaHora) }
            reportes = runCatching { repositorio.listarReportesDe(rut) }.getOrDefault(reportes)
            errorCarga = false
        } catch (e: Exception) {
            errorCarga = true
            avisarError(e.message)
        }
    }

    private suspend fun cargarEmpresas() {
        if (empresas.isNotEmpty()) return
        val lista = withTimeoutOrNull(5000) {
            db.empresaClienteDao().observarTodas().first { it.isNotEmpty() }
        } ?: emptyList()
        empresas = lista.associateBy { it.codigo }
    }

    fun consumirMensaje() {
        mensaje = null
        mensajeEsError = false
    }

    private fun avisarError(texto: String?) {
        mensajeEsError = true
        mensaje = texto
    }

    val resumenDisponible: Boolean
        get() = compromisos.isNotEmpty() || (!cargando && !errorCarga)

    val porPagar: List<Compromiso>
        get() = compromisos.filter { it.estaPorPagar }

    val totalPorPagar: Int
        get() = porPagar.sumOf { it.totalAPagar }

    val cantidadVencidos: Int
        get() = compromisos.count { it.estado == EstadoCompromiso.VENCIDO }

    val proximoVencimiento: String?
        get() = compromisos
            .filter { it.estado == EstadoCompromiso.PENDIENTE }
            .minByOrNull { aOrden(it.fechaVencimiento) }?.fechaVencimiento

    val porcentajeCumplimiento: Int
        get() = if (comprobantes.isEmpty()) 100
        else comprobantes.count { it.aTiempo } * 100 / comprobantes.size

    fun buscarPorFolio(folio: String): Compromiso? = compromisos.find { it.folio == folio }

    fun buscarComprobante(folio: String): Comprobante? =
        ultimoComprobante?.takeIf { it.folio == folio } ?: comprobantes.find { it.folio == folio }

    fun esPagoRecien(folio: String): Boolean = ultimoComprobante?.folio == folio

    fun respuestaDeSoporte(folio: String): String? =
        reportes
            .filter { it.compromisoFolio == folio && it.estado == EstadoReporte.RESUELTO && !it.respuesta.isNullOrBlank() }
            .maxByOrNull { it.numero }
            ?.respuesta

    fun pagar(folio: String, alTerminar: (Comprobante) -> Unit) {
        viewModelScope.launch {
            try {
                val respuesta = repositorio.pagar(folio)
                recargar()
                val comprobante = respuesta.comprobante
                    .aModelo(compromisos.associateBy { it.folio })
                    .copy(siguienteCuota = respuesta.siguienteCuota?.aModelo())
                ultimoComprobante = comprobante
                alTerminar(comprobante)
            } catch (e: Exception) {
                avisarError(e.message)
            }
        }
    }

    fun reportarProblema(folio: String, motivo: String, comentario: String) {
        val rut = rutUsuario ?: return
        viewModelScope.launch {
            try {
                val reporte = repositorio.crearReporte(folio, rut, motivo, comentario)
                mensaje = "Reporte " + reporte.numero + " enviado"
                recargar()
            } catch (e: Exception) {
                avisarError(e.message)
            }
        }
    }

    private fun CompromisoResponse.aModelo(): Compromiso {
        val empresa = empresas[empresaCodigo]
        return Compromiso(
            folio = folio,
            empresa = empresa?.nombreFantasia ?: empresaCodigo,
            rubro = empresa?.rubro ?: "",
            concepto = concepto,
            cuotaActual = cuotaActual,
            totalCuotas = totalCuotas,
            monto = monto,
            fechaVencimiento = fechaVencimiento,
            estado = estado,
            recargo = recargoAplicado,
            codigoCredito = codigoCredito,
            motivoAnulacion = textoAnulacion()
        )
    }

    private fun ComprobanteResponse.aModelo(compromisoPorFolio: Map<String, Compromiso>): Comprobante {
        val nombreEmpresa = empresas[empresaCodigo]?.nombreFantasia ?: empresaCodigo
        val compromisoPagado = compromisoPorFolio[compromisoFolio]
        return Comprobante(
            folio = numero,
            folioCompromiso = compromisoFolio,
            concepto = compromisoPagado?.concepto ?: nombreEmpresa,
            empresa = nombreEmpresa,
            monto = montoPagado,
            fechaHora = fechaHora,
            aTiempo = aTiempo,
            canal = canal.etiqueta,
            cuota = compromisoPagado?.cuota,
            creditoTerminado = compromisoPagado?.esUltimaCuota == true
        )
    }

    private fun aOrden(fecha: String): Int {
        val partes = fecha.split("-")
        if (partes.size != 3) return 0
        return partes[2].toInt() * 10000 + partes[1].toInt() * 100 + partes[0].toInt()
    }

    private fun ordenFechaHora(fechaHora: String): String {
        val partes = fechaHora.trim().split(" ")
        val hora = partes.getOrElse(1) { "00:00" }
        return aOrden(partes[0]).toString() + hora
    }
}
