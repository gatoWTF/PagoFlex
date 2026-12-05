package com.example.pagoflex.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagoflex.data.CompromisoRepository
import com.example.pagoflex.data.SinConexionException
import com.example.pagoflex.data.local.PagoFlexDatabase
import com.example.pagoflex.data.local.entity.CompromisoGuardadoEntity
import com.example.pagoflex.data.local.entity.EmpresaClienteEntity
import com.example.pagoflex.data.remote.ComprobanteResponse
import com.example.pagoflex.data.remote.CompromisoResponse
import com.example.pagoflex.data.remote.ReporteResponse
import com.example.pagoflex.data.remote.textoAnulacion
import com.example.pagoflex.model.Comprobante
import com.example.pagoflex.model.Compromiso
import com.example.pagoflex.model.EstadoCarga
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.model.EstadoReporte
import com.example.pagoflex.utils.FormatoFecha
import com.example.pagoflex.utils.FormatoMoneda
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar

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

    var estado by mutableStateOf<EstadoCarga>(EstadoCarga.Listo)
        private set

    val cargando: Boolean get() = estado == EstadoCarga.Cargando

    val errorCarga: Boolean get() = estado is EstadoCarga.Error

    var pagando by mutableStateOf(false)
        private set
    var errorPago by mutableStateOf<String?>(null)
        private set

    var mensaje by mutableStateOf<String?>(null)
        private set
    var mensajeEsError by mutableStateOf(false)
        private set

    private var empresas: Map<String, EmpresaClienteEntity> = emptyMap()

    private var compromisosRecibidos: List<CompromisoResponse> = emptyList()

    private var pagosRecibidos: List<ComprobanteResponse> = emptyList()

    private var esperandoEmpresas = false

    private var ultimoComprobante: Comprobante? = null

    fun cargarUsuario(rut: String) {
        rutUsuario = rut
        compromisosRecibidos = emptyList()
        pagosRecibidos = emptyList()
        compromisos = emptyList()
        comprobantes = emptyList()
        reportes = emptyList()
        cargarDeNuevo()
    }

    fun reintentar() {
        if (cargando || rutUsuario == null) return
        cargarDeNuevo()
    }

    private fun cargarDeNuevo() {
        estado = EstadoCarga.Cargando
        viewModelScope.launch { recargar() }
    }

    private suspend fun recargar() {
        val rut = rutUsuario ?: return
        try {
            cargarEmpresas()
            compromisosRecibidos = repositorio.listarPorUsuario(rut)
            pagosRecibidos = repositorio.listarComprobantes(rut)
            armarListas()
            reportes = runCatching { repositorio.listarReportesDe(rut) }.getOrDefault(reportes)
            guardarCopiaLocal(rut)
            estado = EstadoCarga.Listo
            if (empresas.isEmpty()) esperarEmpresas()
        } catch (e: Exception) {
            if (compromisos.isEmpty()) compromisos = leerCopiaLocal(rut)
            estado = if (compromisos.isEmpty()) EstadoCarga.Error() else EstadoCarga.CopiaLocal
            avisarError(e.message)
        }
    }

    private suspend fun guardarCopiaLocal(rut: String) {
        runCatching {
            val copia = db.compromisoGuardadoDao()
            copia.borrarDelUsuario(rut)
            copia.guardarTodos(compromisos.map { CompromisoGuardadoEntity.desde(it, rut) })
        }
    }

    private suspend fun leerCopiaLocal(rut: String): List<Compromiso> =
        runCatching {
            db.compromisoGuardadoDao().listarDelUsuario(rut)
                .map { it.aModelo() }
                .sortedBy { aOrden(it.fechaVencimiento) }
        }.getOrDefault(emptyList())

    private suspend fun cargarEmpresas() {
        if (empresas.isNotEmpty()) return
        val lista = withTimeoutOrNull(5000) {
            db.empresaClienteDao().observarTodas().first { it.isNotEmpty() }
        } ?: emptyList()
        empresas = lista.associateBy { it.codigo }
    }

    private fun armarListas() {
        compromisos = compromisosRecibidos.map { it.aModelo() }
        val compromisoPorFolio = compromisos.associateBy { it.folio }
        comprobantes = pagosRecibidos
            .map { it.aModelo(compromisoPorFolio) }
            .sortedByDescending { ordenFechaHora(it.fechaHora) }
    }

    private fun esperarEmpresas() {
        if (esperandoEmpresas) return
        esperandoEmpresas = true
        viewModelScope.launch {
            try {
                val lista = db.empresaClienteDao().observarTodas().first { it.isNotEmpty() }
                empresas = lista.associateBy { it.codigo }
                val rut = rutUsuario
                if (rut != null && compromisosRecibidos.isNotEmpty()) {
                    armarListas()
                    guardarCopiaLocal(rut)
                }
            } finally {
                esperandoEmpresas = false
            }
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

    val resumenDisponible: Boolean
        get() = compromisos.isNotEmpty() || estado.hayDatos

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

    fun porVencerDentroDe(dias: Int, hoy: Calendar = Calendar.getInstance()): List<Compromiso> {
        val desde = aOrden(hoy)
        val limite = (hoy.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, dias) }
        val hasta = aOrden(limite)
        return compromisos.filter {
            it.estado == EstadoCompromiso.PENDIENTE && aOrden(it.fechaVencimiento) in desde..hasta
        }
    }

    fun textoAviso(dias: Int, hoy: Calendar = Calendar.getInstance()): String? {
        if (!resumenDisponible) return null
        val total = FormatoMoneda.clp(totalPorPagar)
        val porVencer = porVencerDentroDe(dias, hoy)
        val plazo = if (dias == 1) "hoy o mañana" else "en los próximos $dias días"
        val proximo = proximoVencimiento
        return when {
            cantidadVencidos == 1 ->
                "Tienes 1 pago vencido. Total por pagar: $total"
            cantidadVencidos > 1 ->
                "Tienes $cantidadVencidos pagos vencidos. Total por pagar: $total"
            porVencer.size == 1 ->
                "1 pago vence $plazo: ${FormatoMoneda.clp(porVencer.first().totalAPagar)}. Total por pagar: $total"
            porVencer.size > 1 ->
                "${porVencer.size} pagos vencen $plazo. Total por pagar: $total"
            proximo != null ->
                "Tu próximo pago vence el ${FormatoFecha.paraMostrar(proximo)}. Total por pagar: $total"
            else -> "No tienes pagos pendientes."
        }
    }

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
        if (pagando) return
        pagando = true
        errorPago = null
        viewModelScope.launch {
            try {
                val respuesta = repositorio.pagar(folio)
                runCatching { db.compromisoGuardadoDao().actualizarEstado(folio, EstadoCompromiso.PAGADO) }
                recargar()
                val comprobante = respuesta.comprobante
                    .aModelo(compromisos.associateBy { it.folio })
                    .copy(siguienteCuota = respuesta.siguienteCuota?.aModelo())
                ultimoComprobante = comprobante
                alTerminar(comprobante)
            } catch (e: SinConexionException) {
                errorPago = e.message
            } catch (e: Exception) {
                errorPago = e.message ?: "No se pudo procesar el pago. Intenta de nuevo."
                recargar()
            } finally {
                pagando = false
            }
        }
    }

    fun consumirErrorPago() {
        errorPago = null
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

    private fun aOrden(fecha: Calendar): Int =
        fecha.get(Calendar.YEAR) * 10000 + (fecha.get(Calendar.MONTH) + 1) * 100 + fecha.get(Calendar.DAY_OF_MONTH)

    private fun ordenFechaHora(fechaHora: String): String {
        val partes = fechaHora.trim().split(" ")
        val hora = partes.getOrElse(1) { "00:00" }
        return aOrden(partes[0]).toString() + hora
    }
}
