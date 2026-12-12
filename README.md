# chess-software

Proyecto de Ingeniería de Software II (GII, ULPGC).

## Objetivo

El objetivo de este proyecto es desarrollar un sistema para jugar al ajedrez entre dos personas a través del navegador.
Cada jugador tiene una cuenta. Uno crea una sala y recibe un código de seis caracteres; el otro lo introduce para
unirse y la partida empieza. El backend valida cada movimiento según las reglas implementadas y guarda la partida
(jugadores, movimientos, estado y fechas) para poder consultarla después.

Reglas implementadas: movimiento de todas las piezas, enroque, promoción, comer al paso, jaque, jaque mate, ahogado
y reclamación de tablas por la regla de los 50 movimientos. Una partida también termina por rendición, por desconexión de un jugador y por inactividad.

El sistema está dividido en piezas independientes con contratos explícitos entre ellas:

- **Frontend**: aplicación web en HTML y JavaScript (módulos ES, sin framework), servida por nginx.
- **nginx**: además de servir la web, actúa de pasarela. Reparte las peticiones a cada servicio y comprueba la
  sesión del jugador antes de dejarlas pasar a `game-service` y `analytics-service`.
- **game-service**: microservicio con Javalin que gestiona salas, partidas y reglas, con persistencia
  en ficheros JSON. Publica un evento por cada cambio relevante de una partida.
- **register-service** y **login-service**: alta de usuarios e inicio de sesión sobre una base de datos MySQL,
  con una cuenta de MySQL por servicio y permisos mínimos. Las contraseñas se guardan con bcrypt.
- **analytics-service**: los eventos de `game-service` se guardan como un registro de
  solo añadir (*data lake*, ficheros JSONL) y este servicio los proyecta a tablas MySQL para ofrecer el historial
  de partidas y las estadísticas de cada jugador.

Tanto el backend como el frontend siguen una arquitectura hexagonal proporcionada a su alcance: dominio y casos de
uso en el centro, puertos definidos por la aplicación y adaptadores para HTTP, persistencia e interfaz.
Todo el sistema se levanta con Docker Compose. Por último, como idea propia, el proyecto incluye un lanzador (start.cmd) 
que construye y arranca todo el sistema con un doble clic.
## Cómo compilar y ejecutar

**Requisito:** Docker Desktop (o Docker con Compose v2) en marcha. No hace falta instalar Java, Maven ni Node.js:
los servicios se compilan dentro de Docker.

### Arranque con el lanzador (Windows)

Doble clic en **`start.cmd`** desde el Explorador de archivos. El lanzador:

1. Comprueba que Docker responde.
2. Crea el fichero `.env` a partir de `.env.example` si no existe (con contraseñas de ejemplo, válidas para uso local).
3. Construye y arranca todos los contenedores.
4. Espera a que la web responda y abre **http://localhost:8000** en el navegador.

La primera vez tarda unos minutos, porque compila los cuatro servicios Java y pasa sus tests. Las siguientes
veces usa la caché y arranca en unos segundos. Se puede ejecutar tantas veces como se quiera: levanta lo que falte y
deja como está lo que ya funciona.

Para parar, doble clic en **`stop.cmd`** desde el Explorador de archivos. Se eliminan los contenedores, pero las partidas, los usuarios y el
historial se conservan.

### Arranque manual (cualquier sistema)

```bash
cp .env.example .env          # en PowerShell: Copy-Item .env.example .env
docker compose up -d --build --wait
```

Después, abrir **http://localhost:8000**. Para parar: `docker compose down`.

> `docker compose down -v` borra también los volúmenes, es decir, las partidas, los usuarios y el historial.

### Probar una partida entre dos jugadores

1. Abrir http://localhost:8000 y crear una cuenta (usuario de 3 a 30 caracteres entre letras, números, `_`, `.` y
   `-`; contraseña de 8 caracteres mínimo y un máximo de 72 bytes).
2. Crear una sala: aparece un código de seis caracteres.
3. En otra pestaña o ventana privada, crear una segunda cuenta e introducir el código para unirse. Cada pestaña
   guarda su propia sesión, así que pueden jugar dos cuentas distintas a la vez.
