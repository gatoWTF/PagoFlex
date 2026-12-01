package com.example.pagoflex.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.pagoflex.R
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.ui.components.AvisoError
import com.example.pagoflex.ui.components.BotonPrincipal
import com.example.pagoflex.ui.components.BotonSecundario
import com.example.pagoflex.ui.components.CampoTexto
import com.example.pagoflex.ui.components.SnackbarPagoFlex
import com.example.pagoflex.ui.styles.EstilosBoton
import com.example.pagoflex.ui.styles.estiloAltoBoton
import com.example.pagoflex.ui.theme.Dimens
import com.example.pagoflex.utils.FotoPerfil
import com.example.pagoflex.viewmodel.SesionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    sesion: SesionViewModel,
    alVolver: () -> Unit,
    alCambiarContrasena: () -> Unit = {},
    alEditarPerfil: () -> Unit = {},
    alCuentaEliminada: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(sesion.mensaje) {
        val texto = sesion.mensaje
        if (texto != null) {
            if (sesion.mensajeEsError) snackbarHostState.showSnackbar(AvisoError(texto))
            else snackbarHostState.showSnackbar(texto, duration = SnackbarDuration.Short)
            sesion.consumirMensaje()
        }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmarEliminar by remember { mutableStateOf(false) }

    LaunchedEffect(sesion.cuentaEliminada) {
        if (sesion.cuentaEliminada) {
            Toast.makeText(context, "Tu cuenta fue eliminada", Toast.LENGTH_LONG).show()
            sesion.consumirCuentaEliminada()
            alCuentaEliminada()
        }
    }

    LaunchedEffect(sesion.idUsuario) {
        sesion.cargarFoto { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
    }

    fun usarFoto(uri: Uri) {
        scope.launch {
            val foto = withContext(Dispatchers.IO) { FotoPerfil.leer(context, uri) }
            if (foto == null) {
                snackbarHostState.showSnackbar(AvisoError("No se pudo abrir la imagen"))
                return@launch
            }
            val jpg = withContext(Dispatchers.Default) { FotoPerfil.comoJpg(foto) }
            sesion.subirFoto(foto, jpg)
        }
    }

    val uriCamara = remember { FotoPerfil.crearUriParaCamara(context) }
    val camaraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { tomada ->
        if (tomada) usarFoto(uriCamara)
    }

    val galeriaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) usarFoto(uri)
    }

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            camaraLauncher.launch(uriCamara)
        } else {
            scope.launch { snackbarHostState.showSnackbar(AvisoError("Permiso de cámara denegado")) }
        }
    }

    fun tomarFoto() {
        val concedido = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (concedido) camaraLauncher.launch(uriCamara)
        else permisoLauncher.launch(Manifest.permission.CAMERA)
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) { datos -> SnackbarPagoFlex(datos) } },
        topBar = {
            TopAppBar(
                title = { Text("Mi perfil") },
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
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.espacioPantalla),
            verticalArrangement = Arrangement.spacedBy(Dimens.espacioMedio)
        ) {

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val foto = sesion.fotoPerfil
                if (foto != null) {
                    Image(
                        bitmap = foto.asImageBitmap(),
                        contentDescription = "Foto de perfil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_perfil),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            BotonSecundario(
                texto = "Tomar foto",
                onClick = { if (!sesion.subiendoFoto) tomarFoto() },
                modifier = Modifier.fillMaxWidth()
            )
            BotonSecundario(
                texto = "Elegir de galería",
                onClick = {
                    if (!sesion.subiendoFoto) {
                        galeriaLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (sesion.subiendoFoto) {
                Text(
                    text = "Subiendo la foto al servidor...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.radioTarjeta),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.espacioGrande),
                    verticalArrangement = Arrangement.spacedBy(Dimens.espacioChico)
                ) {
                    Text(
                        text = "Datos de tu cuenta",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Puedes editar tu nombre y tu correo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.size(Dimens.espacioMini))
                    FilaDato("Rol", sesion.rol?.etiqueta ?: "Sin rol")
                    FilaDato("Nombre", sesion.nombre.ifBlank { "Sin registrar" })
                    FilaDato("RUT", sesion.rut.ifBlank { "Sin registrar" })
                    FilaDato("Correo", sesion.correo.ifBlank { "Sin registrar" })
                }


                    BotonSecundario(
                        texto = "Editar mis datos",
                        onClick = alEditarPerfil,
                        modifier = Modifier.fillMaxWidth()
                    )


                BotonSecundario(
                    texto = "Cambiar contraseña",
                    onClick = alCambiarContrasena,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = "Datos de contacto",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Opcionales. Puedes dejar un correo de emergencia y un teléfono.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CampoTexto(
                valor = sesion.correoSecundario,
                onValorCambia = sesion::cambiarCorreoSecundario,
                etiqueta = "Correo secundario (emergencia)",
                icono = R.drawable.ic_correo,
                error = sesion.errorCorreoSecundario,
                tipoTeclado = KeyboardType.Email
            )

            CampoTexto(
                valor = sesion.telefono,
                onValorCambia = sesion::cambiarTelefono,
                etiqueta = "Teléfono",
                icono = R.drawable.ic_telefono,
                error = sesion.errorTelefono,
                tipoTeclado = KeyboardType.Phone
            )

            Spacer(Modifier.size(Dimens.espacioMini))
            BotonPrincipal(
                texto = "Guardar cambios",
                onClick = sesion::guardarContacto,
                cargando = sesion.guardandoContacto,
                modifier = Modifier.fillMaxWidth()
            )

            if (sesion.rol == RolUsuario.USUARIO_FINAL) {
                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.espacioChico))
                Button(
                    onClick = { confirmarEliminar = true },
                    enabled = !sesion.eliminandoCuenta,
                    modifier = Modifier.fillMaxWidth().estiloAltoBoton(),
                    shape = EstilosBoton.forma,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(if (sesion.eliminandoCuenta) "Eliminando..." else "Eliminar mi cuenta")
                }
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
private fun FilaDato(etiqueta: String, valor: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.size(Dimens.espacioMini))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
