# ms-admin

Microservicio de administración de CORPALIV: **login, registro, recuperar clave, perfil (JWT), usuarios y roles**. Puerto **9093** · Base de datos MySQL `bd_admin`.
Swagger (documentación interactiva): http://localhost:9093/doc/swagger-ui.html

Es el **único** microservicio que *crea* (firma) tokens JWT. Los demás (`ms-contenidos`, `ms-catalogo`, `ms-vinculacion`) solo los *validan* con la misma clave secreta.

## Arquitectura (por capas)
```
cl.corpaliv.admin
├── model/        Entidades (tablas): Rol, Usuario. Enum RolSistema (los 4 roles)
├── dto/          Datos que entran y salen de la API: LoginRequest, LoginResponse, RegistroRequest, RecuperarRequest/Response, RestablecerRequest, PerfilRequest, UsuarioRequest, UsuarioResponse
├── repository/   Acceso a la base de datos (Spring Data JPA)
├── service/      AuthService (login), CuentaService (registro, recuperar clave, perfil), JwtService (crea el token), UsuarioService, RolService
├── controller/   Endpoints REST
├── exception/    Manejo de errores (404, 400, 401, 500) en JSON
├── config/       Seguridad (JWT, BCrypt) y Swagger
└── DataLoader    Roles y usuarios de ejemplo (solo si la BD está vacía)
```

## Endpoints
`🔓` = público · `🔑` = requiere token de cualquier rol · `🔒 ADMIN` = requiere token de un usuario con rol ADMIN (`Authorization: Bearer <token>`)

| Método y ruta | Acceso | Qué hace |
|---|---|---|
| `POST /auth/login` | 🔓 | Recibe `{correo, clave}`. Devuelve el token JWT o `401` |
| `POST /auth/registro` | 🔓 | Recibe `{nombre, correo, clave}`. Crea la cuenta con rol **COLABORADOR** (el rol no se puede elegir) y devuelve el token (`201`) |
| `POST /auth/recuperar` | 🔓 | Recibe `{correo}`. Genera un código de 6 dígitos. Responde lo mismo exista o no el correo |
| `POST /auth/restablecer` | 🔓 | Recibe `{correo, codigo, nuevaClave}`. Cambia la clave si el código es correcto y no venció |
| `GET /auth/perfil` | 🔑 | Datos de quien tiene la sesión (el correo sale del token) |
| `PUT /auth/perfil` | 🔑 | Recibe `{nombre, claveActual?, nuevaClave?}`. Modifica el nombre y, si se pide, la clave (exige la clave actual) |
| `GET /usuarios` | 🔒 ADMIN | Lista los usuarios (sin clave) |
| `GET /usuarios/{id}` | 🔒 ADMIN | Un usuario |
| `POST /usuarios` | 🔒 ADMIN | Crea un usuario (`201`) |
| `PUT /usuarios/{id}` | 🔒 ADMIN | Modifica (si no envías clave, se mantiene la actual) |
| `DELETE /usuarios/{id}` | 🔒 ADMIN | Elimina (`204`) |
| `GET /roles` | 🔒 ADMIN | Lista los roles (ADMIN, GESTOR, ANALISTA, COLABORADOR) |

Códigos: `200` ok · `201` creado · `204` eliminado · `400` datos inválidos · `401` login incorrecto o falta token · `403` token sin permiso (no es ADMIN) · `404` no existe.

## Usuarios de ejemplo (FICTICIOS, solo para probar)
| Correo | Clave | Rol |
|---|---|---|
| `gestor@ejemplo.cl` | `Gestor2026` | GESTOR (el mismo gestor de demostración de la app) |
| `admin@ejemplo.cl` | `Admin2026` | ADMIN |
| `analista@ejemplo.cl` | `Analista2026` | ANALISTA (solo lectura de solicitudes) |

El rol **COLABORADOR** no tiene cuenta de ejemplo: se obtiene con `POST /auth/registro`. Los roles y usuarios que falten se crean solos al iniciar, aunque la base de datos ya existiera.
## Cómo obtener un token y usarlo
1. Login (PowerShell, usa `curl.exe` para no confundirlo con el alias de PowerShell):
```
curl.exe -X POST http://localhost:9093/auth/login -H "Content-Type: application/json" -d "{\"correo\":\"gestor@ejemplo.cl\",\"clave\":\"Gestor2026\"}"
```
Responde algo así: `{"token":"eyJ...","tipo":"Bearer","expiraEnSegundos":28800,"nombre":"...","correo":"...","rol":"GESTOR"}`

2. Usar el token en un endpoint protegido de otro microservicio, por ejemplo crear un programa en `ms-contenidos`:
```
curl.exe http://localhost:9091/programas/admin -H "Authorization: Bearer <pega aquí el token>"
```
3. En **Swagger** (de cualquier microservicio): botón **Authorize** → pega el token (sin escribir `Bearer`).

## Reglas de negocio
- Las claves se guardan con **hash BCrypt** (nunca en texto) y la API **nunca devuelve** la clave ni el hash.
- El login responde siempre `Correo o clave incorrectos` (si el correo no existe, si la clave es mala o si el usuario está desactivado), para no dar pistas.
- El correo es único (se guarda en minúsculas y sin espacios). El rol debe existir.
- El token dura 8 horas (`jwt.expiracion-horas`) y lleva: `sub` (correo), `rol`, `nombre`.
- Roles: **ADMIN** administra usuarios y gestiona todo; **GESTOR** gestiona contenidos y solicitudes; **ANALISTA** solo lee las solicitudes y las listas `/admin`; **COLABORADOR** (se registra solo) únicamente ve y modifica su propia cuenta. Cada microservicio revisa el rol del token.
- El registro no recibe el rol: siempre crea un COLABORADOR. En el perfil tampoco se puede cambiar el correo ni el rol.
- Recuperar la clave: el código de 6 dígitos se guarda con hash, vence a los 15 minutos, se usa una sola vez y se anula tras 5 intentos fallidos. Si el **correo está configurado** (ver más abajo), el código se **envía por correo** a la persona. Con `recuperacion.mostrar-codigo=true` (modo demostración) la respuesta de `/auth/recuperar` además trae el código, para poder probar sin correo; con el correo configurado va en `false`.

### Configurar el correo (opcional)
El correo **no viene configurado** (y el servicio funciona igual, en modo demostración). Para activarlo:
1. Copiar `application-local.properties.example` con el nombre `application-local.properties` (en la carpeta `ms-admin`).
2. Completar ahí el servidor de correo, el usuario y la **clave de aplicación** (con Gmail: verificación en 2 pasos y "contraseñas de aplicaciones"). Cada persona escribe su propia clave en su computador.
3. Reiniciar `ms-admin`.

`application-local.properties` está en `.gitignore`: **nunca se sube a GitHub**. La clave no se escribe en el código ni en este README. También se puede usar variables de entorno (`SPRING_MAIL_HOST`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `RECUPERACION_MOSTRAR_CODIGO`). Si el envío falla, el error queda escrito en la consola del servicio y la respuesta a la persona es la misma (así no se revela qué correos existen).
- Si la clave actual no es correcta al cambiarla en el perfil, responde `400` (no `401`), para que la app no cierre la sesión.

## Seguridad
La clave con la que se firman los tokens es `jwt.secret` (en `application.properties`, o la variable de entorno `SECRET`).
Debe ser **idéntica en todos los microservicios**. Las claves y correos de ejemplo son solo para desarrollo.