4. Mover piezas. En el lobby, "Mis partidas" muestra el historial y las estadísticas, y permite reabrir una partida.

## Servicios y puertos

| Servicio | Acceso desde el equipo | Notas |
|---|---|---|
| Web y API (nginx) | http://localhost:8000 | Única entrada del sistema; la API cuelga de `/api/` |
| MySQL | `127.0.0.1:3306` | Solo accesible desde el propio equipo |
| Adminer | http://localhost:8081 | Cliente web de MySQL, solo para depurar |
| `game-service`, `login-service`, `register-service`, `analytics-service` | no publicados | Solo se alcanzan a través de nginx, dentro de la red de Docker |

## Configuración y datos

- Las contraseñas de MySQL se leen del fichero `.env`, que no se versiona. `.env.example` trae valores de ejemplo
  (`cambiame`): sirven para probar en local, pero hay que cambiarlos en cualquier otro uso. Si ya existe el volumen
  de MySQL, cambiarlas no tiene efecto hasta borrarlo con `docker compose down -v`.
- Los datos se guardan en volúmenes de Docker: `games-data` (partidas), `mysql_data` (usuarios, sesiones y marts) y
  `datalake-data` (eventos). Sobreviven a `stop.cmd`, a `docker compose down` y a reiniciar el equipo.
- Los registros de cada servicio se escriben en la carpeta `logs/` del proyecto.

## Tests

No hay `pom.xml` raíz a propósito: cada módulo es independiente y se compila y prueba por separado (JDK 27 y Maven).

```bash
mvn -f game-service/pom.xml test
mvn -f login-service/pom.xml test
mvn -f register-service/pom.xml test
mvn -f analytics-service/pom.xml test
cd frontend && npm test
```

Los tests de los servicios Java también se ejecutan al construir sus imágenes de Docker.

## Dependencias y versión de JDK

### Versión de JDK

- JDK 27

### Dependencias

- **Java**: Javalin 7.2.4, Gson 2.15.0, Logback 1.5.18 (registros), MySQL Connector/J 26.10.0 y bcrypt 0.10.2
  (`login-service`, `register-service` y `analytics-service` usan MySQL; bcrypt solo los dos primeros),
  JUnit Jupiter 6.1.3 y AssertJ 3.27.7 (tests).
- **Frontend**: ninguna. JavaScript nativo; los tests usan el ejecutor de Node.js (`node --test`), sin paquetes.
- **Docker**: `maven:3-eclipse-temurin-27` (compilación), `eclipse-temurin:27-jre` (ejecución de los servicios),
  `nginx:stable`, `mysql:8.4` y `adminer`.

## Estructura de la entrega

```
chess-software/
├── start.cmd, start.ps1        Lanzador de Windows (arranca todo y abre el navegador)
├── stop.cmd, stop.ps1          Para el sistema conservando los datos
├── docker-compose.yaml         Define todos los contenedores, la red y los volúmenes
├── .env.example                Variables de ejemplo (el .env real no se versiona)
├── mysql/init/                 Scripts que crean las bases de datos y las cuentas de MySQL
│   ├── 01-schema.sql           Tablas users, credentials y sessions
│   ├── 02-users.sh             Cuentas de register-service y login-service con permisos mínimos
│   └── 03-analytics.sh         Base analytics y cuenta de analytics-service
├── frontend/
│   ├── public/                 Aplicación web que sirve nginx (index.html, css/, js/)
│   ├── test/                   Tests del frontend
│   ├── nginx.conf              Configuración de nginx: web y pasarela hacia los servicios
│   └── package.json            Solo declara los módulos ES y el comando de los tests
├── game-service/               Salas, partidas y reglas del ajedrez
├── login-service/              Inicio y cierre de sesión
├── register-service/           Alta de usuarios
└── analytics-service/          Historial y estadísticas a partir del data lake
```

Los cuatro servicios Java comparten la misma disposición interna, todas siguen una arquitectura hexagonal:

