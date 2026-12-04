package com.example.pagoflex.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.pagoflex.R
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.ui.theme.Dimens
import com.example.pagoflex.viewmodel.ConfiguracionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfiguracionScreen(
    viewModel: ConfiguracionViewModel,
    rol: RolUsuario?,
    alVolver: () -> Unit,
    alCambiarContrasena: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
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

            if (rol == RolUsuario.USUARIO_FINAL) {
                Seccion("Avisos de vencimiento") {
                    FilaAjuste(
                        icono = R.drawable.ic_avisos,
                        titulo = "Recibir avisos",
                        detalle = "La campana de Inicio te avisa lo que vence pronto",
                        onClick = { viewModel.cambiarAvisos(!viewModel.avisosActivos) }
                    ) {
                        Switch(
                            checked = viewModel.avisosActivos,
                            onCheckedChange = viewModel::cambiarAvisos
                        )
                    }
                    if (viewModel.avisosActivos) {
                        HorizontalDivider()
                        Column(modifier = Modifier.padding(Dimens.espacioMedio)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_dias_aviso),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(Dimens.espacioMedio))
                                Text(
                                    text = "¿Con cuántos días de anticipación?",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.padding(start = 40.dp),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.espacioChico)
                            ) {
                                listOf(1, 3, 5).forEach { dias ->
                                    FilterChip(
                                        selected = viewModel.diasAviso == dias,
                                        onClick = { viewModel.cambiarDiasAviso(dias) },
                                        label = { Text(if (dias == 1) "1 día" else "$dias días") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Seccion("Seguridad") {
                FilaAjuste(
                    icono = R.drawable.ic_candado,
                    titulo = "Cambiar contraseña",
                    detalle = "Te pediremos tu contraseña actual",
                    onClick = alCambiarContrasena
                ) {
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Seccion("Acerca de") {
                FilaAjuste(
                    icono = R.drawable.ic_perfil,
                    titulo = "PagoFlex 1.0",
                    detalle = "Sesión iniciada como " + (rol?.etiqueta ?: "invitado")
                )
            }
        }
    }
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
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(Dimens.espacioMedio))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detalle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        accion()
    }
}
