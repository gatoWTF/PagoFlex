package com.example.pagoflex.viewmodel

import android.graphics.Bitmap
import com.example.pagoflex.data.UsuarioRepository
import com.example.pagoflex.data.remote.RecuperacionResponse
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.model.Usuario
import com.example.pagoflex.soporte.ReglaCorrutinas
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CuentaConServidorTest {

    @get:Rule
    val regla = ReglaCorrutinas()

    private val repositorio = mockk<UsuarioRepository>()
    private val camila = Usuario(1, "Camila Rojas", "15.834.207-3", "crojas@correo.ejemplo", RolUsuario.USUARIO_FINAL)

    private fun sesionIniciada(usuario: Usuario = camila) =
        SesionViewModel(repositorio).apply { iniciarSesion(usuario) }

    @Test
    fun login_correcto_entregaElUsuario() {
        coEvery { repositorio.iniciarSesion("crojas@correo.ejemplo", "Clave123") } returns camila
        val login = LoginViewModel(repositorio)
        login.cambiarCorreo(" crojas@correo.ejemplo ")
        login.cambiarContrasena("Clave123")

        login.iniciarSesion()

        assertEquals(camila, login.usuario)
        assertFalse(login.cargando)

        login.consumirUsuario()
        assertNull(login.usuario)
    }

    @Test
    fun login_rechazado_muestraElMensajeDelServidor() {
        coEvery { repositorio.iniciarSesion(any(), any()) } throws Exception("Correo o contraseña incorrectos")
        val login = LoginViewModel(repositorio)
        login.cambiarCorreo("crojas@correo.ejemplo")
        login.cambiarContrasena("mala")
        login.alternarContrasenaVisible()

        login.iniciarSesion()

        assertTrue(login.contrasenaVisible)
        assertNull(login.usuario)
        assertEquals("Correo o contraseña incorrectos", login.errorGeneral)
    }

    @Test
    fun recuperar_pideElCodigoYCambiaLaClave() {
        coEvery { repositorio.solicitarRecuperacion("crojas@correo.ejemplo") } returns
            RecuperacionResponse("Revisa tu correo", "123456", 10)
        coEvery { repositorio.confirmarRecuperacion("crojas@correo.ejemplo", "123456", "Nueva2026") } just runs
        val recuperar = RecuperarContrasenaViewModel(repositorio)
        recuperar.cambiarCorreo("crojas@correo.ejemplo")

        recuperar.pedirCodigo()

        assertTrue(recuperar.codigoEnviado)
        assertEquals("123456", recuperar.correoSimulado)
        assertEquals(10, recuperar.minutosDeVigencia)
        recuperar.consumirCorreoSimulado()
        assertNull(recuperar.correoSimulado)

        recuperar.cambiarCodigo("123456")
        recuperar.cambiarNueva("Nueva2026")
        recuperar.cambiarConfirmar("Nueva2026")
        recuperar.cambiarContrasena()

        assertTrue(recuperar.terminado)
    }

    @Test
    fun recuperar_conCodigoIncorrecto_avisa() {
        coEvery { repositorio.solicitarRecuperacion(any()) } throws Exception("Sin conexión")
        coEvery { repositorio.confirmarRecuperacion(any(), any(), any()) } throws Exception("Código incorrecto")
        val recuperar = RecuperarContrasenaViewModel(repositorio)
        recuperar.cambiarCorreo("crojas@correo.ejemplo")

        recuperar.pedirCodigo()
        assertFalse(recuperar.codigoEnviado)
        assertEquals("Sin conexión", recuperar.errorGeneral)

        recuperar.cambiarCodigo("999999")
        recuperar.cambiarNueva("Nueva2026")
        recuperar.cambiarConfirmar("Nueva2026")
        recuperar.cambiarContrasena()
        assertFalse(recuperar.terminado)
        assertEquals("Código incorrecto", recuperar.errorGeneral)
    }

    @Test
    fun editarPerfil_guardaYDevuelveElUsuarioActualizado() {
        coEvery { repositorio.actualizar(1, "Camila Soto", "15.834.207-3", "csoto@correo.ejemplo") } returns
            camila.copy(nombre = "Camila Soto")
        val editar = EditarPerfilViewModel(repositorio)
        editar.cargar("Camila Rojas", "crojas@correo.ejemplo")
        editar.cambiarNombre("Camila Soto")
        editar.cambiarCorreo("csoto@correo.ejemplo")

        editar.guardar(1, "15.834.207-3")

        assertEquals("Camila Soto", editar.usuarioActualizado?.nombre)
        editar.consumirUsuario()
        assertNull(editar.usuarioActualizado)
    }

    @Test
    fun editarPerfil_conCorreoAjeno_avisa() {
        coEvery { repositorio.actualizar(any(), any(), any(), any()) } throws
            Exception("Ya existe una cuenta con este correo")
        val editar = EditarPerfilViewModel(repositorio)
        editar.cargar("Camila Rojas", "lmunoz@correo.ejemplo")

        editar.guardar(1, "15.834.207-3")

        assertEquals("Ya existe una cuenta con este correo", editar.errorGeneral)
        assertFalse(editar.cargando)
    }

    @Test
    fun sesion_subirFoto_laMuestraYAvisa() {
        coEvery { repositorio.subirFoto(1, any()) } returns camila.copy(fotoUrl = "/api/usuarios/fotos/usuario_1.jpg")
        val sesion = sesionIniciada()
        val foto = mockk<Bitmap>()

        sesion.subirFoto(foto, byteArrayOf(1))

        assertEquals(foto, sesion.fotoPerfil)
        assertTrue(sesion.tieneFotoEnServidor)
        assertEquals("/api/usuarios/fotos/usuario_1.jpg", sesion.fotoUrl)
        assertEquals("Foto de perfil guardada en el servidor", sesion.mensaje)
    }

    @Test
    fun sesion_subirFoto_conError_noCambiaLaFoto() {
        coEvery { repositorio.subirFoto(1, any()) } throws Exception("La foto pesa más de 2 MB")
        val sesion = sesionIniciada()

        sesion.subirFoto(mockk(), byteArrayOf(1))

        assertNull(sesion.fotoPerfil)
        assertFalse(sesion.subiendoFoto)
        assertEquals("La foto pesa más de 2 MB", sesion.mensaje)
    }

    @Test
    fun sesion_cargarFoto_laDescargaDelServidor() {
        val foto = mockk<Bitmap>()
        coEvery { repositorio.descargarFoto("/api/usuarios/fotos/usuario_1.jpg") } returns byteArrayOf(1, 2)
        val sesion = sesionIniciada(camila.copy(fotoUrl = "/api/usuarios/fotos/usuario_1.jpg"))

        sesion.cargarFoto { foto }

        assertEquals(foto, sesion.fotoPerfil)
    }

    @Test
    fun sesion_cargarFoto_conError_avisa() {
        coEvery { repositorio.descargarFoto("/api/usuarios/fotos/usuario_1.jpg") } throws Exception("Sin conexión")
        val sesion = sesionIniciada(camila.copy(fotoUrl = "/api/usuarios/fotos/usuario_1.jpg"))

        sesion.cargarFoto { mockk() }

        assertEquals("No se pudo descargar la foto de perfil", sesion.mensaje)
        assertTrue(sesion.mensajeEsError)
    }

    @Test
    fun sesion_guardarContacto_dejaLoQueRespondeElServidor() {
        coEvery { repositorio.guardarContacto(1, "otro@correo.cl", "+56911112222") } returns
            camila.copy(correoSecundario = "otro@correo.cl", telefono = "+56911112222")
        val sesion = sesionIniciada()
        sesion.cambiarCorreoSecundario(" otro@correo.cl ")
        sesion.cambiarTelefono("+56911112222")

        sesion.guardarContacto()

        assertEquals("otro@correo.cl", sesion.correoSecundario)
        assertEquals("Datos de contacto guardados", sesion.mensaje)
        assertFalse(sesion.guardandoContacto)
    }

    @Test
    fun sesion_guardarContacto_conErrores() {
        coEvery { repositorio.guardarContacto(any(), any(), any()) } throws Exception("Sin conexión")
        val sesion = sesionIniciada()

        sesion.cambiarCorreoSecundario("malo")
        sesion.guardarContacto()
        assertEquals("Correo no válido", sesion.errorCorreoSecundario)
        coVerify(exactly = 0) { repositorio.guardarContacto(any(), any(), any()) }

        sesion.cambiarCorreoSecundario("")
        sesion.guardarContacto()
        assertEquals("Sin conexión", sesion.mensaje)
    }

    @Test
    fun sesion_eliminarCuenta_cierraOAvisaSiTieneDeudas() {
        coEvery { repositorio.eliminar(1) } throws Exception("Tienes compromisos por pagar") andThen Unit
        val sesion = sesionIniciada()

        sesion.eliminarCuenta()
        assertFalse(sesion.cuentaEliminada)
        assertEquals("Tienes compromisos por pagar", sesion.mensaje)

        sesion.eliminarCuenta()
        assertTrue(sesion.cuentaEliminada)

        sesion.consumirCuentaEliminada()
        assertFalse(sesion.cuentaEliminada)
    }

    @Test
    fun sesion_bienvenida_seMuestraUnaVez() {
        val sesion = sesionIniciada()

        assertEquals("Ingresaste como Usuario final", sesion.bienvenida)

        sesion.consumirBienvenida()
        assertNull(sesion.bienvenida)
    }
}