```
<servicio>/
├── pom.xml
├── Dockerfile
└── src/
    ├── main/java/software/ulpgc/chess/
    │   ├── Main.java           Arranque: crea las piezas, las conecta y publica las rutas
    │   ├── application/        Dominio y casos de uso (sin frameworks)
    │   └── infrastructure/     Adaptadores: HTTP, MySQL, ficheros, bcrypt, reloj...
    ├── main/resources/         Configuración de logging (logback.xml)
    └── test/java/tests/        Tests, agrupados por capa
```

### Módulos y clases principales

| Módulo | Responsabilidad | Clases principales |
|---|---|---|
| `game-service` | Salas, partidas, reglas y eventos | **Modelo**: `Game`, `Position`, `Board`, `Move`. **Reglas**: `GameRules`, `MoveApplier`, `MoveGenerate`, `CastlingMoveGenerator`, `EnPassantMoveGenerator`. **Casos de uso**: `CreateGameUseCase`, `JoinGameUseCase`, `RetrieveGameUseCase`, `UpdateGameUseCase`, `LegalMovesUseCase`, `ResignGameUseCase`, `ClaimDrawUseCase`. **Plazos**: `DisconnectionPolicy`, `InactivityPolicy`, `GameExpiry`. **Persistencia**: `FileGameStore`, `FileRoomIndex`. **Eventos**: `GameEventPublisher`, `DataLakeGameEventListener` |
| `login-service` | Sesiones | `LoginUseCase`, `LogoutUseCase`, `VerifySessionUseCase`, `Session`; adaptadores `MySqlCredentialStore`, `MySqlSessionStore`, `BCryptPasswordVerifier`, `SecureRandomTokenGenerator` |
| `register-service` | Alta de usuarios | `RegisterUserUseCase`, `User`; adaptadores `MySqlUserStore`, `BCryptPasswordHasher` |
| `analytics-service` | Historial y estadísticas | `MartProjector`, `GetHistoryUseCase`, `GetStatsUseCase`, `MartProjection`; adaptadores `FileEventLog`, `MySqlAnalyticsStore` |
| `frontend` | Interfaz web | `GameSession`, `GameService` (puerto), `HttpGameService`, `BoardView`; casos de uso en `application/` |

### Dónde está cada cosa

- **Reglas del ajedrez**: `game-service/.../application/domain/service/`
- **Modelo del dominio**: `game-service/.../application/model/`
- **Casos de uso**: `<servicio>/.../application/usecases/`
- **Puertos**: `<servicio>/.../application/ports/`
- **Adaptadores** (HTTP, bases de datos, ficheros...): `<servicio>/.../infrastructure/adapters/`
- **Tests de los servicios**: `<servicio>/src/test/java/tests/`, en subcarpetas por capa (`modelTest`,
  `serviceTest`, `usecaseTest`...)
- **Código del frontend**: `frontend/public/js/`, dividido en `ports/`, `application/`, `adapters/` y `ui/`
- **Tests del frontend**: `frontend/test/`

La carpeta `logs/` se crea al ejecutar el sistema y no está versionada, igual que `target/` y el fichero `.env`.

## Arquitectura hexagonal del backend

Cada servicio Java separa su código en dos capas con una única regla: **las dependencias apuntan hacia dentro**.

- **`application`** contiene el dominio, los casos de uso y los puertos. No conoce ningún framework, ni HTTP, ni
  bases de datos, ni ficheros.
- **`infrastructure`** contiene los adaptadores, que implementan los puertos o traducen el mundo exterior (HTTP,
  MySQL, ficheros, bcrypt, reloj) a lo que entiende la aplicación.
- **`Main`** (con `Settings` y `Assembly`) es el único sitio donde se crean los adaptadores y se conectan con los
  casos de uso.

```mermaid
flowchart LR
    http["Adaptador de entrada: Javalin"] --> uc
    subgraph app["application"]
        uc["Casos de uso"] --> dom["Modelo y reglas del dominio"]
        uc --> ports["Puertos"]
    end
    adapters["Adaptadores de salida: ficheros, JSON, FEN, reloj"] -.->|implementan| ports
```

### `game-service` en detalle

