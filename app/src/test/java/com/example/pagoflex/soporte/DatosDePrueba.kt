package com.example.pagoflex.soporte

import com.example.pagoflex.data.remote.CompromisoResponse
import com.example.pagoflex.data.remote.ComprobanteResponse
import com.example.pagoflex.data.remote.ReporteResponse
import com.example.pagoflex.data.remote.UsuarioResponse
import com.example.pagoflex.model.CanalPago
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.model.EstadoReporte
import com.example.pagoflex.model.MotivoAnulacion
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

object DatosDePrueba {

    const val RUT_CAMILA = "15.834.207-3"

    fun usuario(id: Long = 1, rolId: Long = 1, foto: String? = null) = UsuarioResponse(
        id = id,
        nombre = "Camila Rojas",
        rut = RUT_CAMILA,
        correo = "crojas@correo.ejemplo",
        rolId = rolId,
        rolNombre = "Usuario final",
        correoSecundario = null,
        telefono = null,
        empresaCodigo = null,
        foto = foto
    )

    fun compromiso(
        folio: String = "CP-1",
        estado: EstadoCompromiso = EstadoCompromiso.PENDIENTE,
        monto: Int = 10000,
        recargo: Int = 0,
        fecha: String = "10-12-2026",
        cuota: Int = 1,
        total: Int = 12,
        empresa: String = "EC-03",
        nombre: String = "Camila Rojas",
        rut: String = RUT_CAMILA,
        motivo: MotivoAnulacion? = null,
        comentario: String? = null
    ) = CompromisoResponse(
        folio = folio,
        codigoCredito = "CR-1",
        rutUsuario = rut,
        nombreUsuario = nombre,
        empresaCodigo = empresa,
        concepto = "Crédito de consumo",
        cuotaActual = cuota,
        totalCuotas = total,
        monto = monto,
        fechaVencimiento = fecha,
        estado = estado,
        recargoAplicado = recargo,
        registradoPor = "EJ-03",
        motivoAnulacion = motivo,
        comentarioAnulacion = comentario,
        anuladoPor = null,
        fechaAnulacion = null
    )

    fun comprobante(
        numero: String = "CPR-1",
        folio: String = "CP-1",
        fechaHora: String = "01-12-2026 10:00",
        aTiempo: Boolean = true,
        empresa: String = "EC-03"
    ) = ComprobanteResponse(
        numero = numero,
        compromisoFolio = folio,
        rutUsuario = RUT_CAMILA,
        empresaCodigo = empresa,
        fechaHora = fechaHora,
        montoPagado = 10000,
        canal = CanalPago.APP,
        aTiempo = aTiempo,
        medioPago = "Pago simulado"
    )

    fun reporte(
        numero: String = "RP-1",
        folio: String = "CP-1",
        estado: EstadoReporte = EstadoReporte.ABIERTO,
        agente: String? = null,
        respuesta: String? = null,
        nombre: String? = "Camila Rojas",
        empresa: String? = "Crédito Andino",
        cuota: Int? = 1
    ) = ReporteResponse(
        numero = numero,
        compromisoFolio = folio,
        rutUsuario = RUT_CAMILA,
        nombreUsuario = nombre,
        empresaCodigo = "EC-03",
        empresaNombre = empresa,
        concepto = "Crédito de consumo",
        cuotaActual = cuota,
        totalCuotas = 12,
        montoCuota = 10000,
        estadoCompromiso = EstadoCompromiso.EN_REVISION,
        motivo = "Otro",
        comentario = "No reconozco el cobro",
        fecha = "01-12-2026",
        estado = estado,
        agenteResponsable = agente,
        respuesta = respuesta
    )

    fun errorHttp(codigo: Int, cuerpo: String = ""): HttpException =
        HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType())))

    suspend fun mensajeDe(accion: suspend () -> Unit): String? = try {
        accion()
        null
    } catch (e: Exception) {
        e.message
    }
}
