package com.example.pagoflex.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.pagoflex.R
import com.example.pagoflex.model.FiltroCuentas
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.model.Usuario
import com.example.pagoflex.ui.components.AvisoCarga
import com.example.pagoflex.ui.components.AvisoError
import com.example.pagoflex.ui.components.BotonPrincipal
import com.example.pagoflex.ui.components.BotonSecundario
import com.example.pagoflex.ui.components.CampoContrasena
import com.example.pagoflex.ui.components.CampoTexto
import com.example.pagoflex.ui.components.NotaInfo
import com.example.pagoflex.ui.components.SnackbarPagoFlex
import com.example.pagoflex.ui.styles.EstilosCampo
import com.example.pagoflex.ui.theme.Dimens
import com.example.pagoflex.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeAdminScreen(
    viewModel: AdminViewModel,
    alCerrarSesion: () -> Unit,
    alAbrirConfiguracion: () -> Unit = {},
    bienvenida: String? = null,
    alMostrarBienvenida: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel.mensaje) {
        val texto = viewModel.mensaje
        if (texto != null) {
            if (viewModel.mensajeEsError) snackbarHostState.showSnackbar(AvisoError(texto))
            else snackbarHostState.showSnackbar(texto)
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
        snackbarHost = { SnackbarHost(snackbarHostState) { datos -> SnackbarPagoFlex(datos) } },
        topBar = {
            TopAppBar(
                title = { Text("Administración PagoFlex") },
                actions = {
                    IconButton(onClick = alAbrirConfiguracion) {
                        Icon(painter = painterResource(R.drawable.ic_ajustes), contentDescription = "Configuración")
                    }
                    IconButton(onClick = alCerrarSesion) {
                        Icon(painter = painterResource(R.drawable.ic_cerrar_sesion), contentDescription = "Cerrar sesión")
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
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Dimens.espacioPantalla),
            verticalArrangement = Arrangement.spacedBy(Dimens.espacioChico)
        ) {
            item {
                AnimatedVisibility(visible = !viewModel.formularioAbierto) {
                    BotonPrincipal(
                        texto = "Crear cuenta de ejecutivo o agente",
                        onClick = viewModel::abrirFormulario,
                        icono = R.drawable.ic_perfil,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                AnimatedVisibility(visible = viewModel.formularioAbierto) {
                    FormularioCuentaInterna(viewModel)
                }
            }
            item {
                Text(
                    text = if (viewModel.estado.hayDatos) "Cuentas internas (${viewModel.cuentas.size})" else "Cuentas internas",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = Dimens.espacioMedio)
                )
            }
            if (viewModel.cuentas.isEmpty()) {
                item {
                    if (viewModel.estado.hayDatos) {
                        NotaInfo(texto = "Aún no hay cuentas de ejecutivos o agentes. Créalas con el botón de arriba.")
                    } else {
                        AvisoCarga(estado = viewModel.estado, alReintentar = viewModel::reintentar)
                    }
                }
            } else {
                item {
                    BuscadorCuenta(
                        texto = viewModel.busquedaCuenta,
                        alCambiar = viewModel::cambiarBusquedaCuenta,
                        alLimpiar = viewModel::limpiarBusquedaCuenta
                    )
                }
                item {
                    FiltroCuentasChips(
                        filtro = viewModel.filtroCuentas,
                        cantidad = viewModel::cantidadCuentas,
                        alCambiar = viewModel::cambiarFiltroCuentas
                    )
                }
            }

            val visibles = viewModel.cuentasVisibles
            val buscando = viewModel.busquedaCuenta.isNotBlank()
            if (buscando && visibles.isNotEmpty()) {
                item {
                    Text(
                        text = if (visibles.size == 1) "1 cuenta encontrada" else "${visibles.size} cuentas encontradas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (visibles.isEmpty() && viewModel.cuentas.isNotEmpty()) {
                item {
                    Text(
                        text = if (buscando) "No hay cuentas que coincidan con la búsqueda en esta categoría."
                        else "No hay cuentas en esta categoría.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(visibles, key = { it.id }) { cuenta ->
                FilaCuentaInterna(
                    cuenta = cuenta,
                    empresa = viewModel.nombreEmpresa(cuenta.empresaCodigo),
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormularioCuentaInterna(viewModel: AdminViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(Dimens.espacioMedio),
            verticalArrangement = Arrangement.spacedBy(Dimens.espacioChico)
        ) {
            Text("Nueva cuenta interna", style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.espacioChico)) {
                listOf(RolUsuario.EJECUTIVO, RolUsuario.AGENTE).forEach { opcion ->
                    FilterChip(
                        selected = viewModel.rol == opcion,
                        onClick = { viewModel.elegirRol(opcion) },
                        label = { Text(opcion.etiqueta) }
                    )
                }
            }

            CampoTexto(
                valor = viewModel.nombre,
                onValorCambia = viewModel::cambiarNombre,
                etiqueta = "Nombre completo",
                icono = R.drawable.ic_perfil,
                error = viewModel.errorNombre
            )
            CampoTexto(
                valor = viewModel.rut,
                onValorCambia = viewModel::cambiarRut,
                etiqueta = "RUT",
                icono = R.drawable.ic_otro,
                error = viewModel.errorRut
            )
            CampoTexto(
                valor = viewModel.correo,
                onValorCambia = viewModel::cambiarCorreo,
                etiqueta = "Correo",
                icono = R.drawable.ic_correo,
                error = viewModel.errorCorreo,
                tipoTeclado = KeyboardType.Email
            )
            CampoContrasena(
                valor = viewModel.contrasena,
                onValorCambia = viewModel::cambiarContrasena,
                etiqueta = "Contraseña inicial",
                visible = viewModel.contrasenaVisible,
                onAlternarVisible = viewModel::alternarContrasenaVisible,
                error = viewModel.errorContrasena
            )

            if (viewModel.rol == RolUsuario.EJECUTIVO) {
                SelectorEmpresa(viewModel)
            }

            val error = viewModel.errorGeneral
            if (error != null) {
                Text(text = error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            BotonPrincipal(
                texto = "Crear cuenta",
                onClick = viewModel::crearCuenta,
                cargando = viewModel.guardando,
                modifier = Modifier.fillMaxWidth()
            )
            BotonSecundario(
                texto = "Cancelar",
                onClick = viewModel::cerrarFormulario,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SelectorEmpresa(viewModel: AdminViewModel) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { abierto = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (viewModel.empresaCodigo == null) "Elegir empresa"
                else "Empresa: " + viewModel.nombreEmpresa(viewModel.empresaCodigo)
            )
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            viewModel.empresas.forEach { empresa ->
                DropdownMenuItem(
                    text = { Text(empresa.nombreFantasia) },
                    onClick = {
                        viewModel.elegirEmpresa(empresa.codigo)
                        abierto = false
                    }
                )
            }
        }
    }
    val error = viewModel.errorEmpresa
    if (error != null) {
        Text(text = error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun FilaCuentaInterna(cuenta: Usuario, empresa: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(Dimens.espacioMedio)) {
            Text(cuenta.nombre, style = MaterialTheme.typography.titleSmall)
            Text(cuenta.correo, style = MaterialTheme.typography.bodySmall)
            Text(
                text = if (cuenta.rol == RolUsuario.EJECUTIVO) cuenta.rol.etiqueta + " · " + empresa
                else cuenta.rol.etiqueta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BuscadorCuenta(texto: String, alCambiar: (String) -> Unit, alLimpiar: () -> Unit) {
    OutlinedTextField(
        value = texto,
        onValueChange = alCambiar,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Buscar por nombre, correo o empresa") },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiltroCuentasChips(
    filtro: FiltroCuentas,
    cantidad: (FiltroCuentas) -> Int,
    alCambiar: (FiltroCuentas) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.espacioChico)) {
        FiltroCuentas.entries.forEach { opcion ->
            FilterChip(
                selected = filtro == opcion,
                onClick = { alCambiar(opcion) },
                label = { Text(opcion.etiqueta + " (" + cantidad(opcion) + ")") }
            )
        }
    }
}