| Capa | Paquete | Contenido |
|---|---|---|
| Modelo | `application.model.board`, `.position`, `.game`, `.event` | `Board`, `Square`, `Piece`, `Position`, `State`, `Move`, `Game`, `GameStatus`, `GameResult`, `Player`, `PlayedMove`, y los eventos `GameCreated`, `PlayerJoined`, `MoveMade` y `GameFinished` |
| Servicios de dominio | `application.domain.service` | Reglas: `GameRules`, `MoveApplier`, `MoveGenerate`, `PawnMoveGenerate`, `CastlingMoveGenerator`, `EnPassantMoveGenerator`. Plazos: `DisconnectionPolicy`, `InactivityPolicy`, `GameExpiry`. `GamePlayer` |
| Casos de uso | `application.usecases` | `CreateGameUseCase`, `JoinGameUseCase`, `RetrieveGameUseCase`, `UpdateGameUseCase`, `LegalMovesUseCase`, `ResignGameUseCase`, `ClaimDrawUseCase` |
| Apoyo a los casos de uso | `application.usecases.input` y `.support` | Lectores y validación de la entrada (`GameIdReader`, `PlayerReader`, `MoveReader`, `RoomCodeReader`) y utilidades (`GameLoader`, `GameSaver`, `Failure`, `UseCaseOutput`) |
| Puertos | `application.ports` | Interfaces definidas por la aplicación (tabla siguiente) |
| Adaptadores | `infrastructure.adapters` | Implementaciones de los puertos y adaptador de entrada HTTP |
| Composición | `Main`, `Settings`, `Assembly` | Lee la configuración y construye el sistema |

El modelo no importa nada de los servicios de dominio, de los puertos ni de la infraestructura; los servicios de
dominio solo dependen del modelo; y los casos de uso dependen del modelo, de los servicios y de los puertos, pero
nunca de Javalin.

### Puertos y adaptadores

| Puerto (`application.ports`) | Adaptador (`infrastructure.adapters`) | Para qué |
|---|---|---|
| `UseCase.Input` (entrada) | `JavalinContextInput` | Traduce una petición HTTP a los parámetros que entiende el caso de uso |
| `GameStore` | `FileGameStore` | Guardar y recuperar el texto de una partida por id |
| `RoomIndex` | `FileRoomIndex` | Asociar un código de sala a una partida |
| `PresenceTracker` | `FilePresenceTracker` | Anotar la última señal de cada jugador |
| `GameSerializer`, `GameDeserializer` | `GameJsonSerializer`, `GameJsonDeserializer` | Convertir una `Game` a JSON y viceversa |
| `PositionSerializer`, `BoardSerializer`, `StateSerializer` y sus deserializadores | `FenPositionSerializer`, `FenBoardSerializer`, `FenStateSerializer` y sus deserializadores | Notación FEN de la posición |
| `MovesSerializer` | `MovesJsonSerializer` | Lista de movimientos legales en JSON |
| `GameEventListener` | `LoggingGameEventListener`, `DataLakeGameEventListener` | Reaccionar a los eventos de una partida |
| `Clock` | `SystemClock` | Hora actual |
| `ColorPicker` | `RandomColorPicker` | Color del creador de la sala |
| `CodeGenerator` | `RandomRoomCodeGenerator` | Código de sala |

Los símbolos de la notación FEN y del formato UCI solo existen en los adaptadores. El dominio trabaja con sus
propios tipos.

### Frontera con HTTP

Cada caso de uso implementa la interfaz `UseCase`: recibe un `Input` (una función que devuelve un parámetro por
nombre) y devuelve un `Output` (código de estado y cuerpo en bytes). El caso de uso no sabe que existe HTTP.
`JavalinContextInput` construye el `Input` a partir de la petición y `Main` convierte el `Output` en la respuesta.
La validación de lo que manda el usuario (identificadores, jugador, movimientos) se hace en los casos de uso y en
los lectores de entrada, no en el modelo.

### Patrón Observer

`GameEventPublisher` es el sujeto. Cada caso de uso, y `GameLoader` cuando una partida termina por desconexión o
inactividad, publica un evento después de guardar. Los observadores implementan `GameEventListener`: uno escribe el
evento en el log y otro lo añade al data lake. 

