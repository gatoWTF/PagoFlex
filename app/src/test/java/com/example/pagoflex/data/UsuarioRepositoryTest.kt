package com.example.pagoflex.data

import com.example.pagoflex.data.remote.ActualizarUsuarioRequest
import com.example.pagoflex.data.remote.CambiarContrasenaRequest
import com.example.pagoflex.data.remote.ConfirmarRecuperacionRequest
import com.example.pagoflex.data.remote.ContactoRequest
import com.example.pagoflex.data.remote.CuentaInternaRequest
import com.example.pagoflex.data.remote.LoginRequest
import com.example.pagoflex.data.remote.RecuperacionRequest
import com.example.pagoflex.data.remote.RecuperacionResponse
import com.example.pagoflex.data.remote.RegistroRequest
import com.example.pagoflex.data.remote.TitularResponse
import com.example.pagoflex.data.remote.UsuarioApi
import com.example.pagoflex.model.RolUsuario
import com.example.pagoflex.soporte.DatosDePrueba
import com.example.pagoflex.soporte.DatosDePrueba.mensajeDe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class UsuarioRepositoryTest {

    private val api = mockk<UsuarioApi>()
    private val repositorio = UsuarioRepository(api)

    @Test
    fun iniciarSesion_convierteLaRespuestaEnUsuario() = runTest {
        coEvery { api.iniciarSesion(LoginRequest("crojas@correo.ejemplo", "Clave123")) } returns
            DatosDePrueba.usuario(rolId = 2, foto = "/api/usuarios/fotos/usuario_1.jpg")

        val usuario = repositorio.iniciarSesion("crojas@correo.ejemplo", "Clave123")

        assertEquals(RolUsuario.EJECUTIVO, usuario.rol)
        assertEquals("", usuario.telefono)
        assertEquals("/api/usuarios/fotos/usuario_1.jpg", usuario.fotoUrl)
    }

    @Test
    fun iniciarSesion_conRolDesconocido_avisa() = runTest {
        coEvery { api.iniciarSesion(any()) } returns DatosDePrueba.usuario(rolId = 99)

        assertEquals("La cuenta tiene un rol desconocido", mensajeDe { repositorio.iniciarSesion("a@b.cl", "x") })
    }

    @Test
    fun registrarObtenerYActualizar_devuelvenElUsuario() = runTest {
        coEvery { api.registrar(RegistroRequest("Camila", "1-9", "c@c.cl", "Clave123")) } returns DatosDePrueba.usuario(5)
        coEvery { api.obtener(5) } returns DatosDePrueba.usuario(5)
        coEvery { api.actualizar(5, ActualizarUsuarioRequest("Camila", "1-9", "c@c.cl")) } returns DatosDePrueba.usuario(5)
        coEvery { api.guardarContacto(5, ContactoRequest("b@b.cl", "+56911112222")) } returns
            DatosDePrueba.usuario(5).copy(correoSecundario = "b@b.cl", telefono = "+56911112222")

        assertEquals(5L, repositorio.registrar("Camila", "1-9", "c@c.cl", "Clave123").id)
        assertEquals(5L, repositorio.obtener(5).id)
        assertEquals(5L, repositorio.actualizar(5, "Camila", "1-9", "c@c.cl").id)
        assertEquals("b@b.cl", repositorio.guardarContacto(5, "b@b.cl", "+56911112222").correoSecundario)
    }

    @Test
    fun cambiarContrasenaYEliminar_llamanALaApi() = runTest {
        coEvery { api.cambiarContrasena(5, CambiarContrasenaRequest("Vieja123", "Nueva123")) } just runs
        coEvery { api.eliminar(5) } just runs

        repositorio.cambiarContrasena(5, "Vieja123", "Nueva123")
        repositorio.eliminar(5)

        coVerify(exactly = 1) { api.cambiarContrasena(5, any()) }
        coVerify(exactly = 1) { api.eliminar(5) }
    }

    @Test
    fun recuperacion_pideYConfirmaElCodigo() = runTest {
        coEvery { api.solicitarRecuperacion(RecuperacionRequest("c@c.cl")) } returns
            RecuperacionResponse("Revisa tu correo", "123456", 10)
        coEvery { api.confirmarRecuperacion(ConfirmarRecuperacionRequest("c@c.cl", "123456", "Nueva123")) } just runs

        assertEquals("123456", repositorio.solicitarRecuperacion("c@c.cl").codigo)
        repositorio.confirmarRecuperacion("c@c.cl", "123456", "Nueva123")

        coVerify(exactly = 1) { api.confirmarRecuperacion(any()) }
    }

    @Test
    fun cuentasInternas_seCreanYSeListan() = runTest {
        val datos = CuentaInternaRequest(21, "Paula", "1-9", "p@p.cl", 2, "EC-01", "Clave123")
        coEvery { api.crearCuentaInterna(datos) } returns DatosDePrueba.usuario(30, rolId = 2)
        coEvery { api.listarCuentasInternas(21) } returns
            listOf(DatosDePrueba.usuario(30, rolId = 2), DatosDePrueba.usuario(31, rolId = 3))

        assertEquals(30L, repositorio.crearCuentaInterna(21, "Paula", "1-9", "p@p.cl", 2, "EC-01", "Clave123").id)
        assertEquals(
            listOf(RolUsuario.EJECUTIVO, RolUsuario.AGENTE),
            repositorio.listarCuentasInternas(21).map { it.rol }
        )
    }

    @Test
    fun foto_seSubeYSeDescarga() = runTest {
        val bytes = byteArrayOf(1, 2, 3)
        coEvery { api.subirFoto(5, any()) } returns DatosDePrueba.usuario(5, foto = "/api/usuarios/fotos/usuario_5.jpg")
        coEvery { api.descargarFoto("api/usuarios/fotos/usuario_5.jpg") } returns bytes.toResponseBody()

        assertEquals("/api/usuarios/fotos/usuario_5.jpg", repositorio.subirFoto(5, bytes).fotoUrl)
        assertArrayEquals(bytes, repositorio.descargarFoto("/api/usuarios/fotos/usuario_5.jpg"))
    }

    @Test
    fun descargarFoto_segunElError_devuelveNullOAvisa() = runTest {
        coEvery { api.descargarFoto("api/usuarios/fotos/usuario_1.jpg") } throws DatosDePrueba.errorHttp(404)
        coEvery { api.descargarFoto("api/usuarios/fotos/usuario_2.jpg") } throws DatosDePrueba.errorHttp(500)
        coEvery { api.descargarFoto("api/usuarios/fotos/usuario_3.jpg") } throws IOException()

        assertNull(repositorio.descargarFoto("/api/usuarios/fotos/usuario_1.jpg"))
        assertEquals(
            "El servicio de usuarios no está disponible en este momento. Intenta de nuevo en unos minutos",
            mensajeDe { repositorio.descargarFoto("/api/usuarios/fotos/usuario_2.jpg") }
        )
        assertEquals("No se pudo conectar con el servidor", mensajeDe { repositorio.descargarFoto("/api/usuarios/fotos/usuario_3.jpg") })
    }

    @Test
    fun buscarNombrePorRut_segunLaRespuesta() = runTest {
        coEvery { api.buscarTitular("1-9") } returns TitularResponse("1-9", "Camila Rojas")
        coEvery { api.buscarTitular("2-7") } throws DatosDePrueba.errorHttp(404)
        coEvery { api.buscarTitular("3-5") } throws DatosDePrueba.errorHttp(400, """{"message":"RUT inválido"}""")
        coEvery { api.buscarTitular("4-3") } throws IOException()

        assertEquals("Camila Rojas", repositorio.buscarNombrePorRut("1-9"))
        assertNull(repositorio.buscarNombrePorRut("2-7"))
        assertEquals("RUT inválido", mensajeDe { repositorio.buscarNombrePorRut("3-5") })
        assertEquals("No se pudo conectar con el servidor", mensajeDe { repositorio.buscarNombrePorRut("4-3") })
    }

    @Test
    fun errores_seTraducenAMensajesClaros() = runTest {
        coEvery { api.obtener(1) } throws
            DatosDePrueba.errorHttp(401, """{"message":"Correo o contraseña incorrectos"}""")
        coEvery { api.obtener(2) } throws SocketTimeoutException()
        coEvery { api.obtener(3) } throws IOException()

        assertEquals("Correo o contraseña incorrectos", mensajeDe { repositorio.obtener(1) })
        assertTrue(mensajeDe { repositorio.obtener(2) }!!.contains("tardó demasiado"))
        assertEquals("No se pudo conectar con el servidor", mensajeDe { repositorio.obtener(3) })
    }
}
