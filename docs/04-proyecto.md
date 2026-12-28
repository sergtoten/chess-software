# 04 · Estructura del proyecto

Repositorio: `chess-software` (Java 27, Maven multimódulo, arquitectura hexagonal). Rama principal = versión final evaluable.

## Módulos
| Módulo | Contenido |
|---|---|
| `game-service` (antes `game-store`) | Dominio de ajedrez, casos de uso, puertos, adaptadores (FEN, ficheros, Javalin) y tests actuales |
| `login-service` (renombrado desde `login-store`, commit `da4e0d5`) | Autenticación contra MySQL (tablas `users` + `credentials`, al final): esqueleto del profesor con `LoginUseCase`, puertos y adaptadores vacíos; `LdapSessionHandler` se sustituirá por un adaptador MySQL |
| `register-service` | Nuevo (`da4e0d5`), vacío. Alta de usuarios: inserta en `users` y `credentials` (MySQL) en una transacción, contraseña con bcrypt/Argon2 |
| `player-service` | Nuevo (`da4e0d5`), vacío. **Papel en revisión (25 nov):** quitarlo o dejarlo como lector de `users` (búsqueda y perfil público) |
| `analytics-service` | Nuevo (24 nov), vacío. Data lake + marts (Kappa), ver 03 |
| `backend` | Solo `pom.xml` por ahora. **Decidido: será el API Gateway** (ver "Despliegue con Docker") |
| `frontend` (renombrado desde `fronted`) | Solo `pom.xml` |

Decisión de diseño: **no hay `pom.xml` raíz a propósito**. El profesor no quiere una app monolítica, así que cada módulo es independiente y tiene su propio `pom.xml` (se compila y ejecuta módulo a módulo). La referencia a `$PROJECT_DIR$/pom.xml` en `.idea/misc.xml` es un resto antiguo. Existe una carpeta `games/` vacía en la raíz (destino de `FileGameStore`).

## Paquetes de `game-service` (`software.ulpgc.chess`)
- `application.model`: `Board`, `CastlingRight`, `Game` (vacío), `Move`, `Position`, `State`.
- `application.model.board`: `Color`, `File`, `Piece`, `Rank`, `Square`.
- `application.domain.service`: `MoveGenerate`, `PawnMoveGenerate`, `CastlingMoveGenerator`, `GameRules`, `MoveApplier`.
- `application.domain.IllegalMoveException`.
- `application.UseCase` (profesor): `Output execute(Input)`.
- `application.usecases`: `CreateGameUseCase`, `RetrieveGameUseCase`, `UpdateGameUseCase` (sin implementar).
- `application.ports`: `GameStore` (profesor); `ports.deserializer`: `BoardDeserializer`, `GameDeserializer`, `PositionDeserializer`, `StateDeserializer`; `ports.serializer`: `BoardSerializer`, `PositionSerializer`, `StateSerializer`.
- `infrastructure.adapters`: `JavalinContextInput` (stub); `deserializer` (`FenBoard/Position/StateDeserializer`), `serializer` (`FenBoard/Position/StateSerializer`), `persistence.FileGameStore`.
- `Main` vacío.

## Paquetes de `login-store`
`application.UseCase` (`void execute()`), `application.domain.model.User` (vacío), `application.ports` (`LoginDialog`, `ErrorDialog`, `SessionHandler`, `UserSerializer`), `application.usecases.LoginUseCase`, `infrastructure.adapters` (`LdapSessionHandler`, `WebLoginDialog`, `WebErrorDialog`, `JsonUserSerializer`, todos stubs).

## Flujo del dominio
`MoveApplier.applyMove(position, move[, promotion])` → `GameRules.legalMoves(board, turn, state)` (= `MoveGenerate` + `CastlingMoveGenerator`, filtrado por seguridad del rey) → `Board.move` / `Board.promote` → nuevo `State` → nueva `Position`.

## Tests
`game-service/src/test/java/tests/`: `fenDeserializerTest`, `fenSerializerTest`, `modelTest/BoardTest`, `serviceTest/{CastlingMoveGeneratorTest, GameRulesTest, MoveApplierIllegalMoveTest, MoveApplierTest, MoveGenerateTest}`.

## Arquitectura objetivo
- Sistema: frontend ⇄ (contrato HTTP/WebSocket documentado) ⇄ backend (gateway) ⇄ `game-service` (ficheros) / `login-service` y `register-service` (⇄ MySQL) / `analytics-service` (ficheros). Todo en contenedores Docker (ver "Despliegue con Docker").
- Persistencia actual del esqueleto: ficheros JSON en `games/` vía `FileGameStore` (puerto `GameStore`).
- Backend hexagonal: dominio y casos de uso en el centro; puertos definidos por la aplicación; adaptadores HTTP/WebSocket y de persistencia.
- Frontend hexagonal ligera: UI (adaptador de entrada) → casos de uso de interacción → puerto de servicio → adaptador HTTP/WebSocket (sustituible por mock).
- Modelo mínimo: usuario, sala/partida, movimiento, estado, resultado.