### Sustituir un adaptador por un doble de prueba

Los tests de los casos de uso no usan ficheros: `InMemoryGameStore`, `InMemoryRoomIndex` e
`InMemoryPresenceTracker` implementan los puertos en memoria, y el reloj, el color y el código se pasan como
funciones. Así se prueba cada caso de uso con el servicio real de reglas sin tocar el sistema de ficheros.

### Los demás servicios

`login-service`, `register-service` y `analytics-service` siguen la misma disposición.

| Servicio | Casos de uso | Puertos | Adaptadores de salida |
|---|---|---|---|
| `login-service` | `LoginUseCase`, `LogoutUseCase`, `VerifySessionUseCase` | `CredentialStore`, `SessionStore`, `UserDirectory`, `PasswordVerifier`, `TokenGenerator`, `Clock` | `MySqlCredentialStore`, `MySqlSessionStore`, `MySqlUserDirectory`, `BCryptPasswordVerifier`, `SecureRandomTokenGenerator`, `SystemClock` |
| `register-service` | `RegisterUserUseCase` | `UserStore`, `PasswordHasher`, `Clock` | `MySqlUserStore`, `BCryptPasswordHasher`, `SystemClock` |
| `analytics-service` | `MartProjector`, `GetHistoryUseCase`, `GetStatsUseCase` | `EventLog`, `AnalyticsStore`, `UserDirectory`, `MartSerializer` | `FileEventLog`, `MySqlAnalyticsStore`, `MySqlUserDirectory`, `MartJsonSerializer` |

## Arquitectura hexagonal ligera del frontend

El frontend aplica la misma idea con menos piezas: la interfaz es el adaptador de entrada, los casos de uso están en
el centro y la comunicación con el backend queda detrás de puertos.

```mermaid
flowchart LR
    ui["ui: pantallas y tablero"] --> uc["application: casos de uso y GameSession"]
    uc --> ports["ports: GameService, AuthService, HistoryService, SessionStorage"]
    http["adapters/http: fetch"] -.->|implementa| ports
    fake["adapters/fake: dobles en memoria"] -.->|implementa| ports
    storage["adapters/storage: sessionStorage"] -.->|implementa| ports
```

| Carpeta (`frontend/public/js/`) | Papel | Contenido |
|---|---|---|
| `ui/` | Adaptador de entrada: pantallas y eventos del navegador | `App`; `auth/` (`AuthScreen`); `lobby/` (`LobbyScreen`, `MyGamesView`); `game/` (`GameScreen`, `BoardView`, `GamePanel`, `GamePoller`, `MoveInput`, `PromotionDialog`); `shared/` |
| `application/` | Casos de uso y estado de la sesión | `CreateRoom`, `JoinRoom`, `RefreshGame`, `MakeMove`, `LoadLegalMoves`, `ClaimDraw`, `Resign`; `Login`, `Register`, `RestoreSession`, `Logout`; `LoadMyGames`; `GameSession` |
| `ports/` | Contratos que necesita la aplicación | `GameService`, `AuthService`, `HistoryService`, `SessionStorage`, `ServiceError` |
| `adapters/http/` | Comunicación real con el backend | `HttpGameService`, `HttpAuthService`, `HttpHistoryService`, `httpRequest`, `GameJsonMapper` |
| `adapters/fake/` | Dobles de prueba | `FakeGameService`, `FakeAuthService`, `FakeHistoryService` |
| `adapters/storage/` | Almacenamiento de la sesión del navegador | `TabStorage` (`sessionStorage`), `MemoryStorage` (doble) |
| `main.js` | Composición | Elige adaptadores reales o dobles y arranca la aplicación |

### `GameSession` observable

`GameSession` guarda el token, el jugador y la partida actual. Es un sujeto observable: la interfaz se suscribe y se
repinta solo cuando cambia la partida o la lista de movimientos legales, en lugar de repintarse a mano tras cada
acción.

### Adaptador sustituible

