package com.example.pagoflex.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagoflex.data.CompromisoRepository
import com.example.pagoflex.data.UsuarioRepository
import com.example.pagoflex.data.local.PagoFlexDatabase
import com.example.pagoflex.data.local.entity.EjecutivoEntity
import com.example.pagoflex.data.remote.CompromisoResponse
import com.example.pagoflex.data.remote.NuevoCompromisoRequest
import com.example.pagoflex.data.remote.textoAnulacion
import com.example.pagoflex.model.CompromisoEmpresa
import com.example.pagoflex.model.EstadoCarga
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.model.FiltroEjecutivo
import com.example.pagoflex.model.MotivoAnulacion
import com.example.pagoflex.model.contarClientes
import com.example.pagoflex.model.filtrarCompromisos
import com.example.pagoflex.utils.Validaciones
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class EjecutivoViewModel @JvmOverloads constructor(
    app: Application,
    private val db: PagoFlexDatabase = PagoFlexDatabase.obtener(app),
    private val repositorio: CompromisoRepository = CompromisoRepository(),
    private val usuarios: UsuarioRepository = UsuarioRepository()
) : AndroidViewModel(app) {

    private var empresaCodigo: String? = null
    private var ejecutivoCodigo: String? = null

    var empresa by mutableStateOf("")
        private set

    var compromisos by mutableStateOf<List<CompromisoEmpresa>>(emptyList())
        private set

    var filtro by mutableStateOf(FiltroEjecutivo.TODOS)
        private set
    var busquedaCliente by mutableStateOf("")
        private set

    val compromisosVisibles: List<CompromisoEmpresa>
        get() = filtrarCompromisos(compromisos, filtro, busquedaCliente)

    val clientesVisibles: Int
        get() = contarClientes(compromisosVisibles)

    fun cambiarFiltro(nuevo: FiltroEjecutivo) { filtro = nuevo }
    fun cambiarBusquedaCliente(texto: String) { busquedaCliente = texto }
    fun limpiarBusquedaCliente() { busquedaCliente = "" }

    var mensaje by mutableStateOf<String?>(null)
        private set
    var mensajeEsError by mutableStateOf(false)
        private set

    var errorRegistro by mutableStateOf<String?>(null)
        private set
    fun limpiarErrorRegistro() { errorRegistro = null }

    var nombreDeudor by mutableStateOf<String?>(null)
        private set
    private var busquedaDeudor: Job? = null

    fun buscarDeudor(rut: String) {
        busquedaDeudor?.cancel()
        nombreDeudor = null
        if (!Validaciones.rutValido(rut)) return
        busquedaDeudor = viewModelScope.launch {
            nombreDeudor = try {
                usuarios.buscarNombrePorRut(rut.trim())
            } catch (e: Exception) {
                null
            }
        }
    }

    fun limpiarDeudor() {
        busquedaDeudor?.cancel()
        nombreDeudor = null
    }

    var estado by mutableStateOf<EstadoCarga>(EstadoCarga.Listo)
        private set

    private var rutCuenta: String? = null
    private var empresaCuenta: String? = null

    fun cargarEjecutivo(rut: String, empresaDeLaCuenta: String? = null) {
        rutCuenta = rut
        empresaCuenta = empresaDeLaCuenta
        empresaCodigo = null
        ejecutivoCodigo = null
        empresa = ""
        compromisos = emptyList()
        filtro = FiltroEjecutivo.TODOS
        busquedaCliente = ""
        estado = EstadoCarga.Cargando
        viewModelScope.launch {
            val rutSinFormato = rut.trim().uppercase().replace(".", "").replace("-", "")
            val intentos = if (empresaDeLaCuenta == null) 10 else 2
            val ejecutivoLocal = esperarEjecutivo(rutSinFormato, intentos)
            val codigoEmpresa = empresaDeLaCuenta ?: ejecutivoLocal?.empresaCodigo
            if (codigoEmpresa == null) {
                estado = EstadoCarga.Error("No se encontró la empresa de tu cuenta. Cierra sesión y vuelve a entrar.")
                return@launch
            }
            ejecutivoCodigo = ejecutivoLocal?.codigo ?: rutSinFormato
            empresaCodigo = codigoEmpresa
            empresa = db.empresaClienteDao().obtenerPorCodigo(codigoEmpresa)?.nombreFantasia
                ?: codigoEmpresa
            recargar()
        }
    }

    fun reintentar() {
        if (estado == EstadoCarga.Cargando) return
        if (empresaCodigo == null) {
            rutCuenta?.let { cargarEjecutivo(it, empresaCuenta) }
            return
        }
        estado = EstadoCarga.Cargando
        viewModelScope.launch { recargar() }
    }

    private suspend fun esperarEjecutivo(rutSinFormato: String, intentos: Int): EjecutivoEntity? {
        repeat(intentos) {
            db.ejecutivoDao().buscarPorRut(rutSinFormato)?.let { return it }
            delay(500)
        }
        return null
    }

    private suspend fun recargar() {
        val codigo = empresaCodigo ?: return
        try {
            compromisos = repositorio.listarPorEmpresa(codigo).map { it.aModelo() }
            estado = EstadoCarga.Listo
        } catch (e: Exception) {
            if (compromisos.isEmpty()) estado = EstadoCarga.Error()
            avisarError(e.message)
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

    private val porCobrar: List<CompromisoEmpresa>
        get() = compromisos.filter {
            it.estado == EstadoCompromiso.PENDIENTE || it.estado == EstadoCompromiso.VENCIDO
        }

    private val pagados: List<CompromisoEmpresa>
        get() = compromisos.filter { it.estado == EstadoCompromiso.PAGADO }

    val totalRecaudado: Int get() = pagados.sumOf { it.monto + it.recargo }
    val totalPorCobrar: Int get() = porCobrar.sumOf { it.monto + it.recargo }

    val tasaCobranza: Int
        get() {
            val base = pagados.size + porCobrar.size
            return if (base == 0) 0 else pagados.size * 100 / base
        }

    fun registrarCompromiso(
        deudor: String,
        rutDeudor: String,
        concepto: String,
        totalCuotas: Int,
        cuotaInicial: Int,
        montoCuota: Int,
        fechaVencimiento: String,
        alTerminar: () -> Unit
    ) {
        errorRegistro = null
        val empresaActual = empresaCodigo
        val registrador = ejecutivoCodigo
        if (empresaActual == null || registrador == null) {
            errorRegistro = "No se encontró la empresa de tu cuenta. Cierra sesión y vuelve a entrar."
            return
        }
        viewModelScope.launch {
            try {
                val creado = repositorio.registrar(
                    NuevoCompromisoRequest(
                        rutUsuario = Validaciones.formatearRut(rutDeudor),
                        nombreUsuario = deudor.trim(),
                        empresaCodigo = empresaActual,
                        concepto = concepto.trim(),
                        totalCuotas = totalCuotas,
                        cuotaInicial = cuotaInicial,
                        monto = montoCuota,
                        fechaVencimiento = fechaVencimiento.trim(),
                        registradoPor = registrador
                    )
                )
                mensaje = "Crédito registrado: cuota " + creado.cuotaActual + " de " + creado.totalCuotas
                recargar()
                alTerminar()
            } catch (e: Exception) {
                errorRegistro = e.message ?: "No se pudo registrar el crédito"
            }
        }
    }

    fun anular(folio: String, motivo: MotivoAnulacion, comentario: String) {
        val empresaActual = empresaCodigo ?: return
        val ejecutivo = ejecutivoCodigo ?: return
        viewModelScope.launch {
            try {
                repositorio.anular(folio, motivo, comentario, ejecutivo, empresaActual)
                mensaje = "Compromiso anulado: " + motivo.etiqueta
                recargar()
            } catch (e: Exception) {
                avisarError(e.message)
            }
        }
    }

    private fun CompromisoResponse.aModelo(): CompromisoEmpresa = CompromisoEmpresa(
        folio = folio,
        deudor = nombreUsuario,
        rutDeudor = rutUsuario,
        concepto = concepto,
        cuotaActual = cuotaActual,
        totalCuotas = totalCuotas,
        monto = monto,
        fechaVencimiento = fechaVencimiento,
        estado = estado,
        recargo = recargoAplicado,
        motivoAnulacion = textoAnulacion()
    )
}
