package com.example.pagoflex.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.pagoflex.R
import com.example.pagoflex.ui.components.BotonPrincipal
import com.example.pagoflex.ui.components.CampoContrasena
import com.example.pagoflex.ui.components.CampoTexto
import com.example.pagoflex.ui.components.NotaInfo
import com.example.pagoflex.ui.theme.Dimens
import com.example.pagoflex.utils.Notificaciones
import com.example.pagoflex.viewmodel.RecuperarContrasenaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecuperarContrasenaScreen(
    viewModel: RecuperarContrasenaViewModel,
    alVolver: () -> Unit,
    alTerminar: () -> Unit
) {
    val context = LocalContext.current
    var codigoEnDialogo by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel.correoSimulado) {
        val codigo = viewModel.correoSimulado ?: return@LaunchedEffect
        if (Notificaciones.tienePermiso(context)) {
            Notificaciones.crearCanal(context)
            Notificaciones.mostrarAviso(
                context,
                "Código para recuperar tu contraseña",
                "Tu código PagoFlex es $codigo. Vence en ${viewModel.minutosDeVigencia} minutos."
            )
        } else {
            codigoEnDialogo = codigo
        }
        viewModel.consumirCorreoSimulado()
    }

    LaunchedEffect(viewModel.terminado) {
        if (viewModel.terminado) {
            Toast.makeText(context, "Contraseña actualizada. Ya puedes iniciar sesión", Toast.LENGTH_LONG).show()
            alTerminar()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recuperar contraseña") },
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
            if (!viewModel.codigoEnviado) {
                Text(
                    text = "Ingresa el correo de tu cuenta y te enviaremos un código para crear una contraseña nueva.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                CampoTexto(
                    valor = viewModel.correo,
                    onValorCambia = viewModel::cambiarCorreo,
                    etiqueta = "Correo electrónico",
                    icono = R.drawable.ic_correo,
                    error = viewModel.errorCorreo,
                    tipoTeclado = KeyboardType.Email
                )
                ErrorGeneral(viewModel.errorGeneral)
                BotonPrincipal(
                    texto = "Enviar código",
                    onClick = viewModel::pedirCodigo,
                    cargando = viewModel.cargando,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                NotaInfo(
                    texto = "Si ${viewModel.correo.trim()} está registrado, te enviamos un código que vence en " +
                        "${viewModel.minutosDeVigencia} minutos. El envío por correo está simulado: el código llega como notificación."
                )
                CampoTexto(
                    valor = viewModel.codigo,
                    onValorCambia = viewModel::cambiarCodigo,
                    etiqueta = "Código de 6 dígitos",
                    icono = R.drawable.ic_candado,
                    error = viewModel.errorCodigo,
                    tipoTeclado = KeyboardType.Number
                )
                CampoContrasena(
                    valor = viewModel.nueva,
                    onValorCambia = viewModel::cambiarNueva,
                    etiqueta = "Nueva contraseña",
                    visible = viewModel.nuevaVisible,
                    onAlternarVisible = viewModel::alternarNuevaVisible,
                    error = viewModel.errorNueva
                )
                CampoContrasena(
                    valor = viewModel.confirmar,
                    onValorCambia = viewModel::cambiarConfirmar,
                    etiqueta = "Repite la nueva contraseña",
                    visible = viewModel.confirmarVisible,
                    onAlternarVisible = viewModel::alternarConfirmarVisible,
                    error = viewModel.errorConfirmar
                )
                ErrorGeneral(viewModel.errorGeneral)
                BotonPrincipal(
                    texto = "Cambiar contraseña",
                    onClick = viewModel::cambiarContrasena,
                    cargando = viewModel.cargando,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = viewModel::pedirCodigo, modifier = Modifier.fillMaxWidth()) {
                    Text("Enviar otro código")
                }
                TextButton(onClick = viewModel::usarOtroCorreo, modifier = Modifier.fillMaxWidth()) {
                    Text("Usar otro correo")
                }
            }
        }
    }

    val codigo = codigoEnDialogo
    if (codigo != null) {
        AlertDialog(
            onDismissRequest = { codigoEnDialogo = null },
            title = { Text("Correo simulado") },
            text = {
                Text(
                    "Tu código PagoFlex es $codigo. Vence en ${viewModel.minutosDeVigencia} minutos.\n\n" +
                        "Se muestra aquí porque las notificaciones están desactivadas."
                )
            },
            confirmButton = {
                TextButton(onClick = { codigoEnDialogo = null }) { Text("Entendido") }
            }
        )
    }
}

@Composable
private fun ErrorGeneral(texto: String?) {
    if (texto != null) {
        Text(
            text = texto,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}