Basta con añadir `?fake` a la URL para que `main.js` use `FakeAuthService`, `FakeGameService` y
`FakeHistoryService` en lugar de los adaptadores HTTP: la aplicación funciona sin backend. Los tests (`node --test`)
usan estos mismos dobles para probar los casos de uso, y el adaptador HTTP se prueba con un `fetch` falso.

## Arquitectura de sistemas

El sistema se compone de un frontend, un punto de entrada (nginx), cuatro microservicios Java y dos tipos de
almacenamiento: una base de datos MySQL y ficheros en volúmenes de Docker. Todo se ejecuta en contenedores y se
levanta con Docker Compose.

### Componentes

```mermaid
flowchart LR
    U["Navegador<br/>(HTML + JS)"] -->|HTTP| N["nginx :8000<br/>web y pasarela"]

    N -->|"/api/login · /api/logout · /api/session"| LS[login-service]
    N -->|"/api/register"| RS[register-service]
    N -->|"/api/ (con sesión)"| GS[game-service]
    N -->|"/api/history · /api/stats (con sesión)"| AS[analytics-service]
    N -. "auth_request: GET /session" .-> LS

    LS --> AUTH[("MySQL · auth")]
    RS --> AUTH
    GS --> GD[("games-data<br/>JSON")]
    GS -->|"escribe eventos"| DL[("datalake-data<br/>JSONL")]
    DL -->|"solo lectura"| AS
    AS --> AN[("MySQL · analytics")]
    AS -->|"SELECT id, username"| AUTH
```
### Componentes

