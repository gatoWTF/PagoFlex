package com.example.pagoflex.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagoflex.data.UsuarioRepository
import com.example.pagoflex.data.local.dao.EmpresaClienteDao
import com.example.pagoflex.data.local.entity.EmpresaClienteEntity
import com.example.pagoflex.model.EstadoCarga
import com.example.pagoflex.model.FiltroCuentas
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.model.Usuario
import com.example.pagoflex.model.buscarCuentas
import com.example.pagoflex.utils.Validaciones
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class AdminViewModel(
    private val repositorio: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    private var adminId: Long? = null

    var cuentas by mutableStateOf<List<Usuario>>(emptyList())
        private set
    var empresas by mutableStateOf<List<EmpresaClienteEntity>>(emptyList())
        private set
    var mensaje by mutableStateOf<String?>(null)
        private set
    var mensajeEsError by mutableStateOf(false)
        private set

    var formularioAbierto by mutableStateOf(false)
        private set
    var nombre by mutableStateOf("")
        private set
    var rut by mutableStateOf("")
        private set
    var correo by mutableStateOf("")
        private set
    var contrasena by mutableStateOf("")
        private set
    var contrasenaVisible by mutableStateOf(false)
        private set
    var rol by mutableStateOf(RolUsuario.EJECUTIVO)
        private set
    var empresaCodigo by mutableStateOf<String?>(null)
        private set

    var errorNombre by mutableStateOf<String?>(null)
        private set
    var errorRut by mutableStateOf<String?>(null)
        private set
    var errorCorreo by mutableStateOf<String?>(null)
        private set
    var errorContrasena by mutableStateOf<String?>(null)
        private set
    var errorEmpresa by mutableStateOf<String?>(null)
        private set
    var errorGeneral by mutableStateOf<String?>(null)
        private set
    var guardando by mutableStateOf(false)
        private set

    var estado by mutableStateOf<EstadoCarga>(EstadoCarga.Listo)
        private set

    var filtroCuentas by mutableStateOf(FiltroCuentas.TODOS)
        private set
    var busquedaCuenta by mutableStateOf("")
        private set

    private val cuentasBuscadas: List<Usuario>
        get() = buscarCuentas(cuentas, busquedaCuenta, ::nombreEmpresa)

    val cuentasVisibles: List<Usuario>
        get() = cuentasBuscadas.filter { filtroCuentas.incluye(it.rol) }

    fun cantidadCuentas(filtro: FiltroCuentas): Int = cuentasBuscadas.count { filtro.incluye(it.rol) }

    fun cambiarFiltroCuentas(nuevo: FiltroCuentas) { filtroCuentas = nuevo }
    fun cambiarBusquedaCuenta(texto: String) { busquedaCuenta = texto }
    fun limpiarBusquedaCuenta() { busquedaCuenta = "" }

    fun cargar(idAdministrador: Long) {
        adminId = idAdministrador
        estado = EstadoCarga.Cargando
        viewModelScope.launch {
            try {
                cuentas = repositorio.listarCuentasInternas(idAdministrador)
                estado = EstadoCarga.Listo
            } catch (e: Exception) {
                if (cuentas.isEmpty()) estado = EstadoCarga.Error()
                mensajeEsError = true
                mensaje = e.message
            }
        }
    }

    fun reintentar() {
        val id = adminId ?: return
        if (estado == EstadoCarga.Cargando) return
        cargar(id)
    }

    fun cargarEmpresas(dao: EmpresaClienteDao) {
        if (empresas.isNotEmpty()) return
        viewModelScope.launch {
            val lista = withTimeoutOrNull(5000) { dao.observarTodas().first { it.isNotEmpty() } } ?: emptyList()
            empresas = lista.sortedBy { it.codigo }
        }
    }

    fun nombreEmpresa(codigo: String?): String =
        empresas.firstOrNull { it.codigo == codigo }?.nombreFantasia ?: codigo.orEmpty()

    fun abrirFormulario() { formularioAbierto = true }

    fun cerrarFormulario() {
        formularioAbierto = false
        nombre = ""
        rut = ""
        correo = ""
        contrasena = ""
        contrasenaVisible = false
        rol = RolUsuario.EJECUTIVO
        empresaCodigo = null
        limpiarErrores()
    }

    fun cambiarNombre(valor: String) { nombre = valor; errorNombre = null }
    fun cambiarRut(valor: String) { rut = valor; errorRut = null; errorGeneral = null }
    fun cambiarCorreo(valor: String) { correo = valor; errorCorreo = null; errorGeneral = null }
    fun cambiarContrasena(valor: String) { contrasena = valor; errorContrasena = null }
    fun alternarContrasenaVisible() { contrasenaVisible = !contrasenaVisible }

    fun elegirRol(nuevo: RolUsuario) {
        rol = nuevo
        if (nuevo != RolUsuario.EJECUTIVO) empresaCodigo = null
        errorEmpresa = null
    }

    fun elegirEmpresa(codigo: String) { empresaCodigo = codigo; errorEmpresa = null }

    fun validar(): Boolean {
        errorNombre = when {
            nombre.isBlank() -> "Ingresa el nombre"
            !Validaciones.nombreLargo(nombre) -> "El nombre es muy corto"
            !Validaciones.nombreSoloLetras(nombre) -> "El nombre no puede llevar números"
            else -> null
        }
        errorRut = when {
            rut.isBlank() -> "Ingresa el RUT"
            !Validaciones.rutValido(rut) -> "RUT no válido"
            else -> null
        }
        errorCorreo = when {
            correo.isBlank() -> "Ingresa el correo"
            !Validaciones.correoValido(correo.trim()) -> "Correo no válido"
            else -> null
        }
        errorContrasena = when {
            contrasena.isEmpty() -> "Ingresa una contraseña inicial"
            !Validaciones.contrasenaValida(contrasena) || !Validaciones.tieneMayuscula(contrasena) ||
                !Validaciones.tieneMinuscula(contrasena) || !Validaciones.tieneNumero(contrasena) ->
                "La contraseña debe tener al menos ${Validaciones.LARGO_MINIMO_CONTRASENA} caracteres, una mayúscula, una minúscula y un número"
            else -> null
        }
        errorEmpresa = if (rol == RolUsuario.EJECUTIVO && empresaCodigo == null) "Elige la empresa del ejecutivo" else null

        return errorNombre == null && errorRut == null && errorCorreo == null &&
            errorContrasena == null && errorEmpresa == null
    }

    fun crearCuenta() {
        val id = adminId ?: return
        if (guardando || !validar()) return
        guardando = true
        errorGeneral = null
        viewModelScope.launch {
            try {
                val creada = repositorio.crearCuentaInterna(
                    adminId = id,
                    nombre = nombre.trim(),
                    rut = Validaciones.formatearRut(rut),
                    correo = correo.trim(),
                    rolId = rol.id,
                    empresaCodigo = empresaCodigo,
                    contrasena = contrasena
                )
                mensajeEsError = false
                mensaje = "Cuenta creada: " + creada.nombre + " (" + creada.rol.etiqueta + ")"
                cerrarFormulario()
                cuentas = repositorio.listarCuentasInternas(id)
            } catch (e: Exception) {
                errorGeneral = e.message
            } finally {
                guardando = false
            }
        }
    }

    fun consumirMensaje() {
        mensaje = null
        mensajeEsError = false
    }

    private fun limpiarErrores() {
        errorNombre = null
        errorRut = null
        errorCorreo = null
        errorContrasena = null
        errorEmpresa = null
        errorGeneral = null
    }
}
