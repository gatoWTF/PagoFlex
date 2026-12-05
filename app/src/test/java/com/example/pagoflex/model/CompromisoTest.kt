package com.example.pagoflex.model

import com.example.pagoflex.utils.FormatoMoneda
import com.example.pagoflex.utils.Validaciones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompromisoTest {

    private val cuota = Compromiso(
        folio = "CP-1",
        empresa = "Crédito Andino",
        rubro = "Crédito de consumo",
        concepto = "Crédito de consumo",
        cuotaActual = 10,
        totalCuotas = 12,
        monto = 86400,
        fechaVencimiento = "25-12-2026",
        estado = EstadoCompromiso.VENCIDO,
        recargo = 2000
    )

    @Test
    fun saldoDelCredito_sumaLasCuotasQueFaltanYElRecargo() {
        assertEquals("10 de 12", cuota.cuota)
        assertEquals(3, cuota.cuotasPorPagar)
        assertEquals(261200, cuota.saldoCredito)
        assertEquals(88400, cuota.totalAPagar)
        assertFalse(cuota.esUltimaCuota)
    }

    @Test
    fun sePuedePagar_soloPendienteOVencido() {
        assertTrue(cuota.sePuedePagar)
        assertTrue(cuota.copy(estado = EstadoCompromiso.PENDIENTE).sePuedePagar)
        assertFalse(cuota.copy(estado = EstadoCompromiso.EN_REVISION).sePuedePagar)
        assertFalse(cuota.copy(estado = EstadoCompromiso.PAGADO).sePuedePagar)
    }

    @Test
    fun sePuedeAnular_nuncaUnoPagadoOAnulado() {
        val permitidos = EstadoCompromiso.entries.filter { estado ->
            CompromisoEmpresa("CP-1", "Camila", "1-9", "Crédito", 1, 12, 1000, "25-12-2026", estado).sePuedeAnular
        }

        assertEquals(
            listOf(EstadoCompromiso.PENDIENTE, EstadoCompromiso.VENCIDO, EstadoCompromiso.EN_REVISION),
            permitidos
        )
    }

    @Test
    fun montoEnPesos_usaPuntosDeMiles() {
        assertEquals("$1.250.000", FormatoMoneda.clp(1250000))
    }

    @Test
    fun cuotas_respetanElMaximoYLaCantidad() {
        assertTrue(Validaciones.cantidadCuotasValida("120"))
        assertFalse(Validaciones.cantidadCuotasValida("121"))
        assertTrue(Validaciones.cuotaInicialValida("12", "12"))
        assertFalse(Validaciones.cuotaInicialValida("13", "12"))
        assertFalse(Validaciones.cuotaInicialValida("1", "cero"))
    }

    @Test
    fun motivoOtro_exigeComentario() {
        assertFalse(Validaciones.motivoAnulacionValido(null, "algo"))
        assertFalse(Validaciones.motivoAnulacionValido(MotivoAnulacion.OTRO, " "))
        assertTrue(Validaciones.motivoAnulacionValido(MotivoAnulacion.OTRO, "Cobro duplicado"))
        assertTrue(Validaciones.motivoAnulacionValido(MotivoAnulacion.REPACTACION, ""))
    }
}
