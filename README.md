<p align="center">
  <img src="https://raw.githubusercontent.com/domimoly/AplicacionCORPALIV/master/app/src/main/res/drawable/logo_corpaliv.png" width="320" alt="Logo de CORPALIV">
</p>

<h1 align="center">CORPALIV · Backend</h1>

<p align="center">
  Microservicios que dan servicio a la app móvil de inclusión social y laboral de CORPALIV.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java%2017-6A60AA?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17">
  <img src="https://img.shields.io/badge/Spring%20Boot-00A878?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/MySQL-FFC30D?style=for-the-badge&logo=mysql&logoColor=black" alt="MySQL">
  <img src="https://img.shields.io/badge/JWT-FF5FA2?style=for-the-badge&logo=jsonwebtokens&logoColor=white" alt="JWT">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/DSY1105-Desarrollo%20de%20Aplicaciones%20M%C3%B3viles-6A60AA?style=flat-square" alt="Asignatura">
  <img src="https://img.shields.io/badge/Duoc%20UC-Evaluaci%C3%B3n%20Parcial%204-FF5FA2?style=flat-square" alt="Evaluación">
  <img src="https://img.shields.io/badge/Datos-ficticios-00A878?style=flat-square" alt="Datos ficticios">
  <img src="https://img.shields.io/badge/Estado-MVP-FFC30D?style=flat-square&labelColor=555" alt="MVP">
</p>

---

## Índice