## Despliegue con Docker (decidido el 23 nov, pendiente de hacer)
Objetivo: arrancar todo el sistema mediante contenedores, **un contenedor por pieza**, agrupados en un único `compose.yaml` en la raíz (nombre recomendado hoy; `docker-compose.yml` también vale) (`docker compose up`). No contradice "sin `pom.xml` raíz": cada módulo se sigue compilando solo y tiene su propio `Dockerfile`.

| Contenedor | Tipo | Papel |
|---|---|---|
| `game-service` | Microservicio de dominio | Partidas y salas: dominio de ajedrez, casos de uso, API HTTP (Javalin), persistencia en `games/` |
| `login-service` | Microservicio de dominio | Autenticación: `LoginUseCase` + adaptador MySQL de `SessionHandler`; comprueba el hash. Usuario de MySQL `login` con `SELECT` en `users` y `credentials` |
| `register-service` | Microservicio de dominio | Alta de usuarios: inserta `users` + `credentials` en una transacción. Usuario de MySQL `register` con `INSERT` en las dos |
| `mysql` | Servicio de infraestructura | Imagen oficial `mysql:8.4`. Base de autenticación compartida (passwd/shadow). Esquema, usuarios y `GRANT` creados por el script de `mysql/init/`. Volumen con nombre para los datos; credenciales por variables de entorno |
| `analytics-service` | Microservicio | Ingesta de eventos, data lake y marts en ficheros (volumen propio) |
| `player-service` | En revisión | Si se mantiene: lector de `users` (`SELECT` solo en `users`) para búsqueda y perfil público |
| `backend` | **API Gateway / BFF** (servicio de borde, sin dominio) | Único punto de entrada del frontend: enruta a los servicios y comprueba la sesión |
| `frontend` | Cliente web (**no** es microservicio) | Contenedor con un servidor estático (p. ej. nginx) que sirve la app web; solo habla con `backend` |

Flujo de usuarios: registro: frontend → `backend` → `register-service` → MySQL; login: frontend → `backend` → `login-service` → MySQL. LDAP descartado el 25 nov (ver 03).

### Estructura de carpetas para Docker (decidida el 25 nov)
```
chess-software/
├── compose.yaml              # todos los contenedores (game, login, register, analytics, backend, frontend, mysql)
├── .env.example              # variables de ejemplo, versionado
├── .env                      # valores reales, en el .gitignore
├── mysql/
│   └── init/                 # se monta en /docker-entrypoint-initdb.d (solo se ejecuta con el volumen vacío)
│       ├── 01-auth-schema.sql       # tablas users, credentials y sessions
│       ├── 02-analytics-schema.sql  # base analytics y sus tablas
│       └── 03-accounts.sh           # cuentas register/login/analytics y sus GRANT
├── game-service/   (pom.xml, Dockerfile, src/)
├── login-service/  (pom.xml, Dockerfile, src/)
├── register-service/ (pom.xml, Dockerfile, src/)
├── analytics-service/ (pom.xml, Dockerfile, src/)
├── backend/        (pom.xml, Dockerfile, src/)
└── frontend/       (Dockerfile, ...)
```
- `mysql/` va en la raíz porque es infraestructura compartida por dos servicios y no es un módulo Java: no pertenece a ninguno de los dos. Solo contiene scripts `.sql` (sin datos).
- Los **datos** de MySQL no van en el repo: volumen con nombre en el compose (p. ej. `mysql-data`). Igual para partidas (`games/`) y `analytics-service/data/`.
- Las contraseñas de los usuarios de MySQL en los scripts: usar variables o valores de prueba documentados; nunca credenciales reales.
- Ojo: los scripts de `init/` solo se ejecutan la primera vez; para cambiar el esquema hay que borrar el volumen (`docker compose down -v`) en desarrollo.

Puntos a tener en cuenta:
- **Volumen** para `games/` (y `games/rooms/`), para que las partidas se conserven al reiniciar o recrear el contenedor (lo pide la verificación del enunciado).
- **Configuración por variables de entorno**: puertos, ruta de datos, URL de los otros servicios y de MySQL (URL, usuario, contraseña). Hoy `Main` tiene fijos `8080` y `"games"` → sacarlos a variables con valor por defecto.
- Red común de compose: los servicios se llaman por nombre (`http://game-service:8080`); solo `frontend` (y quizá `backend`) publican puerto al host.
- Imagen de Java 27: comprobar que hay imagen base oficial (p. ej. Temurin 27); si no, compilación multietapa con Maven.
- Sin credenciales reales en el repo: usuario de prueba en el script de `mysql/init/` y credenciales de MySQL en `.env` (ignorado).
- README: diagrama de contenedores como "arquitectura de sistemas"; el "backend" del enunciado = `backend` (gateway) + servicios; hexagonal interna en cada servicio; justificar la BD compartida y el descarte de LDAP.

## Reglas del repo
- `.gitignore` para Java/IntelliJ; sin `target`, `out`, `build`, `bin`, `.class`, `.jar`, `.war`, `.zip`, `.exe`.
- Sin rutas absolutas, credenciales ni bases de datos con datos personales.
- Incluir `pom.xml`, `src`, `README.md`.
- `docs/` y `CLAUDE.md` **se versionan** (lo pide el profesor, 26 dic; ver 03-reglas-y-decisiones).
