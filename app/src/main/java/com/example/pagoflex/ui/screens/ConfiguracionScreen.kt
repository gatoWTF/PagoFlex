package com.example.pagoflex.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.pagoflex.R
import com.example.pagoflex.model.PermisoApp
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.ui.components.AvisoError
import com.example.pagoflex.ui.components.SnackbarPagoFlex
import com.example.pagoflex.ui.theme.Dimens
import com.example.pagoflex.utils.Notificaciones
import com.example.pagoflex.viewmodel.ConfiguracionViewModel
import com.example.pagoflex.viewmodel.SesionViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfiguracionScreen(
    viewModel: ConfiguracionViewModel,
    sesion: SesionViewModel,
    alVolver: () -> Unit,
    alEditarPerfil: () -> Unit,
    alCambiarContrasena: () -> Unit,
    alCuentaEliminada: () -> Unit,
    textoAviso: () -> String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val rol = sesion.rol

    var camara by remember { mutableStateOf(tieneCamara(context)) }
    var notificaciones by remember { mutableStateOf(Notificaciones.tienePermiso(context)) }
    var confirmarEliminar by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        camara = tieneCamara(context)
        notificaciones = Notificaciones.tienePermiso(context)
        onPauseOrDispose { }
    }

    LaunchedEffect(sesion.idUsuario) {
        sesion.cargarFoto { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
    }

    LaunchedEffect(sesion.mensaje) {
        val texto = sesion.mensaje
        if (texto != null) {
            if (sesion.mensajeEsError) snackbarHostState.showSnackbar(AvisoError(texto))
            else snackbarHostState.showSnackbar(texto, duration = SnackbarDuration.Short)
            sesion.consumirMensaje()
        }
    }

    LaunchedEffect(sesion.cuentaEliminada) {
        if (sesion.cuentaEliminada) {
            Toast.makeText(context, "Tu cuenta fue eliminada", Toast.LENGTH_LONG).show()
            sesion.consumirCuentaEliminada()
            alCuentaEliminada()
        }
    }

    fun avisar(texto: String, esError: Boolean = false) {
        scope.launch {
            if (esError) snackbarHostState.showSnackbar(AvisoError(texto))
            else snackbarHostState.showSnackbar(texto)
        }
    }

    fun resultadoPermiso(permiso: String, nombre: String, concedido: Boolean) {
        when {
            concedido -> avisar("Permiso de $nombre activado")
            context.actividad()?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, permiso) } == true ->
                avisar("Permiso de $nombre denegado", esError = true)
            else -> {
                avisar("Android bloqueó el permiso de $nombre. Actívalo en sus ajustes", esError = true)
                abrirAjustesDeLaApp(context)
            }
        }
    }

    val pedirCamara = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        camara = concedido
        resultadoPermiso(Manifest.permission.CAMERA, "cámara", concedido)
    }

    val pedirNotificaciones = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        notificaciones = Notificaciones.tienePermiso(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            resultadoPermiso(Manifest.permission.POST_NOTIFICATIONS, "notificaciones", concedido)
        }
    }

    fun cambiarCamara(activar: Boolean) {
        if (activar) pedirCamara.launch(Manifest.permission.CAMERA)
        else abrirAjustesDeLaApp(context)
    }

    fun cambiarNotificaciones(activar: Boolean) {
        if (activar && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pedirNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            abrirAjustesDeNotificaciones(context)
        }
    }

    fun enviarAviso() {
        val texto = textoAviso()
        if (texto == null) {
            avisar("Todavía no se cargan tus compromisos. Intenta de nuevo", esError = true)
            return
        }
        Notificaciones.crearCanal(context)
        Notificaciones.mostrarAviso(context, "Aviso de vencimiento", texto)
        avisar("Aviso de vencimiento enviado")
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) { datos -> SnackbarPagoFlex(datos) } },
        topBar = {
            TopAppBar(
                title = { Text("Configuración") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimens.espacioPantalla)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.espacioChico)
        ) {
            TarjetaPerfil(sesion = sesion, camara = camara, alEditarPerfil = alEditarPerfil)

            Seccion("Apariencia") {
                FilaAjuste(
                    icono = R.drawable.ic_modo_oscuro,
                    titulo = "Tema oscuro",
                    detalle = "Se aplica a toda la app",
                    onClick = { viewModel.cambiarTemaOscuro(!viewModel.temaOscuro) }
                ) {
                    Switch(
                        checked = viewModel.temaOscuro,
                        onCheckedChange = viewModel::cambiarTemaOscuro
                    )
                }
            }

            Seccion("Permisos de la app") {
                FilaPermiso(
                    icono = R.drawable.ic_camara,
                    permiso = PermisoApp.CAMARA,
                    concedido = camara,
                    rol = rol,
                    alCambiar = ::cambiarCamara
                )
                HorizontalDivider()
                FilaPermiso(
                    icono = R.drawable.ic_avisos,
                    permiso = PermisoApp.NOTIFICACIONES,
                    concedido = notificaciones,
                    rol = rol,
                    alCambiar = ::cambiarNotificaciones
                )
            }
            Text(
                text = "Para quitar un permiso se abren los ajustes de Android.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Dimens.espacioMini)
            )

            if (rol == RolUsuario.USUARIO_FINAL) {
                val disponibles = viewModel.avisosDisponibles(notificaciones)
                Seccion("Avisos de vencimiento") {
                    FilaAjuste(
                        icono = R.drawable.ic_dias_aviso,
                        titulo = "Recibir avisos",
                        detalle = when {
                            !notificaciones -> "Activa el permiso de Notificaciones para usarlo"
                            viewModel.avisosActivos -> "Te avisamos lo que vence pronto"
                            else -> "No te enviaremos avisos"
                        },
                        onClick = if (notificaciones) {
                            { viewModel.cambiarAvisos(!viewModel.avisosActivos) }
                        } else null
                    ) {
                        Switch(
                            checked = disponibles,
                            onCheckedChange = viewModel::cambiarAvisos,
                            enabled = notificaciones
                        )
                    }
                    if (disponibles) {
                        HorizontalDivider()
                        Column(modifier = Modifier.padding(start = 52.dp, end = Dimens.espacioMedio, top = Dimens.espacioChico, bottom = Dimens.espacioChico)) {
                            Text(
                                text = "¿Con cuántos días de anticipación?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.espacioChico)) {
                                listOf(1, 3, 5).forEach { dias ->
                                    FilterChip(
                                        selected = viewModel.diasAviso == dias,
                                        onClick = { viewModel.cambiarDiasAviso(dias) },
                                        label = { Text(if (dias == 1) "1 día" else "$dias días") }
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                        FilaAjuste(
                            icono = R.drawable.ic_avisos,
                            titulo = "Enviarme el aviso ahora",
                            detalle = "Te mostramos lo que tienes por pagar",
                            onClick = ::enviarAviso
                        ) { Flecha() }
                    }
                }
            }

            Seccion("Seguridad") {
                FilaAjuste(
                    icono = R.drawable.ic_candado,
                    titulo = "Cambiar contraseña",
                    detalle = "Te pediremos tu contraseña actual",
                    onClick = alCambiarContrasena
                ) { Flecha() }
            }

            if (rol == RolUsuario.USUARIO_FINAL) {
                Seccion("Cuenta") {
                    FilaAjuste(
                        icono = R.drawable.ic_eliminar,
                        titulo = if (sesion.eliminandoCuenta) "Eliminando..." else "Eliminar mi cuenta",
                        detalle = "Solo si no tienes cuotas por pagar",
                        color = MaterialTheme.colorScheme.error,
                        onClick = { if (!sesion.eliminandoCuenta) confirmarEliminar = true }
                    )
                }
            }

            Seccion("Acerca de") {
                FilaAjuste(
                    icono = R.drawable.ic_info,
                    titulo = "PagoFlex 1.0",
                    detalle = "Sesión iniciada como " + (rol?.etiqueta ?: "invitado")
                )
            }
        }
    }

    if (confirmarEliminar) {
        DialogoEliminarCuenta(
            alConfirmar = {
                confirmarEliminar = false
                sesion.eliminarCuenta()
            },
            alCancelar = { confirmarEliminar = false }
        )
    }
}

@Composable
private fun TarjetaPerfil(sesion: SesionViewModel, camara: Boolean, alEditarPerfil: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.espacioMedio),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                val foto = sesion.fotoPerfil
                if (foto != null) {
                    Image(
                        bitmap = foto.asImageBitmap(),
                        contentDescription = "Foto de perfil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (sesion.iniciales.isNotEmpty()) {
                            Text(
                                text = sesion.iniciales,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_perfil),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (camara) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_camara),
                        contentDescription = if (camara) "Cámara permitida" else "Cámara sin permiso",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Spacer(Modifier.width(Dimens.espacioMedio))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sesion.nombre.ifBlank { "Sin nombre" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = sesion.correo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = sesion.rol?.etiqueta ?: "Sin rol",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        HorizontalDivider()
        FilaAjuste(
            icono = R.drawable.ic_editar,
            titulo = "Editar perfil",
            detalle = "Foto, nombre, correo y teléfono",
            onClick = alEditarPerfil
        ) { Flecha() }
    }
}

@Composable
private fun FilaPermiso(
    icono: Int,
    permiso: PermisoApp,
    concedido: Boolean,
    rol: RolUsuario?,
    alCambiar: (Boolean) -> Unit
) {
    FilaAjuste(
        icono = icono,
        titulo = permiso.titulo,
        detalle = permiso.detalle(concedido, rol),
        colorDetalle = if (concedido) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        onClick = { alCambiar(!concedido) }
    ) {
        Switch(checked = concedido, onCheckedChange = alCambiar)
    }
}

@Composable
private fun DialogoEliminarCuenta(alConfirmar: () -> Unit, alCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("¿Eliminar tu cuenta?") },
        text = {
            Text("No podrás volver a entrar con esta cuenta. Solo se puede eliminar si no tienes cuotas por pagar. Tus pagos ya hechos se conservan.")
        },
        confirmButton = {
            TextButton(onClick = alConfirmar) {
                Text("Eliminar", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } }
    )
}

@Composable
private fun Flecha() {
    Text(
        text = "›",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Text(
        text = titulo,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Dimens.espacioChico, start = Dimens.espacioMini)
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        content = contenido
    )
}

@Composable
private fun FilaAjuste(
    icono: Int,
    titulo: String,
    detalle: String,
    color: Color = MaterialTheme.colorScheme.primary,
    colorDetalle: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: (() -> Unit)? = null,
    accion: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(Dimens.espacioMedio),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icono),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(Dimens.espacioMedio))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyLarge,
                color = if (color == MaterialTheme.colorScheme.primary) MaterialTheme.colorScheme.onSurface else color
            )
            Text(
                text = detalle,
                style = MaterialTheme.typography.bodySmall,
                color = colorDetalle
            )
        }
        accion()
    }
}

private fun tieneCamara(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun Context.actividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.actividad()
    else -> null
}

private fun abrirAjustesDeLaApp(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    )
}

private fun abrirAjustesDeNotificaciones(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
    } else {
        abrirAjustesDeLaApp(context)
    }
}
