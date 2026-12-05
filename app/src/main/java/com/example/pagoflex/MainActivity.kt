package com.example.pagoflex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.model.Usuario
import com.example.pagoflex.ui.navigation.Rutas
import com.example.pagoflex.ui.screens.ComprobanteScreen
import com.example.pagoflex.ui.screens.ConfiguracionScreen
import com.example.pagoflex.ui.screens.DetalleCompromisoScreen
import com.example.pagoflex.ui.screens.HistorialScreen
import com.example.pagoflex.ui.screens.HomeAgenteScreen
import com.example.pagoflex.ui.screens.HomeEjecutivoScreen
import com.example.pagoflex.ui.screens.InicioScreen
import com.example.pagoflex.ui.screens.LoginScreen
import com.example.pagoflex.ui.screens.PerfilScreen
import com.example.pagoflex.ui.screens.HomeAdminScreen
import com.example.pagoflex.viewmodel.AdminViewModel
import com.example.pagoflex.data.local.PagoFlexDatabase
import androidx.compose.ui.platform.LocalContext
import com.example.pagoflex.ui.screens.RecuperarContrasenaScreen
import com.example.pagoflex.ui.screens.CambiarContrasenaScreen
import com.example.pagoflex.ui.screens.RegistrarCompromisoScreen
import com.example.pagoflex.ui.screens.RegistroScreen
import com.example.pagoflex.ui.screens.ReportarProblemaScreen
import com.example.pagoflex.ui.theme.PagoFlexTheme
import com.example.pagoflex.viewmodel.AgenteViewModel
import com.example.pagoflex.viewmodel.CompromisosViewModel
import com.example.pagoflex.viewmodel.ConfiguracionViewModel
import com.example.pagoflex.viewmodel.EjecutivoViewModel
import com.example.pagoflex.viewmodel.LoginViewModel
import com.example.pagoflex.viewmodel.RecuperarContrasenaViewModel
import com.example.pagoflex.viewmodel.RegistrarCompromisoViewModel
import com.example.pagoflex.viewmodel.RegistroViewModel
import com.example.pagoflex.viewmodel.SesionViewModel
import com.example.pagoflex.viewmodel.CambiarContrasenaViewModel
import com.example.pagoflex.ui.screens.EditarPerfilScreen
import com.example.pagoflex.viewmodel.EditarPerfilViewModel
import com.example.pagoflex.viewmodel.FeriadosViewModel
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val configuracionViewModel: ConfiguracionViewModel = viewModel()
            PagoFlexTheme(darkTheme = configuracionViewModel.temaOscuro) {

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppPagoFlex(configuracionViewModel)
                }
            }
        }
    }
}