1. [Integrantes](#integrantes)
2. [¿De qué trata el proyecto?](#de-qué-trata-el-proyecto)
3. [Microservicios](#microservicios)
4. [Endpoints](#endpoints)
5. [Tecnologías usadas](#tecnologías-usadas)
6. [Requisitos](#requisitos)
7. [Cómo ejecutar el backend](#cómo-ejecutar-el-backend)
8. [Roles y privilegios](#roles-y-privilegios)
9. [Uso desde la app Android](#uso-desde-la-app-android)
10. [Pruebas unitarias](#pruebas-unitarias)
11. [Evidencia de trabajo colaborativo](#evidencia-de-trabajo-colaborativo)

---

## Integrantes

| Integrante | Rol |
|---|---|
| **Javiera Faundez** | Desarrollo de la app y del backend |
| **Dominga Ruiz** | Desarrollo de la app y del backend |

## ¿De qué trata el proyecto?

**CORPALIV (Alba Lab)** es una organización sin fines de lucro que trabaja por la inclusión social y laboral de personas con discapacidad múltiple.

Este repositorio contiene el **backend** de su app móvil: cuatro microservicios en **Spring Boot**, cada uno con su propia base de datos MySQL. La app Android está en otro repositorio: [AplicacionCORPALIV](https://github.com/domimoly/AplicacionCORPALIV).

> [!NOTE]
> Es un MVP (una primera versión), no un sistema listo para producción. Todos los datos son **ficticios**, de ejemplo.

> [!TIP]
> Dividimos los servicios **por área de negocio, no por tabla**: por ejemplo, `ms-contenidos` agrupa programas, historias e indicadores, que son contenido que el equipo publica.

## Microservicios

| Servicio | Puerto | Base de datos | Qué hace |
|---|---|---|---|
| `ms-admin` | 9093 | `bd_admin` | Login, registro, recuperar clave, perfil, usuarios y roles. Es el único que firma los tokens JWT |
| `ms-contenidos` | 9091 | `bd_contenidos` | Programas, historias e indicadores de impacto |
| `ms-vinculacion` | 9092 | `bd_vinculacion` | Solicitudes de colaboración, tipos y seguimiento |
| `ms-catalogo` | 9094 | `bd_catalogo` | Categorías, productos y servicios |

Cada servicio valida el token por su cuenta. La documentación de cada uno está en `http://localhost:<puerto>/doc/swagger-ui.html`.

## Endpoints

Los que dicen **token** requieren el encabezado `Authorization: Bearer <token>`.

![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) consulta ·
![POST](https://img.shields.io/badge/POST-6A60AA?style=flat-square) crea ·
![PUT](https://img.shields.io/badge/PUT-FFC30D?style=flat-square&labelColor=555) edita ·
![PATCH](https://img.shields.io/badge/PATCH-FF8A3D?style=flat-square) cambia una parte ·
![DELETE](https://img.shields.io/badge/DELETE-D81B60?style=flat-square) elimina

### ms-admin · puerto 9093

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| ![POST](https://img.shields.io/badge/POST-6A60AA?style=flat-square) | `/auth/login` | público | Entrega el token (correo y clave) |
| ![POST](https://img.shields.io/badge/POST-6A60AA?style=flat-square) | `/auth/registro` | público | Una persona crea su cuenta. El servidor siempre le da el rol COLABORADOR y devuelve el token |
| ![POST](https://img.shields.io/badge/POST-6A60AA?style=flat-square) | `/auth/recuperar` | público | Recuperar la clave, paso 1: genera un código de 6 dígitos (vence en 15 minutos) |
| ![POST](https://img.shields.io/badge/POST-6A60AA?style=flat-square) | `/auth/restablecer` | público | Recuperar la clave, paso 2: correo + código + clave nueva |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) ![PUT](https://img.shields.io/badge/PUT-FFC30D?style=flat-square&labelColor=555) | `/auth/perfil` | token (cualquier rol) | Ver y modificar el perfil propio (nombre y clave) |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) ![POST](https://img.shields.io/badge/POST-6A60AA?style=flat-square) | `/usuarios` | token de ADMIN | Lista y crea usuarios |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) ![PUT](https://img.shields.io/badge/PUT-FFC30D?style=flat-square&labelColor=555) ![DELETE](https://img.shields.io/badge/DELETE-D81B60?style=flat-square) | `/usuarios/{id}` | token de ADMIN | Consulta, edita y elimina un usuario |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/roles` | token de ADMIN | Lista de roles |

### ms-contenidos · puerto 9091

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/programas`, `/programas/{id}` | público | Programas publicados |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/historias`, `/historias/{id}` | público | Historias de impacto |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/indicadores`, `/indicadores/{id}` | público | Indicadores de impacto |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/programas/{id}/exists` | público | Lo usa ms-vinculacion |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/programas/admin`, `/historias/admin`, `/indicadores/admin` | token (ADMIN, GESTOR o ANALISTA) | Lista completa, incluye borradores |
| ![POST](https://img.shields.io/badge/POST-6A60AA?style=flat-square) | `/programas`, `/historias`, `/indicadores` | token (ADMIN o GESTOR) | Crear |
| ![PUT](https://img.shields.io/badge/PUT-FFC30D?style=flat-square&labelColor=555) ![DELETE](https://img.shields.io/badge/DELETE-D81B60?style=flat-square) | `/programas/{id}`, `/historias/{id}`, `/indicadores/{id}` | token (ADMIN o GESTOR) | Editar y eliminar |

### ms-vinculacion · puerto 9092

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| ![POST](https://img.shields.io/badge/POST-6A60AA?style=flat-square) | `/solicitudes` | público | Crea una solicitud y devuelve su código de seguimiento |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/solicitudes/seguimiento/{codigo}` | público | Estado de una solicitud (sin datos personales) |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/tipos-colaboracion` | público | Tipos de colaboración |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/solicitudes` (filtro opcional `?estado=`), `/solicitudes/{id}`, `/solicitudes/{id}/historial` | token (ADMIN, GESTOR o ANALISTA) | Consulta para el personal |
| ![PATCH](https://img.shields.io/badge/PATCH-FF8A3D?style=flat-square) | `/solicitudes/{id}/estado` | token (ADMIN o GESTOR) | Cambia el estado y deja el historial |
| ![DELETE](https://img.shields.io/badge/DELETE-D81B60?style=flat-square) | `/solicitudes/{id}` | token (ADMIN o GESTOR) | Elimina la solicitud y su historial |

### ms-catalogo · puerto 9094

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/productos`, `/productos/{id}`, `/categorias`, `/categorias/{id}` | público | Catálogo |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/productos/{id}/exists` | público | Lo usa ms-vinculacion |
| ![GET](https://img.shields.io/badge/GET-00A878?style=flat-square) | `/productos/admin` | token (ADMIN, GESTOR o ANALISTA) | Lista completa del catálogo |
| ![POST](https://img.shields.io/badge/POST-6A60AA?style=flat-square) | `/productos`, `/categorias` | token (ADMIN o GESTOR) | Crear |
| ![PUT](https://img.shields.io/badge/PUT-FFC30D?style=flat-square&labelColor=555) ![DELETE](https://img.shields.io/badge/DELETE-D81B60?style=flat-square) | `/productos/{id}`, `/categorias/{id}` | token (ADMIN o GESTOR) | Editar y eliminar |

## Tecnologías usadas

<p>
  <img src="https://img.shields.io/badge/Java%2017-6A60AA?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17">
  <img src="https://img.shields.io/badge/Spring%20Boot-00A878?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/Maven-FF5FA2?style=flat-square&logo=apachemaven&logoColor=white" alt="Maven">
  <img src="https://img.shields.io/badge/MySQL-FFC30D?style=flat-square&logo=mysql&logoColor=black" alt="MySQL">
  <img src="https://img.shields.io/badge/JWT-6A60AA?style=flat-square&logo=jsonwebtokens&logoColor=white" alt="JWT">
  <img src="https://img.shields.io/badge/Swagger-00A878?style=flat-square&logo=swagger&logoColor=white" alt="Swagger">
  <img src="https://img.shields.io/badge/JUnit%20%2B%20Mockito-FF5FA2?style=flat-square&logo=junit5&logoColor=white" alt="JUnit y Mockito">
</p>

## Requisitos

- **JDK 17** o superior y la variable `JAVA_HOME` apuntando a él (el proyecto está configurado para Java 17; también corre con Java 21).
- **MySQL** corriendo en `localhost:3306` (por ejemplo con XAMPP), usuario `root` sin clave. Si el tuyo es distinto, cambia el `application.properties` de cada servicio.
- **VS Code** con *Extension Pack for Java* y *Spring Boot Extension Pack*.

Cada carpeta es un proyecto Maven independiente (incluye `mvnw`, no hace falta instalar Maven). Las bases de datos y los datos de ejemplo se crean solos al iniciar.

## Cómo ejecutar el backend

1. Definir la clave de los tokens una sola vez en el computador (mínimo 32 caracteres) y abrir una terminal nueva. Si se usa `levantar-backend.bat` no hace falta, porque la crea solo:

```powershell
setx SECRET "escribe-aqui-una-clave-larga-y-propia"
```

   Después, abrir una terminal en la carpeta de cada servicio y ejecutar:

```bash
.\mvnw.cmd spring-boot:run        # Windows
./mvnw spring-boot:run            # Linux / Mac
```

   En Windows también se pueden encender los 4 de una vez haciendo doble clic en `levantar-backend.bat` (abre cada servicio en su propia ventana; necesita MySQL ya encendido).

2. Se pueden encender los 4 a la vez, porque cada uno usa su propio puerto. El orden recomendado es `ms-admin`, `ms-contenidos`, `ms-catalogo` y por último `ms-vinculacion`: este solo consulta a `ms-contenidos` y `ms-catalogo` (para comprobar que un programa o producto existe) cuando una solicitud trae un programa o un producto, y si ese servicio está apagado en ese momento responde 503.
3. Probar en Swagger o Postman (ver la sección siguiente): primero `POST /auth/login` en ms-admin y usar el token en los endpoints protegidos.

**Cuentas de prueba (ficticias, las crea `ms-admin` al iniciar):** `gestor@ejemplo.cl` / `Gestor2026` (GESTOR), `admin@ejemplo.cl` / `Admin2026` (ADMIN) y `analista@ejemplo.cl` / `Analista2026` (ANALISTA). Los roles y sus permisos están en [Roles y privilegios](#roles-y-privilegios).

> [!NOTE]
> Si ya tenías creada la base `bd_admin`, no hace falta borrarla: al iniciar, `ms-admin` agrega solo los roles ANALISTA y COLABORADOR, el usuario analista y las 3 columnas nuevas de recuperación de clave.

> [!WARNING]
> Si cambias de versión del proyecto y un servicio falla al iniciar por columnas antiguas, borra su base de datos en phpMyAdmin (por ejemplo `bd_contenidos`) y vuelve a ejecutarlo: se crea de nuevo sola.

### Probar los endpoints con Swagger o Postman

Cada servicio tiene su Swagger mientras está encendido:

| Servicio | Swagger |
|---|---|
| `ms-contenidos` | http://localhost:9091/doc/swagger-ui.html |
| `ms-vinculacion` | http://localhost:9092/doc/swagger-ui.html |
| `ms-admin` | http://localhost:9093/doc/swagger-ui.html |
| `ms-catalogo` | http://localhost:9094/doc/swagger-ui.html |

**Con Swagger:** los endpoints públicos se prueban con **Try it out**. Para los que piden token:

1. En `ms-admin`, `POST /auth/login` con `{"correo": "gestor@ejemplo.cl", "clave": "Gestor2026"}`.
2. Copiar el `token` de la respuesta.
3. Presionar **Authorize** y pegarlo **sin** escribir `Bearer`.

Los 4 servicios usan la misma clave secreta, así que el mismo token sirve en todos. Dura 8 horas; si responde 401, hay que volver a hacer el login.

**Con Postman:** hacer el mismo login (`POST http://localhost:9093/auth/login`, body `raw` en JSON). Después, en la pestaña **Authorization** elegir **Bearer Token** y pegar el token. Por ejemplo, para cambiar el estado de una solicitud: `PATCH http://localhost:9092/solicitudes/{id}/estado` con `{"estado": "EN_REVISION", "observacion": "Estamos revisando tu solicitud"}`.

**Cómo se reflejan los cambios:**

| Si se cambia... | Qué hacer |
|---|---|
| Código de un microservicio | Reiniciar ese servicio (no tiene recarga automática). Al volver a subir, Swagger muestra los endpoints nuevos. Un campo nuevo en una entidad crea su columna solo (`ddl-auto=update`). |
| Código de la app | Volver a presionar **Run** en Android Studio. |
| Ver el dato guardado | Abrir phpMyAdmin (XAMPP) y revisar la base del servicio, por ejemplo `bd_vinculacion`, tabla `solicitud_colaboracion`. |

## Roles y privilegios

El sistema tiene **4 roles**. `ms-admin` guarda el rol en el token JWT (dato `rol`) y **cada microservicio lo revisa por su cuenta** con `hasAnyRole(...)` en su `SecurityConfig`. Token válido pero rol sin permiso → **403**. Token ausente o vencido → **401**.

| Privilegio | ADMIN | GESTOR | ANALISTA | COLABORADOR |
|---|:---:|:---:|:---:|:---:|
| Cómo se obtiene la cuenta | cuenta de ejemplo | cuenta de ejemplo | cuenta de ejemplo | **se registra** con `POST /auth/registro` |
| Ver solicitudes (`GET /solicitudes`, detalle e historial) | ✅ | ✅ | ✅ | ❌ |
| Cambiar el estado (`PATCH /solicitudes/{id}/estado`) | ✅ | ✅ | ❌ | ❌ |
| Eliminar una solicitud (`DELETE /solicitudes/{id}`) | ✅ | ✅ | ❌ | ❌ |
| Ver las listas completas `/admin` (con borradores) | ✅ | ✅ | ✅ | ❌ |
| Crear, editar y eliminar contenidos y productos | ✅ | ✅ | ❌ | ❌ |
| Administrar usuarios y roles (`/usuarios`, `/roles`) | ✅ | ❌ | ❌ | ❌ |
| Ver y modificar su perfil (`/auth/perfil`) | ✅ | ✅ | ✅ | ✅ |

- **Registro seguro:** `POST /auth/registro` no recibe el rol: el servidor siempre crea la cuenta como COLABORADOR (el rol de menos permisos). Así nadie puede registrarse como administrador.
- **Recuperar la clave (2 pasos):** `POST /auth/recuperar` genera un código de 6 dígitos y `POST /auth/restablecer` lo usa para cambiar la clave. El código se guarda con hash BCrypt, vence a los 15 minutos, sirve una sola vez y se anula después de 5 intentos equivocados. La respuesta del paso 1 es la misma exista o no el correo.
- **Envío por correo (opcional):** si se configura el correo en `ms-admin/application-local.properties` (archivo local que **no se sube a GitHub**; hay un ejemplo en `application-local.properties.example`), el código se envía al correo de la persona y `recuperacion.mostrar-codigo` se pone en `false`.
- **Modo demostración:** si el correo no está configurado, con `recuperacion.mostrar-codigo=true` (en `ms-admin/src/main/resources/application.properties`) la respuesta incluye el código para poder probar el flujo sin correo.
- **Cómo probarlo en Swagger:** hacer login con `analista@ejemplo.cl`, autorizar con el token y probar `PATCH /solicitudes/{id}/estado` en `ms-vinculacion`: responde **403**. Con `gestor@ejemplo.cl` la misma petición responde 200.

### Programación orientada a objetos en el backend

| Concepto | Dónde está |
|---|---|
| Herencia | `BadRequestException`, `ResourceNotFoundException` y `UnauthorizedException` heredan de `RuntimeException` |
| Interfaces | Los repositorios extienden `JpaRepository` y `DataLoader` implementa `CommandLineRunner` |
| Enum | `RolSistema` (ADMIN, GESTOR, ANALISTA, COLABORADOR) concentra los nombres y descripciones de los roles |
| Encapsulamiento | Las entidades no salen de la API: se usan DTO (`UsuarioResponse`, `LoginResponse`...) que no incluyen la clave ni su hash |

## Uso desde la app Android

- El **login**, el **registro** y la **recuperación de la clave** se hacen en `ms-admin` (`POST /auth/login`, `/auth/registro`, `/auth/recuperar` y `/auth/restablecer`); el perfil se modifica con `PUT /auth/perfil`. Login y registro devuelven un token JWT con el rol. Solo `ms-admin` firma los tokens; cada servicio los valida por su cuenta.
- Las **solicitudes** y los mensajes de contacto se envían a `ms-vinculacion` (`POST /solicitudes`, público) y se consultan con su código en `GET /solicitudes/seguimiento/{codigo}`.
- Programas, historias e indicadores se leen de `ms-contenidos`, y productos y categorías de `ms-catalogo` (`GET` públicos).
- El emulador de Android llama al computador con la dirección `10.0.2.2` (por ejemplo `http://10.0.2.2:9092`).

## Pruebas unitarias

Para ejecutar las pruebas de un servicio, desde su carpeta:

```bash
.\mvnw.cmd test
```

Cada servicio tiene además su propio `README.md` con los endpoints y cómo probarlos. Hay **126 pruebas en 18 archivos**; las del registro, la recuperación de la clave y el perfil están en `ms-admin` (`CuentaServiceTest` y `CuentaControllerTest`).

## Evidencia de trabajo colaborativo

Los commits de cada integrante se pueden revisar en el historial de GitHub (pestaña **Commits**) o con este comando dentro del repositorio:

```bash
git shortlog -sn --all
```

Commits por persona al momento de escribir esta sección:

| Repositorio | Dominga Ruiz | Javiera Faundez |
|---|:---:|:---:|
| [AplicacionCORPALIVBackend](https://github.com/domimoly/AplicacionCORPALIVBackend) (backend) | 9 | 0 |
| [AplicacionCORPALIV](https://github.com/domimoly/AplicacionCORPALIV) (app) | 43 | 1 |

El tablero de Trello del proyecto es [CORPALIV - DSY1105](https://trello.com/b/0xajfhos/corpaliv-dsy1105).

---

<p align="center">
  <sub>Proyecto académico · DSY1105 · Duoc UC · Todos los datos son ficticios</sub>
</p>
