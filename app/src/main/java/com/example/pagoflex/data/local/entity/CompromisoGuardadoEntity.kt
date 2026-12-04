package com.example.pagoflex.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.pagoflex.model.Compromiso
import com.example.pagoflex.model.EstadoCompromiso

@Entity(tableName = "compromiso_guardado")
data class CompromisoGuardadoEntity(
    @PrimaryKey val folio: String,
    val rutUsuario: String,
    val empresa: String,
    val rubro: String,
    val concepto: String,
    val cuotaActual: Int,
    val totalCuotas: Int,
    val monto: Int,
    val fechaVencimiento: String,
    val estado: EstadoCompromiso,
    val recargo: Int,
    val codigoCredito: String,
    val motivoAnulacion: String?
) {

    fun aModelo(): Compromiso = Compromiso(
        folio = folio,
        empresa = empresa,
        rubro = rubro,
        concepto = concepto,
        cuotaActual = cuotaActual,
        totalCuotas = totalCuotas,
        monto = monto,
        fechaVencimiento = fechaVencimiento,
        estado = estado,
        recargo = recargo,
        codigoCredito = codigoCredito,
        motivoAnulacion = motivoAnulacion
    )

    companion object {
        fun desde(compromiso: Compromiso, rutUsuario: String) = CompromisoGuardadoEntity(
            folio = compromiso.folio,
            rutUsuario = rutUsuario,
            empresa = compromiso.empresa,
            rubro = compromiso.rubro,
            concepto = compromiso.concepto,
            cuotaActual = compromiso.cuotaActual,
            totalCuotas = compromiso.totalCuotas,
            monto = compromiso.monto,
            fechaVencimiento = compromiso.fechaVencimiento,
            estado = compromiso.estado,
            recargo = compromiso.recargo,
            codigoCredito = compromiso.codigoCredito,
            motivoAnulacion = compromiso.motivoAnulacion
        )
    }
}