| Componente | Tecnología | Responsabilidad |
|---|---|---|
| **Frontend** | HTML y JavaScript (módulos ES) | Pantallas de acceso, lobby y partida; tablero; llamadas a la API |
| **nginx** | `nginx:stable` | Sirve la web, reparte las peticiones a cada servicio y comprueba la sesión (pasarela) |
| **login-service** | Java 27, Javalin | Inicio y cierre de sesión; verifica el token de una sesión |
| **register-service** | Java 27, Javalin | Alta de usuarios; guarda la contraseña con bcrypt |
| **game-service** | Java 27, Javalin | Salas, partidas y reglas del ajedrez; publica un evento por cada cambio relevante |
| **analytics-service** | Java 27, Javalin | Proyecta los eventos a tablas de historial y estadísticas y las sirve |
| **MySQL** | `mysql:8.4` | Una cuenta por servicio con permisos mínimos; bases `auth` y `analytics` |
| **Adminer** | `adminer` | Cliente web de MySQL (http://localhost:8081), solo para depurar. No forma parte del funcionamiento del sistema |

La única pieza accesible desde el exterior es nginx (puerto 8000) ya que lo demás es para desarrollo. Los cuatro servicios Java solo se alcanzan a
través de él, dentro de la red de Docker, por su nombre (por ejemplo `http://game-service:8080`).

### Cómo se identifica el jugador

El jugador nunca envía su identidad: la decide el servidor a partir de la sesión.

1. Tras iniciar sesión, `login-service` devuelve un token aleatorio. El frontend lo envía en cada petición con la
   cabecera `Authorization: Bearer <token>`.
2. Antes de reenviar una petición a `game-service` o a `analytics-service`, nginx hace una subpetición interna
   `GET /session` a `login-service` (módulo `auth_request`). Si el token no es válido o ha caducado, nginx responde
   `401` y la petición no llega al servicio.
3. Si es válido, `login-service` devuelve el identificador y el nombre del jugador, y nginx los añade a la petición
   como cabeceras `X-Player-Id` y `X-Player-Name`. Sobrescriben cualquier cabecera con ese nombre que envíe el
   cliente, así que no se pueden falsificar.

### Almacenamiento

| Almacén | Tipo | Contenido | Quién escribe | Quién lee |
|---|---|---|---|---|
| `auth` | Base de datos MySQL | Usuarios, credenciales y sesiones | `register-service`, `login-service` | `login-service`; `analytics-service` solo `id` y `username` |
| `games-data` | Ficheros JSON | Estado actual de cada partida e índice de salas | `game-service` | `game-service` |
| `datalake-data` | Ficheros JSONL | Un evento por línea, de solo añadir | `game-service` | `analytics-service` |
| `analytics` | Base de datos MySQL | Historial de partidas y estadísticas | `analytics-service` | `analytics-service` |

`auth` y `analytics` son dos bases de datos distintas dentro de un mismo servidor MySQL (volumen `mysql_data`).

### Contrato de comunicación

Todas las rutas cuelgan de `/api/` en nginx. Salvo que se indique lo contrario, las respuestas son JSON; los
errores tienen la forma `{"error": "mensaje"}`. Las peticiones `GET` envían los parámetros en la URL y las
`POST`/`PUT` como formulario.

**Cuentas** (públicas, no exigen sesión):

| Método y ruta | Parámetros | Respuesta correcta | Errores |
|---|---|---|---|
| `POST /api/register` | `username`, `password` | `201` con `{"id"}` | `400` datos no válidos · `409` el usuario ya existe |
| `POST /api/login` | `username`, `password` | `200` con `{"token", "userId"}` | `400` faltan datos · `401` credenciales incorrectas |
| `POST /api/logout` | cabecera `Authorization` | `200` | `401` sin token |
| `GET /api/session` | cabecera `Authorization` | `200` con `{"userId", "username"}` | `401` sesión no válida o caducada |

**Partidas** (exigen sesión; sin ella, `401`):

| Método y ruta | Parámetros | Respuesta correcta | Errores |
|---|---|---|---|
| `POST /api/` | — | `200` con la partida creada y su código de sala | — |
| `PUT /api/join` | `roomCode` | `200` con la partida | `400` código mal formado · `404` sala no encontrada · `409` sala completa o ya eres jugador |
| `GET /api/` | `id` | `200` con la partida | `400` id mal formado · `404` no existe |
| `PUT /api/` | `id`, `move` (`e2e4`), `promotion` (opcional) | `200` con la partida actualizada | `400` · `403` no eres jugador · `404` · `409` no es tu turno o la partida no está en curso · `422` movimiento ilegal |
| `GET /api/moves` | `id` | `200` con `{"moves": [...]}` (vacío si no es tu turno) | `400` · `403` · `404` |
| `PUT /api/resign` | `id` | `200` con la partida terminada | `400` · `403` · `404` · `409` |
| `PUT /api/draw` | `id` | `200` con la partida terminada en tablas | `400` · `403` · `404` · `409` no es tu turno o no se cumple la regla de los 50 movimientos |

**Historial** (exigen sesión):

| Método y ruta | Respuesta correcta |
|---|---|
| `GET /api/history` | `200` con la lista de partidas del jugador |
| `GET /api/stats` | `200` con las estadísticas del jugador |

El estado de una partida (`Waiting`, `Ongoing`, `Check`, `Checkmate`, `Stalemate`, `Resigned`, `Abandoned`,
`TimedOut` o `DrawClaimed`) y su resultado forman parte del JSON de la partida. El frontend consulta la partida
periódicamente (*polling*) para ver los movimientos del rival.

## Modelo de datos

Los datos del sistema viven en cuatro almacenes, cada uno con el formato que le conviene a lo que guarda. No hay
una entidad separada para las salas ni para los movimientos: una sala es una partida con un código, y un movimiento
es un elemento de la lista de movimientos de la partida.

| Concepto | Dónde se guarda | Formato |
|---|---|---|
| Usuario, credenciales y sesión | MySQL, base `auth` | Tablas `users`, `credentials` y `sessions` |
| Partida (jugadores, posición, movimientos, estado) | Volumen `games-data` | Un fichero JSON por partida |
| Sala | Volumen `games-data` | Un fichero de texto por código, con el id de la partida |
| Movimiento | Dentro de la partida | Lista de texto en notación UCI (`e2e4`) |
| Historial y estadísticas | MySQL, base `analytics` | Tablas `games_history` y `player_stats` |
| Eventos de las partidas | Volumen `datalake-data` | Ficheros JSONL, un evento por línea |

### Usuarios y sesiones (MySQL, base `auth`)

```mermaid
erDiagram
    users ||--|| credentials : tiene
    users ||--o{ sessions : abre
    users {
        char36 id PK
        varchar30 username UK
        timestamp created_at
    }
    credentials {
        char36 user_id PK, FK
        varchar255 password_hash
    }
    sessions {
        char64 token PK
        char36 user_id FK
        timestamp expires_at
    }
```

- Los identificadores son UUID. `username` es único.
- Los datos públicos (`users`) y el secreto (`credentials`) están en tablas separadas, como `passwd` y `shadow`.
  Cada servicio de MySQL accede solo a lo que necesita.
- `password_hash` guarda un hash bcrypt, nunca la contraseña.
- `token` son 32 bytes aleatorios en hexadecimal. `expires_at` es la hora del inicio de sesión más 24 horas.
- Las dos claves foráneas tienen `ON DELETE CASCADE`: al borrar un usuario desaparecen sus credenciales y sesiones.

### Partidas (ficheros JSON en `games-data`)

Cada partida es un fichero `<id>.json`. Ejemplo tras `e2e4 e7e5`:

```json
{
  "id": "6f1c0a52-…",
  "roomCode": "K7M2QX",
  "white": { "id": "a3b9…", "name": "ana" },
  "black": { "id": "c41d…", "name": "luis" },
  "position": "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2",
  "moves": ["e2e4", "e7e5"],
  "status": "Ongoing",
  "createdAt": "2026-12-12T18:30:00Z",
  "lastActivity": "2026-12-12T18:31:10Z"
}
```

| Campo | Significado |
|---|---|
| `id` | Identificador de la partida (UUID) |
| `roomCode` | Código de la sala (6 caracteres) |
| `white`, `black` | Jugador (`id` y `name`). Ausente mientras nadie ocupa ese lado |
| `position` | Posición completa en notación FEN: piezas, turno, enroque, casilla al paso y contadores |
| `moves` | Historial en notación UCI. Una promoción lleva la pieza al final (`e7e8q`) |
| `status` | `Waiting`, `Ongoing`, `Check`, `Checkmate`, `Stalemate`, `Resigned`, `Abandoned`, `TimedOut` o `DrawClaimed` |
| `result` | `WhiteWins`, `BlackWins` o `Draw`. Ausente mientras la partida no ha terminado |
| `createdAt`, `lastActivity` | Fechas en ISO-8601. `lastActivity` sirve para detectar la inactividad |

Los símbolos FEN y UCI solo existen en los adaptadores de entrada y salida. El modelo de dominio trabaja con
tipos propios (`Board`, `Square`, `Piece`...).

### Salas

El índice de salas es un fichero `rooms/<CÓDIGO>.txt` dentro del volumen `games-data`, cuyo único contenido es el
identificador de la partida. El código tiene seis caracteres del alfabeto `A-H J-N P-Z 2-9`, sin las letras `I` y
`O` ni los dígitos `0` y `1`, para evitar confusiones al dictarlo.

### Eventos (data lake, ficheros JSONL)

`game-service` añade una línea al fichero `AAAA-MM-DD.jsonl` del día (en UTC) por cada hecho relevante. Hay cuatro
tipos de evento y cada uno rellena solo los campos que le corresponden; los demás se omiten.

| Evento | Campos propios |
|---|---|
| `GameCreated` | `playerId` (creador), `color`, `roomCode` |
| `PlayerJoined` | `playerId`, `color` |
| `MoveMade` | `playerId`, `color`, `move`, `status` |
| `GameFinished` | `reason`, `result` |

Todos incluyen `eventId` (UUID, evita contar dos veces un evento), `type`, `occurredAt` y `gameId`.

### Historial y estadísticas (MySQL, base `analytics`)

| Tabla | Una fila por | Columnas principales |
|---|---|---|
| `games_history` | Partida | `game_id`, `white_id`, `black_id`, `status`, `moves_count`, `result`, `reason`, `created_at`, `finished_at` |
| `player_stats` | Jugador | `player_id`, `played`, `wins`, `losses`, `draws` |
| `processed_events` | Evento ya aplicado | `event_id` |

Estas tablas no son la fuente de verdad: se derivan del data lake y se pueden borrar y reconstruir leyéndolo de
nuevo. `processed_events` evita contar dos veces un mismo evento.