@Composable
private fun AppPagoFlex(configuracionViewModel: ConfiguracionViewModel) {
    val navController = rememberNavController()

    val compromisosViewModel: CompromisosViewModel = viewModel()
    val ejecutivoViewModel: EjecutivoViewModel = viewModel()
    val agenteViewModel: AgenteViewModel = viewModel()
    val sesionViewModel: SesionViewModel = viewModel()
    val adminViewModel: AdminViewModel = viewModel()

    fun cargarDatosDelRol(usuario: Usuario) {
        when (usuario.rol) {
            RolUsuario.USUARIO_FINAL -> compromisosViewModel.cargarUsuario(usuario.rut)
            RolUsuario.EJECUTIVO -> ejecutivoViewModel.cargarEjecutivo(usuario.rut, usuario.empresaCodigo)
            RolUsuario.AGENTE -> agenteViewModel.cargarAgente(usuario.rut)
            RolUsuario.ADMINISTRADOR -> adminViewModel.cargar(usuario.id)
        }
    }

    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    LaunchedEffect(rutaActual, sesionViewModel.rol) {
        if (rutaActual != null && sesionViewModel.rol == null && rutaActual !in Rutas.sinSesion) {
            irALogin(navController)
        }
    }

    NavHost(
        navController = navController,
        startDestination = Rutas.Login.ruta,

        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(450)) + fadeIn(tween(450))
        },
        exitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(450)) + fadeOut(tween(450))
        },
        popEnterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(450)) + fadeIn(tween(450))
        },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(450)) + fadeOut(tween(450))
        }
    ) {

        composable(Rutas.Login.ruta) {
            val loginViewModel: LoginViewModel = viewModel()
            LaunchedEffect(loginViewModel.usuario) {
                loginViewModel.usuario?.let { usuario ->
                    sesionViewModel.iniciarSesion(usuario)
                    cargarDatosDelRol(usuario)
                    navController.navigate(Rutas.homeDeRol(usuario.rol).ruta) {
                        popUpTo(Rutas.Login.ruta) { inclusive = true }
                    }
                    loginViewModel.consumirUsuario()
                }
            }
            LoginScreen(
                correo = loginViewModel.correo,
                contrasena = loginViewModel.contrasena,
                contrasenaVisible = loginViewModel.contrasenaVisible,
                onCorreoCambia = loginViewModel::cambiarCorreo,
                onContrasenaCambia = loginViewModel::cambiarContrasena,
                onAlternarVisible = loginViewModel::alternarContrasenaVisible,
                onIngresar = loginViewModel::iniciarSesion,
                onIrARegistro = {
                    loginViewModel.limpiar()
                    navController.navigate(Rutas.Registro.ruta)
                },
                errorCorreo = loginViewModel.errorCorreo,
                errorContrasena = loginViewModel.errorContrasena,
                errorGeneral = loginViewModel.errorGeneral,
                cargando = loginViewModel.cargando,
                onOlvideContrasena = {
                    loginViewModel.limpiar()
                    navController.navigate(Rutas.RecuperarContrasena.ruta)
                }
            )
        }

        composable(Rutas.RecuperarContrasena.ruta) {
            val recuperarViewModel: RecuperarContrasenaViewModel = viewModel()
            RecuperarContrasenaScreen(
                viewModel = recuperarViewModel,
                alVolver = { navController.popBackStack() },
                alTerminar = { navController.popBackStack() }
            )
        }

        composable(Rutas.Registro.ruta) {
            val registroViewModel: RegistroViewModel = viewModel()
            LaunchedEffect(registroViewModel.usuario) {
                registroViewModel.usuario?.let { usuario ->
                    sesionViewModel.iniciarSesion(usuario)
                    cargarDatosDelRol(usuario)
                    navController.navigate(Rutas.homeDeRol(usuario.rol).ruta) {
                        popUpTo(Rutas.Login.ruta) { inclusive = true }
                    }
                    registroViewModel.consumirUsuario()
                }
            }
            RegistroScreen(
                nombre = registroViewModel.nombre,
                rut = registroViewModel.rut,
                correo = registroViewModel.correo,
                contrasena = registroViewModel.contrasena,
                confirmar = registroViewModel.confirmar,
                contrasenaVisible = registroViewModel.contrasenaVisible,
                onNombreCambia = registroViewModel::cambiarNombre,
                onRutCambia = registroViewModel::cambiarRut,
                onCorreoCambia = registroViewModel::cambiarCorreo,
                onContrasenaCambia = registroViewModel::cambiarContrasena,
                onConfirmarCambia = registroViewModel::cambiarConfirmar,
                onAlternarVisible = registroViewModel::alternarContrasenaVisible,
                onCrearCuenta = registroViewModel::crearCuenta,
                onIrALogin = { navController.popBackStack() },
                onNombrePerderFoco = registroViewModel::validarNombre,
                onRutPerderFoco = registroViewModel::validarRut,
                onCorreoPerderFoco = registroViewModel::validarCorreo,
                errorNombre = registroViewModel.errorNombre,
                errorRut = registroViewModel.errorRut,
                errorCorreo = registroViewModel.errorCorreo,
                errorContrasena = registroViewModel.errorContrasena,
                errorConfirmar = registroViewModel.errorConfirmar,
                errorGeneral = registroViewModel.errorGeneral,
                cargando = registroViewModel.cargando,
                confirmarVisible = registroViewModel.confirmarVisible,
                onAlternarConfirmarVisible = registroViewModel::alternarConfirmarVisible
            )
        }

        composable(Rutas.InicioUsuario.ruta) {
            InicioScreen(
                viewModel = compromisosViewModel,
                alAbrirDetalle = { folio ->
                    navController.navigate(Rutas.DetalleCompromiso.crear(folio))
                },
                alAbrirHistorial = { navController.navigate(Rutas.Historial.ruta) },
                alAbrirConfiguracion = { navController.navigate(Rutas.Configuracion.ruta) },
                alCerrarSesion = { irALogin(navController) },
                bienvenida = sesionViewModel.bienvenida,
                alMostrarBienvenida = sesionViewModel::consumirBienvenida
            )
        }

        composable(Rutas.Perfil.ruta) {
            PerfilScreen(
                sesion = sesionViewModel,
                alVolver = { navController.popBackStack() },
                alEditarPerfil = { navController.navigate(Rutas.EditarPerfil.ruta) }
            )
        }
        composable(Rutas.EditarPerfil.ruta) {
            val editarPerfilViewModel: EditarPerfilViewModel = viewModel()
            LaunchedEffect(Unit) {
                editarPerfilViewModel.cargar(sesionViewModel.nombre, sesionViewModel.correo)
            }
            val actualizado = editarPerfilViewModel.usuarioActualizado
            LaunchedEffect(actualizado) {
                if (actualizado != null) {
                    sesionViewModel.actualizarDatos(actualizado)
                    editarPerfilViewModel.consumirUsuario()
                    navController.popBackStack()
                }
            }
            EditarPerfilScreen(
                viewModel = editarPerfilViewModel,
                idUsuario = sesionViewModel.idUsuario,
                rut = sesionViewModel.rut,
                alVolver = { navController.popBackStack() }
            )
        }

        composable(Rutas.CambiarContrasena.ruta) {
            val cambiarContrasenaViewModel: CambiarContrasenaViewModel = viewModel()
            CambiarContrasenaScreen(
                viewModel = cambiarContrasenaViewModel,
                idUsuario = sesionViewModel.idUsuario,
                alVolver = { navController.popBackStack() }
            )
        }

        composable(Rutas.Historial.ruta) {
            HistorialScreen(
                viewModel = compromisosViewModel,
                alVolver = { navController.popBackStack() },
                alAbrirComprobante = { folioComprobante ->
                    navController.navigate(Rutas.Comprobante.crear(folioComprobante))
                }
            )
        }

        composable(Rutas.Configuracion.ruta) {
            ConfiguracionScreen(
                viewModel = configuracionViewModel,
                sesion = sesionViewModel,
                alVolver = { navController.popBackStack() },
                alEditarPerfil = { navController.navigate(Rutas.Perfil.ruta) },
                alCambiarContrasena = { navController.navigate(Rutas.CambiarContrasena.ruta) },
                alCuentaEliminada = { irALogin(navController) },
                textoAviso = { compromisosViewModel.textoAviso(configuracionViewModel.diasAviso) }
            )
        }

        composable(
            route = Rutas.DetalleCompromiso.ruta,
            arguments = listOf(
                navArgument(Rutas.DetalleCompromiso.ARG_FOLIO) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val folio = backStackEntry.arguments?.getString(Rutas.DetalleCompromiso.ARG_FOLIO)
            DetalleCompromisoScreen(
                compromiso = folio?.let { compromisosViewModel.buscarPorFolio(it) },
                respuestaSoporte = folio?.let { compromisosViewModel.respuestaDeSoporte(it) },
                pagando = compromisosViewModel.pagando,
                errorPago = compromisosViewModel.errorPago,
                alVerErrorPago = { compromisosViewModel.consumirErrorPago() },
                alVolver = { navController.popBackStack() },
                alPagar = { folioPagado ->
                    compromisosViewModel.pagar(folioPagado) { comprobante ->
                        navController.navigate(Rutas.Comprobante.crear(comprobante.folio)) {
                            popUpTo(Rutas.InicioUsuario.ruta)
                        }
                    }
                },
                alReportar = { folioReporte ->
                    navController.navigate(Rutas.ReportarProblema.crear(folioReporte))
                }
            )
        }

        composable(
            route = Rutas.Comprobante.ruta,
            arguments = listOf(
                navArgument(Rutas.Comprobante.ARG_FOLIO) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val folioComprobante = backStackEntry.arguments?.getString(Rutas.Comprobante.ARG_FOLIO)
            ComprobanteScreen(
                comprobante = folioComprobante?.let { compromisosViewModel.buscarComprobante(it) },
                recienPagado = folioComprobante?.let { compromisosViewModel.esPagoRecien(it) } ?: false,
                alFinalizar = { navController.popBackStack() }
            )
        }

        composable(
            route = Rutas.ReportarProblema.ruta,
            arguments = listOf(
                navArgument(Rutas.ReportarProblema.ARG_FOLIO) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val folio = backStackEntry.arguments?.getString(Rutas.ReportarProblema.ARG_FOLIO)
            ReportarProblemaScreen(
                compromiso = folio?.let { compromisosViewModel.buscarPorFolio(it) },
                alVolver = { navController.popBackStack() },
                alEnviar = { motivo, descripcion ->
                    if (folio != null) compromisosViewModel.reportarProblema(folio, motivo, descripcion)
                    navController.popBackStack(Rutas.InicioUsuario.ruta, inclusive = false)
                }
            )
        }

        composable(Rutas.HomeAgente.ruta) {
            HomeAgenteScreen(
                viewModel = agenteViewModel,
                alAbrirConfiguracion = { navController.navigate(Rutas.Configuracion.ruta) },
                alCerrarSesion = { irALogin(navController) },
                bienvenida = sesionViewModel.bienvenida,
                alMostrarBienvenida = sesionViewModel::consumirBienvenida
            )
        }

        composable(Rutas.HomeEjecutivo.ruta) {
            HomeEjecutivoScreen(
                viewModel = ejecutivoViewModel,
                alRegistrar = { navController.navigate(Rutas.RegistrarCompromiso.ruta) },
                alAbrirConfiguracion = { navController.navigate(Rutas.Configuracion.ruta) },
                alCerrarSesion = { irALogin(navController) },
                bienvenida = sesionViewModel.bienvenida,
                alMostrarBienvenida = sesionViewModel::consumirBienvenida
            )
        }

        composable(Rutas.HomeAdmin.ruta) {
            val context = LocalContext.current
            LaunchedEffect(Unit) {
                adminViewModel.cargarEmpresas(PagoFlexDatabase.obtener(context).empresaClienteDao())
            }
            HomeAdminScreen(
                viewModel = adminViewModel,
                alAbrirConfiguracion = { navController.navigate(Rutas.Configuracion.ruta) },
                alCerrarSesion = { irALogin(navController) },
                bienvenida = sesionViewModel.bienvenida,
                alMostrarBienvenida = sesionViewModel::consumirBienvenida
            )
        }

        composable(Rutas.RegistrarCompromiso.ruta) {
            val formularioCompromiso: RegistrarCompromisoViewModel = viewModel()
            val feriadosViewModel: FeriadosViewModel = viewModel()
            LaunchedEffect(Unit) {
                ejecutivoViewModel.limpiarErrorRegistro()
                ejecutivoViewModel.limpiarDeudor()
                feriadosViewModel.cargar(Calendar.getInstance().get(Calendar.YEAR))
            }
            RegistrarCompromisoScreen(
                formulario = formularioCompromiso,
                alVolver = { navController.popBackStack() },
                onRegistrar = { deudor, rut, concepto, totalCuotas, cuotaInicial, montoCuota, fecha ->
                    ejecutivoViewModel.registrarCompromiso(
                        deudor, rut, concepto, totalCuotas, cuotaInicial, montoCuota, fecha
                    ) {
                        navController.popBackStack()
                    }
                },
                errorServidor = ejecutivoViewModel.errorRegistro,
                nombreDeudor = ejecutivoViewModel.nombreDeudor,
                onRutCambia = ejecutivoViewModel::buscarDeudor,
                feriados = feriadosViewModel.feriados,
                errorFeriados = feriadosViewModel.error,
                onAnioDeLaFecha = feriadosViewModel::cargar
            )
        }
    }
}

private fun irALogin(navController: NavHostController) {
    navController.navigate(Rutas.Login.ruta) {
        popUpTo(navController.graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
