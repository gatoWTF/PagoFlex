package com.example.pagoflex.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pagoflex.R
import com.example.pagoflex.model.CompromisoEmpresa
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.model.FiltroEjecutivo
import com.example.pagoflex.model.MotivoAnulacion
import com.example.pagoflex.ui.components.AvisoCarga
import com.example.pagoflex.ui.components.AvisoError
import com.example.pagoflex.ui.components.BotonPrincipal
import com.example.pagoflex.ui.components.EtiquetaEstado
import com.example.pagoflex.ui.components.SnackbarPagoFlex
import com.example.pagoflex.ui.styles.EstilosCampo
import com.example.pagoflex.ui.theme.Dimens
import com.example.pagoflex.ui.theme.PagoFlexTheme
import com.example.pagoflex.utils.FormatoMoneda
import com.example.pagoflex.utils.Validaciones
import com.example.pagoflex.viewmodel.EjecutivoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeEjecutivoScreen(
    viewModel: EjecutivoViewModel,
    alRegistrar: () -> Unit,
    alAbrirPerfil: () -> Unit,
    alAbrirConfiguracion: () -> Unit,
    alCerrarSesion: () -> Unit,
    bienvenida: String? = null,
    alMostrarBienvenida: () -> Unit = {},
    modifier: Modifier = Modifier
) {

    var compromisoAAnular by remember { mutableStateOf<CompromisoEmpresa?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel.mensaje) {
        val texto = viewModel.mensaje
        if (texto != null) {
            if (viewModel.mensajeEsError) snackbarHostState.showSnackbar(AvisoError(texto))
            else snackbarHostState.showSnackbar(texto, duration = SnackbarDuration.Long)
            viewModel.consumirMensaje()
        }
    }
    LaunchedEffect(bienvenida) {
        if (bienvenida != null) {
            snackbarHostState.showSnackbar(bienvenida)
            alMostrarBienvenida()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) { datos -> SnackbarPagoFlex(datos) } },
        topBar = {
            TopAppBar(
                title = { Text(viewModel.empresa) },
                actions = {
                    IconButton(onClick = alAbrirPerfil) {
                        Icon(
                            painter = painterResource(R.drawable.ic_perfil),
                            contentDescription = "Mi perfil"
                        )
                    }
                    IconButton(onClick = alAbrirConfiguracion) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ajustes),
                            contentDescription = "Configuración"
                        )
                    }
                    IconButton(onClick = alCerrarSesion) {
                        Icon(
                            painter = painterResource(R.drawable.ic_cerrar_sesion),
                            contentDescription = "Cerrar sesión"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(Dimens.espacioPantalla),
            verticalArrangement = Arrangement.spacedBy(Dimens.espacioChico)
        ) {
            item {
                if (viewModel.estado.hayDatos) {
                    TarjetaCobranza(
                        tasa = viewModel.tasaCobranza,
                        recaudado = viewModel.totalRecaudado,
                        porCobrar = viewModel.totalPorCobrar
                    )
                } else {
                    AvisoCarga(estado = viewModel.estado, alReintentar = viewModel::reintentar)
                }
            }
            item {
                BotonPrincipal(
                    texto = "Registrar compromiso",
                    onClick = alRegistrar,
                    icono = R.drawable.ic_ingresar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Dimens.espacioChico)
                )
            }
            item {
                Text(
                    text = "Compromisos de la empresa",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            item {
                BuscadorCliente(
                    texto = viewModel.busquedaCliente,
                    alCambiar = viewModel::cambiarBusquedaCliente,
                    alLimpiar = viewModel::limpiarBusquedaCliente
                )
            }
            item {
                FiltroChips(filtro = viewModel.filtro, alCambiar = viewModel::cambiarFiltro)
            }

            val visibles = viewModel.compromisosVisibles
            val buscando = viewModel.busquedaCliente.isNotBlank()

            if (buscando && visibles.isNotEmpty()) {
                item {
                    Text(
                        text = resumenBusqueda(visibles.size, viewModel.clientesVisibles),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (visibles.isEmpty() && viewModel.estado.hayDatos) {
                item {
                    Text(
                        text = if (buscando) "No hay compromisos de ese cliente en esta categoría."
                        else "No hay compromisos en esta categoría.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(visibles, key = { it.folio }) { compromiso ->
                FilaCompromisoEmpresa(
                    compromiso = compromiso,
                    alAnular = { compromisoAAnular = compromiso },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    val porAnular = compromisoAAnular
    if (porAnular != null) {
        DialogoAnulacion(
            compromiso = porAnular,
            alConfirmar = { motivo, comentario ->
                viewModel.anular(porAnular.folio, motivo, comentario)
                compromisoAAnular = null
            },
            alCancelar = { compromisoAAnular = null }
        )
    }
}

@Composable
private fun DialogoAnulacion(
    compromiso: CompromisoEmpresa,
    alConfirmar: (MotivoAnulacion, String) -> Unit,
    alCancelar: () -> Unit
) {
    var motivo by remember { mutableStateOf<MotivoAnulacion?>(null) }
    var comentario by remember { mutableStateOf("") }
    var intentoAnular by remember { mutableStateOf(false) }

    val error = when {
        !intentoAnular -> null
        motivo == null -> "Elige el motivo de la anulación"
        !Validaciones.motivoAnulacionValido(motivo, comentario) -> "Si el motivo es Otro, escribe un comentario"
        else -> null
    }

    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Anular compromiso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.espacioMini)) {
                Text("\"" + compromiso.concepto + "\" de " + compromiso.deudor + ", cuota " + compromiso.cuota + ". Esta acción no se puede deshacer.")
                Text("Motivo", style = MaterialTheme.typography.titleSmall)
                MotivoAnulacion.entries.forEach { opcion ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = motivo == opcion,
                                onClick = { motivo = opcion },
                                role = Role.RadioButton
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = motivo == opcion, onClick = null)
                        Text(opcion.etiqueta, modifier = Modifier.padding(start = Dimens.espacioChico))
                    }
                }
                OutlinedTextField(
                    value = comentario,
                    onValueChange = { comentario = it },
                    label = {
                        Text(if (motivo == MotivoAnulacion.OTRO) "Comentario (obligatorio)" else "Comentario (opcional)")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                intentoAnular = true
                val elegido = motivo
                if (elegido != null && Validaciones.motivoAnulacionValido(elegido, comentario)) {
                    alConfirmar(elegido, comentario)
                }
            }) { Text("Anular") }
        },
        dismissButton = {
            TextButton(onClick = alCancelar) { Text("Cancelar") }
        }
    )
}

@Composable
private fun BuscadorCliente(texto: String, alCambiar: (String) -> Unit, alLimpiar: () -> Unit) {
    OutlinedTextField(
        value = texto,
        onValueChange = alCambiar,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Buscar cliente por nombre o RUT") },
        leadingIcon = {
            Icon(painter = painterResource(R.drawable.ic_buscar), contentDescription = null)
        },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                TextButton(onClick = alLimpiar) { Text("Limpiar") }
            }
        },
        singleLine = true,
        shape = EstilosCampo.forma,
        colors = EstilosCampo.colores()
    )
}

private fun resumenBusqueda(compromisos: Int, clientes: Int): String {
    val textoCompromisos = if (compromisos == 1) "1 compromiso" else "$compromisos compromisos"
    val textoClientes = if (clientes == 1) "1 cliente" else "$clientes clientes"
    return "$textoCompromisos de $textoClientes"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiltroChips(filtro: FiltroEjecutivo, alCambiar: (FiltroEjecutivo) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.espacioChico)) {
        FiltroEjecutivo.entries.forEach { opcion ->
            FilterChip(
                selected = filtro == opcion,
                onClick = { alCambiar(opcion) },
                label = { Text(opcion.etiqueta) }
            )
        }
    }
}

@Composable
private fun TarjetaCobranza(tasa: Int, recaudado: Int, porCobrar: Int) {

    var objetivo by remember { mutableStateOf(0) }
    LaunchedEffect(tasa) { objetivo = tasa }
    val tasaAnimada by animateIntAsState(
        targetValue = objetivo,
        animationSpec = tween(durationMillis = 900),
        label = "tasa"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radioTarjeta),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Column(modifier = Modifier.padding(Dimens.espacioGrande)) {
            Text(text = "Tasa de cobranza", style = MaterialTheme.typography.bodyMedium)
            Text(text = "$tasaAnimada%", style = MaterialTheme.typography.headlineLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.espacioChico),
                horizontalArrangement = Arrangement.spacedBy(Dimens.espacioGrande)
            ) {
                Column {
                    Text(text = "Recaudado", style = MaterialTheme.typography.labelMedium)
                    Text(text = FormatoMoneda.clp(recaudado), style = MaterialTheme.typography.titleSmall)
                }
                Column {
                    Text(text = "Por cobrar", style = MaterialTheme.typography.labelMedium)
                    Text(text = FormatoMoneda.clp(porCobrar), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun FilaCompromisoEmpresa(
    compromiso: CompromisoEmpresa,
    alAnular: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radioTarjeta),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimens.elevacionTarjeta)
    ) {
        Column(modifier = Modifier.padding(Dimens.espacioMedio)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = compromiso.concepto,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = compromiso.deudor + " · " + compromiso.rutDeudor,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Cuota " + compromiso.cuota + " · vence " + compromiso.fechaVencimiento,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    compromiso.motivoAnulacion?.let { motivo ->
                        Text(
                            text = "Motivo: $motivo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = FormatoMoneda.clp(compromiso.monto + compromiso.recargo),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.espacioMini),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EtiquetaEstado(estado = compromiso.estado)
                if (compromiso.sePuedeAnular) {
                    TextButton(onClick = alAnular) { Text("Anular") }
                }
            }
        }
    }
}
