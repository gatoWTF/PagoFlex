package com.example.pagoflex.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagoflex.R
import com.example.pagoflex.model.Compromiso
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.ui.components.AvisoError
import com.example.pagoflex.ui.components.BotonPrincipal
import com.example.pagoflex.ui.components.BotonSecundario
import com.example.pagoflex.ui.components.EtiquetaEstado
import com.example.pagoflex.ui.components.NotaInfo
import com.example.pagoflex.ui.components.SnackbarPagoFlex
import com.example.pagoflex.ui.theme.Dimens
import com.example.pagoflex.ui.theme.PagoFlexTheme
import com.example.pagoflex.utils.FormatoFecha
import com.example.pagoflex.utils.FormatoMoneda

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleCompromisoScreen(
    compromiso: Compromiso?,
    alVolver: () -> Unit,
    alPagar: (String) -> Unit,
    alReportar: (String) -> Unit,
    modifier: Modifier = Modifier,
    respuestaSoporte: String? = null,
    pagando: Boolean = false,
    errorPago: String? = null,
    alVerErrorPago: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmarPago by remember { mutableStateOf(false) }
    LaunchedEffect(errorPago) {
        errorPago?.let { texto ->
            snackbarHostState.showSnackbar(AvisoError(texto))
            alVerErrorPago()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) { datos -> SnackbarPagoFlex(datos) } },
        topBar = {
            TopAppBar(
                title = { Text("Detalle del pago") },
                navigationIcon = {
                    IconButton(onClick = alVolver) {
                        Icon(
                            painter = painterResource(R.drawable.ic_volver),
                            contentDescription = "Volver"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        if (compromiso == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("No se encontro el compromiso.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimens.espacioPantalla),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.espacioChico)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_otro),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(Dimens.tamanoIconoCategoria)
                )
            }
            Text(
                text = compromiso.concepto,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = compromiso.empresa,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            EtiquetaEstado(estado = compromiso.estado)

            Spacer(Modifier.size(Dimens.espacioChico))

            FilaDato("Monto", FormatoMoneda.clp(compromiso.monto))
            if (compromiso.recargo > 0) {
                FilaDato("Recargo por atraso", FormatoMoneda.clp(compromiso.recargo))
            }
            val etiquetaTotal = when (compromiso.estado) {
                EstadoCompromiso.PAGADO -> "Total pagado"
                EstadoCompromiso.ANULADO -> "Monto anulado"
                else -> "Total a pagar"
            }
            FilaDato(etiquetaTotal, FormatoMoneda.clp(compromiso.totalAPagar))
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.espacioChico))
            FilaDato("Vence", FormatoFecha.paraMostrar(compromiso.fechaVencimiento))
            FilaDato("Cuota", compromiso.cuota)
            if (compromiso.estaPorPagar) {
                FilaDato("Cuotas por pagar", compromiso.cuotasPorPagar.toString())
                FilaDato("Saldo del crédito", FormatoMoneda.clp(compromiso.saldoCredito))
            }
            compromiso.motivoAnulacion?.let { FilaDato("Motivo de anulación", it) }
            FilaDato("Folio", compromiso.folio)

            if (compromiso.estado == EstadoCompromiso.EN_REVISION) {
                NotaInfo(
                    texto = "Esta cuota está en revisión por un reporte. Podrás pagarla cuando soporte lo resuelva.",
                    modifier = Modifier.padding(top = Dimens.espacioChico)
                )
            }
            respuestaSoporte?.let { respuesta ->
                NotaInfo(
                    texto = "Respuesta de soporte: $respuesta",
                    modifier = Modifier.padding(top = Dimens.espacioChico)
                )
            }

            Spacer(Modifier.weight(1f))

            if (compromiso.sePuedePagar) {
                BotonPrincipal(
                    texto = if (pagando) "Procesando…" else "Pagar " + FormatoMoneda.clp(compromiso.totalAPagar),
                    onClick = { if (!pagando) confirmarPago = true },
                    cargando = pagando,
                    icono = R.drawable.ic_pagar,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!pagando) {
                    Spacer(Modifier.size(Dimens.espacioMini))
                    BotonSecundario(
                        texto = "Reportar un problema",
                        onClick = { alReportar(compromiso.folio) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (confirmarPago && compromiso != null) {
        DialogoConfirmarPago(
            compromiso = compromiso,
            alConfirmar = {
                confirmarPago = false
                alPagar(compromiso.folio)
            },
            alCancelar = { confirmarPago = false }
        )
    }
}

@Composable
private fun DialogoConfirmarPago(
    compromiso: Compromiso,
    alConfirmar: () -> Unit,
    alCancelar: () -> Unit
) {
    val detalle = "\"" + compromiso.concepto + "\" de " + compromiso.empresa + ", cuota " + compromiso.cuota + "."
    val recargo = if (compromiso.recargo > 0) " Incluye " + FormatoMoneda.clp(compromiso.recargo) + " de recargo." else ""
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("¿Pagar " + FormatoMoneda.clp(compromiso.totalAPagar) + "?") },
        text = { Text(detalle + recargo) },
        confirmButton = {
            TextButton(onClick = alConfirmar) { Text("Pagar") }
        },
        dismissButton = {
            TextButton(onClick = alCancelar) { Text("Cancelar") }
        }
    )
}

@Composable
private fun FilaDato(etiqueta: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Preview(showBackground = true, name = "Claro")
@Preview(showBackground = true, name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetalleCompromisoScreenPreview() {
    PagoFlexTheme {
        DetalleCompromisoScreen(
            compromiso = Compromiso(
                folio = "CP-2026-0102",
                empresa = "Club Los Halcones",
                rubro = "Club deportivo",
                concepto = "Cuota social octubre",
                cuotaActual = 10,
                totalCuotas = 12,
                monto = 15000,
                fechaVencimiento = "05-10-2026",
                estado = EstadoCompromiso.VENCIDO,
                recargo = 2000
            ),
            alVolver = {},
            alPagar = {},
            alReportar = {}
        )
    }
}
