package com.example.pagoflex.ui.screens

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pagoflex.R
import com.example.pagoflex.ui.components.AvisoError
import com.example.pagoflex.ui.components.BotonSecundario
import com.example.pagoflex.model.EstadoCompromiso
import com.example.pagoflex.ui.components.FilaCompromiso
import com.example.pagoflex.ui.components.NotaInfo
import com.example.pagoflex.ui.components.SnackbarPagoFlex
import com.example.pagoflex.ui.theme.Dimens
import com.example.pagoflex.ui.theme.PagoFlexTheme
import com.example.pagoflex.utils.FormatoMoneda
import com.example.pagoflex.utils.Notificaciones
import com.example.pagoflex.viewmodel.CompromisosViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    viewModel: CompromisosViewModel,
    alAbrirDetalle: (String) -> Unit,
    alAbrirPerfil: () -> Unit,
    alAbrirHistorial: () -> Unit,
    alAbrirConfiguracion: () -> Unit,
    alCerrarSesion: () -> Unit,
    bienvenida: String? = null,
    alMostrarBienvenida: () -> Unit = {},
    avisosActivos: Boolean = true,
    modifier: Modifier = Modifier
) {

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel.mensaje) {
        val texto = viewModel.mensaje
        if (texto != null) {
            if (viewModel.mensajeEsError) snackbarHostState.showSnackbar(AvisoError(texto))
            else snackbarHostState.showSnackbar(texto, duration = SnackbarDuration.Long)
            viewModel.consumirMensaje()
        }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mostrarDialogoPermiso by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(bienvenida) {
        if (bienvenida != null) {
            if (!Notificaciones.tienePermiso(context)) mostrarDialogoPermiso = true
            snackbarHostState.showSnackbar(bienvenida)
            alMostrarBienvenida()
        }
    }

    LaunchedEffect(Unit) { Notificaciones.crearCanal(context) }

    fun postearAviso() {
        val total = FormatoMoneda.clp(viewModel.totalPorPagar)
        val texto = when {
            viewModel.cantidadVencidos > 0 ->
                "Tienes ${viewModel.cantidadVencidos} pagos vencidos. Total por pagar: $total"
            viewModel.proximoVencimiento != null ->
                "Tu próximo pago vence el ${viewModel.proximoVencimiento}. Total por pagar: $total"
            else -> "No tienes pagos pendientes."
        }

        Notificaciones.mostrarAviso(context, "Aviso de vencimiento", texto)
        scope.launch { snackbarHostState.showSnackbar("Aviso de vencimiento enviado") }
    }

    val permisoNotif = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        scope.launch {
            if (concedido) snackbarHostState.showSnackbar("Notificaciones activadas")
            else snackbarHostState.showSnackbar(AvisoError("No recibirás avisos de vencimiento"))
        }
    }

    fun avisarVencimiento() {
        if (!viewModel.resumenDisponible) {
            scope.launch {
                snackbarHostState.showSnackbar(AvisoError("Todavía no se cargan tus compromisos. Intenta de nuevo"))
            }
            return
        }
        if (!avisosActivos) {
            scope.launch {
                snackbarHostState.showSnackbar(AvisoError("Tienes los avisos desactivados. Actívalos en Configuración"))
            }
            return
        }
        if (Notificaciones.tienePermiso(context)) {
            postearAviso()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(AvisoError("Notificaciones desactivadas: se te preguntará al iniciar sesión"))
            }
        }
    }

    if (mostrarDialogoPermiso) {
        DialogoPermisoNotificaciones(
            alActivar = {
                mostrarDialogoPermiso = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permisoNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            alRechazar = { mostrarDialogoPermiso = false }
        )
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) { datos -> SnackbarPagoFlex(datos) } },
        topBar = {
            TopAppBar(
                title = { Text("PagoFlex") },
                actions = {
                    IconButton(onClick = { avisarVencimiento() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_avisos),
                            contentDescription = "Avisarme el vencimiento"
                        )
                    }
                    IconButton(onClick = alAbrirPerfil) {
                        Icon(
                            painter = painterResource(R.drawable.ic_perfil),
                            contentDescription = "Mi perfil"
                        )
                    }
                    IconButton(onClick = alAbrirHistorial) {
                        Icon(
                            painter = painterResource(R.drawable.ic_historial),
                            contentDescription = "Historial de pagos"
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
                ResumenSituacion(
                    total = viewModel.totalPorPagar,
                    avisoSinDatos = when {
                        viewModel.resumenDisponible -> null
                        viewModel.cargando -> "Cargando…"
                        else -> "No disponible"
                    },
                    proximoVencimiento = viewModel.proximoVencimiento,
                    vencidos = viewModel.cantidadVencidos
                )
            }
            item {
                Text(
                    text = "Tus compromisos",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = Dimens.espacioChico)
                )
            }
            val porMostrar = viewModel.compromisos
                .filter { it.estado != EstadoCompromiso.PAGADO }
                .sortedBy { it.estado.prioridadLista }
            if (porMostrar.isEmpty()) {
                item {
                    when {
                        viewModel.cargando -> CargandoCompromisos()
                        viewModel.errorCarga -> ErrorCargaCompromisos(alReintentar = viewModel::reintentar)
                        else -> NotaInfo(texto = "No tienes compromisos por pagar. Cuando una empresa registre una cuota a tu nombre, aparecerá aquí.")
                    }
                }
            }
            items(porMostrar, key = { it.folio }) { compromiso ->
                FilaCompromiso(
                    compromiso = compromiso,
                    onClick = { alAbrirDetalle(compromiso.folio) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun CargandoCompromisos() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.espacioGrande),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(Dimens.espacioChico))
        Text(
            text = "Cargando tus compromisos…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorCargaCompromisos(alReintentar: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.espacioChico)) {
        NotaInfo(texto = "No se pudieron cargar tus compromisos. Revisa tu conexión e intenta de nuevo.")
        BotonSecundario(
            texto = "Reintentar",
            onClick = alReintentar,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DialogoPermisoNotificaciones(alActivar: () -> Unit, alRechazar: () -> Unit) {
    AlertDialog(
        onDismissRequest = alRechazar,
        icon = { Icon(painter = painterResource(R.drawable.ic_avisos), contentDescription = null) },
        title = { Text("Avisos de vencimiento") },
        text = {
            Text("PagoFlex puede avisarte cuando se acerque la fecha de pago de tus compromisos. ¿Quieres activar las notificaciones?")
        },
        confirmButton = { TextButton(onClick = alActivar) { Text("Activar") } },
        dismissButton = { TextButton(onClick = alRechazar) { Text("Ahora no") } }
    )
}

@Composable
private fun ResumenSituacion(
    total: Int,
    avisoSinDatos: String?,
    proximoVencimiento: String?,
    vencidos: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.radioTarjeta),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Column(modifier = Modifier.padding(Dimens.espacioGrande)) {
            Text(text = "Total por pagar", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = avisoSinDatos ?: FormatoMoneda.clp(total),
                style = MaterialTheme.typography.headlineMedium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.espacioMedio),
                horizontalArrangement = Arrangement.spacedBy(Dimens.espacioGrande)
            ) {
                Column {
                    Text(text = "Próximo vencimiento", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = when {
                            avisoSinDatos != null -> avisoSinDatos
                            proximoVencimiento != null -> proximoVencimiento
                            vencidos > 0 -> "Paga tus vencidos"
                            else -> "Sin pagos pendientes"
                        },
                        style =  MaterialTheme.typography.titleSmall
                    )
                }
                Column {
                    Text(text = "Vencidos", style = MaterialTheme.typography.labelMedium)
                    Text(text = if (avisoSinDatos == null) vencidos.toString() else "—", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}
