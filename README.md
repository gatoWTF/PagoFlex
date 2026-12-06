# PagoFlex

## 1. Nombre del proyecto

**PagoFlex**: app móvil de una fintech de recaudación y cobranza. Las personas ven y pagan sus compromisos de pago (créditos en cuotas, arriendos, mensualidades) con las empresas clientes de PagoFlex.

App en Kotlin con Jetpack Compose (MVVM), conectada por Retrofit a microservicios Spring Boot: [gatoWTF/Pagoflex-Microservicios](https://github.com/gatoWTF/Pagoflex-Microservicios).

## 2. Integrantes

- Gabriel Antonio Molina Apablaza

## 3. Funcionalidades

**Todos los roles**
- Inicio de sesión contra el servidor y recuperación de la contraseña con un código de 6 dígitos (el envío por correo está simulado).
- Perfil: foto con la cámara o la galería, que se sube al servidor (la base guarda solo su URL), editar nombre y correo, y datos de contacto.
- Configuración: el perfil arriba para editarlo, tema oscuro, permisos de cámara y notificaciones con su estado real, y sección Seguridad para cambiar la contraseña. Para el usuario final también reúne los avisos de vencimiento y eliminar la cuenta.
- Si el servidor no responde, la pantalla lo dice y ofrece reintentar, en vez de mostrar montos en cero.

**Usuario final**
- Registro de cuenta nueva.
- Situación del mes: total por pagar, próximo vencimiento y cuotas vencidas.
- Detalle de cada cuota, pago con comprobante y generación de la cuota siguiente.
- Historial de pagos e indicador de cumplimiento.
- Reportar un problema sobre un compromiso.
- Avisos de vencimiento con notificaciones, con 1, 3 o 5 días de anticipación.
- Copia local de los compromisos en Room: sin conexión se ve la última copia guardada.
- Eliminar la cuenta.

**Ejecutivo de empresa**
- Cobranza de su empresa con filtros y búsqueda por cliente.
- Registrar créditos en cuotas, con aviso de feriados en la fecha de vencimiento.
- Anular compromisos con motivo.

**Agente PagoFlex**
- Bandeja de reportes: tomar y resolver; al resolver, la cuota vuelve a Pendiente o Vencido.

**Administrador PagoFlex**
- Crear cuentas de ejecutivos (con su empresa) y de agentes, y ver la lista de cuentas internas.
- Buscar cuentas por nombre, correo o empresa (sin importar tildes) y filtrarlas por rol: Todos, Ejecutivos o Agentes.

**Cuentas de ejemplo**: `crojas@correo.ejemplo` (usuario final), `chenriquez@creditoandino.ejemplo` (ejecutivo), `alagos@pagoflex.ejemplo` (agente) y `admin@pagoflex.ejemplo` (administrador).

## 4. Endpoints utilizados

**API externa** (Retrofit propio, `RetrofitFeriados`)

| Método | URL | Uso en la app |
|---|---|---|
| GET | `https://api.boostr.cl/holidays/{año}.json` | Feriados de Chile en el formulario del ejecutivo |

**Microservicios** (todos a través del API Gateway, `https://0k707gs4-8080.brs.devtunnels.ms`)

| Método | Ruta | Uso en la app |
|---|---|---|
| POST | `/api/usuarios/login` | Iniciar sesión |
| POST | `/api/usuarios` | Crear cuenta |
| POST | `/api/usuarios/recuperacion` | Pedir el código para recuperar la contraseña |
| POST | `/api/usuarios/recuperacion/confirmar` | Cambiar la contraseña con el código |
| POST | `/api/usuarios/internos` | El administrador crea una cuenta de ejecutivo o de agente |
| GET | `/api/usuarios/internos?adminId=` | El administrador lista las cuentas internas |
| GET | `/api/usuarios/{id}` | Datos de la cuenta |
| GET | `/api/usuarios/titular?rut=` | Nombre del deudor al registrar un crédito |
| PUT | `/api/usuarios/{id}` | Editar nombre y correo |
| PUT | `/api/usuarios/{id}/contacto` | Guardar datos de contacto |
| PUT | `/api/usuarios/{id}/foto` | Subir la foto de perfil |
| GET | `/api/usuarios/fotos/{archivo}` | Descargar la foto desde la URL guardada en la cuenta |
| PUT | `/api/usuarios/{id}/contrasena` | Cambiar contraseña |
| DELETE | `/api/usuarios/{id}` | Eliminar la cuenta |
| GET | `/api/compromisos?rut=` | Compromisos del usuario |
| GET | `/api/compromisos?empresa=` | Cobranza de la empresa del ejecutivo |
| GET | `/api/compromisos/{folio}` | Detalle de un compromiso |
| POST | `/api/compromisos` | Registrar un crédito |
| POST | `/api/compromisos/{folio}/pagar` | Pagar una cuota |
| PUT | `/api/compromisos/{folio}/estado` | Pasar a En revisión al reportar |
| PUT | `/api/compromisos/{folio}/anular` | Anular con motivo |
| GET | `/api/comprobantes?rut=` | Historial de pagos |
| GET | `/api/reportes` | Bandeja del agente |
| GET | `/api/reportes?rut=` | Respuesta de soporte en el detalle de la cuota |
| POST | `/api/reportes` | Reportar un problema |
| PUT | `/api/reportes/{numero}/tomar` | Tomar un reporte |
| PUT | `/api/reportes/{numero}/resolver` | Resolver un reporte |

## 5. Pasos para ejecutar

1. Abrir **Laragon** y presionar **Iniciar todo** (MySQL en el puerto 3306, usuario `root` sin contraseña).
2. En la carpeta del repositorio de microservicios, hacer doble clic en `encender-todo.bat` y esperar a que las 5 ventanas muestren `Started`.
3. Abrir la carpeta de microservicios en **VS Code**, ir a la pestaña **Puertos**, reenviar el puerto `8080` y cambiar su visibilidad a **Público**. La dirección que aparece es la que usa `RetrofitClient.kt`.
4. Abrir este proyecto en **Android Studio**, esperar la sincronización de Gradle y presionar **Run** en un emulador.
5. Pruebas unitarias y cobertura: `.\gradlew coberturaLogica` (el informe queda en `app/build/reports/jacoco/coberturaLogica/html/index.html`).

## 6. APK firmado y llave

- El APK y el AAB firmados (`app-release.apk` y `app-release.aab`) y la llave `pagoflex.jks` se entregan en el ZIP de firma del AVA. Por seguridad, la llave y sus contraseñas no se suben al repositorio (están en `.gitignore`).
- La firma está configurada en `app/build.gradle.kts` (`signingConfigs`). Los datos se leen de un archivo `keystore.properties` en la carpeta raíz del proyecto, que tampoco se sube:

```properties
storeFile=C:/ruta/a/pagoflex.jks
storePassword=<contraseña del almacén>
keyAlias=<alias de la llave>
keyPassword=<contraseña de la llave>
```

- Con ese archivo, `.\gradlew assembleRelease` genera el APK firmado en `app/build/outputs/apk/release/` y `.\gradlew bundleRelease` genera el AAB en `app/build/outputs/bundle/release/`. Sin el archivo, el proyecto compila y se ejecuta igual.

![APK firmado y llave pagoflex.jks](capturas/firma.png)
