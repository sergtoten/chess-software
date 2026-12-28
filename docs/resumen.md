# Resumen: cómo funciona la analítica del data lake y el patrón Observer

Documento de estudio (en `docs/`, se sube al repositorio). Recoge lo que se explicó el 11 dic sobre
`analytics-service` y, al final, una sección detallada del patrón Observer/Listener tal y como está en el proyecto.

---

## 1. La idea general

`game-service` escribe **hechos** (eventos) en el data lake. `analytics-service` los lee y los convierte en
**tablas de consulta** (`games_history`, `player_stats`). A ese proceso de convertir hechos en tablas se le llama
**proyección**.

```
game-service                                   analytics-service
─────────────                                  ───────────────────────────────────────────
caso de uso ─publish─▶ DataLakeGameEventListener ─▶ lago (*.jsonl) ─▶ FileEventLog
                                                                          │
                                                                          ▼
                                                                    MartProjector ◀──▶ MartProjection
                                                                          │
                                                                          ▼
                                                            MySQL: games_history, player_stats
                                                                          │
                                                          GetHistoryUseCase / GetStatsUseCase ─▶ frontend
```

Claves del diseño:

- **El lago es la fuente de verdad** de la analítica; las tablas son un dato derivado. Si se borran las tablas, la
  siguiente consulta relee el lago entero y las reconstruye (arquitectura **Kappa**).
- `game-service` es el único que **escribe** el lago. `analytics-service` lo monta en **solo lectura** (`:ro`).
- El **contrato** entre los dos servicios es el formato de la línea JSONL, no código compartido.

---

## 2. Tabla, fila y columna

| Concepto | Qué es | Ejemplo |
|---|---|---|
| Tabla | El conjunto entero | `games_history` |
| Fila | Un elemento de la tabla | La partida `g1` |
| Columna | Un dato de esa fila | `status`, `moves_count` |

Una **fila = una partida**. Equivale a un fichero JSON de la carpeta `games/` en `game-service`.

| game_id | white_id | black_id | status | moves_count | result |
|---|---|---|---|---|---|
| g1 | ana | bob | Checkmate | 4 | BlackWins |
| g2 | ana | NULL | Waiting | 0 | NULL |

---

## 3. Las clases, una a una

### 3.1 `EventJson` (infraestructura, existe en los dos servicios)

Es el formato de **cada línea** del fichero `.jsonl`. Un solo record para los cuatro tipos de evento: el campo `type`
dice cuál es, los campos comunes son fijos y los propios de cada tipo van en el mapa `data`. En `game-service` lo
construye `EventJsonMapper`; en `analytics-service` lo lee `FileEventLog`.

| Campo | `GameCreated` | `PlayerJoined` | `MoveMade` | `GameFinished` |
|---|---|---|---|---|
| `eventId`, `type`, `occurredAt`, `gameId` | sí | sí | sí | sí |
| `data`: `playerId` / `color` | creador | invitado | quien mueve | |
| `data`: `roomCode` | sí | | | |
| `data`: `move` | | | `"e2e4"` | |
| `data`: `status` | | | `Check`, `Checkmate`… | |
| `data`: `result` / `reason` | | | | `BlackWins` / `Checkmate` |

Todo son `String` (regla de los DTO: fechas y enums se convierten a texto en el borde). `eventId` es un UUID que permite
no procesar dos veces el mismo evento.

### 3.2 `GameRecord` (modelo): una fila de `games_history`

Es el objeto Java que representa **una fila** (una partida). Es un `record` **inmutable**: cada cambio crea un objeto
nuevo, pero todos esos objetos son la misma partida y al guardar **sobrescriben la misma fila**.

```
GameCreated   → GameRecord #1 (Waiting, solo ana)       → INSERT fila g1
PlayerJoined  → GameRecord #2 (Ongoing, ana y bob)      → UPDATE fila g1
MoveMade      → GameRecord #3 (1 movimiento)            → UPDATE fila g1
GameFinished  → GameRecord #4 (Checkmate, resultado)    → UPDATE fila g1
```

| Método | Lo llama el evento | Efecto |
|---|---|---|
| `created(...)` | `GameCreated` | Fila nueva en `Waiting` con el creador en su color |
| `withPlayer(...)` | `PlayerJoined` | Rellena el otro asiento y pasa a `Ongoing` |
| `withMove(status)` | `MoveMade` | `movesCount + 1` y estado nuevo |
| `finished(...)` | `GameFinished` | Resultado, motivo y `finishedAt` |
| `colorOf(id)` | consulta | ¿Con qué color juega este usuario? |
| `opponentOf(id)` | consulta | ¿Quién es su rival? (vacío si aún no hay rival) |

No es la `Game` de `game-service`: no tiene tablero ni lista de movimientos, solo el número de movimientos y los ids.

### 3.3 `MartProjection` (servicio de dominio): la calculadora

Función pura, sin ficheros ni base de datos: **(estado actual, evento) → estado nuevo**.

- `apply(Optional<GameRecord> current, LakeEvent event)`: `switch` sobre el tipo sellado `LakeEvent` (sin `default`; el
  compilador comprueba que se cubren los 4). `GameCreated` crea la fila; los demás hacen `current.map(...)`, así que si
  la partida no existe (p. ej. anterior al lago) devuelven vacío y no hacen nada.
- `statsAfter(finished, currentStats)`: cuando una partida termina, calcula las estadísticas nuevas de cada jugador.
  `currentStats` es una `Function` para no depender del puerto `AnalyticsStore`.

El stream de `statsAfter`, paso a paso:

```
Stream.of(White, Black)
  └ flatMap(color -> playerOf(finished, color).stream()     // 0 o 1 id por color
        .map(id -> currentStats.apply(id)                   // stats actuales de ese jugador
                   .with(Outcome.of(result, color))))       // +1 victoria/derrota/empate
  └ toList()
```

`flatMap` aplana los mini-streams de 0 o 1 elemento: si un color no tiene jugador, simplemente no aporta nada (sin `if`).

### 3.4 `Outcome` (modelo): cambiar de punto de vista

Traduce un resultado "absoluto" (`WhiteWins`) a uno "relativo a un jugador" (`Win`/`Loss`/`Draw`).

| Resultado | Jugó blancas | Jugó negras |
|---|---|---|
| `WhiteWins` | Win | Loss |
| `BlackWins` | Loss | Win |
| `Draw` | Draw | Draw |

Lo usan `statsAfter` (qué contador sumar) y `GetHistoryUseCase` (qué pintar en "Mis partidas"). El `switch` no tiene
`default`: si se añade un resultado nuevo, el código deja de compilar hasta tratarlo.

### 3.5 `MartProjector` (caso de uso): el que dirige

Lee, decide qué falta, pide el cálculo y guarda. **No calcula**.

```java
public synchronized void catchUp() {
    Set<String> done = store.processedEventIds();          // ids ya procesados (tabla processed_events)
    for (LakeEvent event : log.readAll())                   // todos los eventos del lago, en orden
        if (!done.contains(event.eventId())) project(event);
}

private void project(LakeEvent event) {
    Optional<GameRecord> game = projection.apply(store.findGame(event.gameId()), event);   // cargar + calcular
    List<PlayerStats> stats = event instanceof GameFinished ? ... : List.of();             // stats solo al terminar
    store.apply(event.eventId(), game, stats);                                             // guardar TODO en una transacción
}
```

- **Idempotente:** llamarlo dos veces seguidas no cuenta nada dos veces.
- **Reanudable:** si el servicio se cae a mitad, continúa donde se quedó.
- **`synchronized`:** Javalin atiende en varios hilos; así dos consultas no procesan el mismo evento a la vez.
- **Perezoso:** solo se ejecuta cuando alguien consulta (`GetHistoryUseCase`, `GetStatsUseCase` lo llaman antes de leer).
- `project` **realiza** la proyección (escribe); no la "obtiene". Devuelve `void`: su efecto es el cambio en MySQL.

### 3.6 `HistoryEntry` (modelo): la vista servida

`GameRecord` es el dato **guardado** (la partida en general). `HistoryEntry` es el dato **servido** (la partida vista por
quien pregunta). No se guarda en ninguna parte: se calcula en cada petición en `GetHistoryUseCase.entryFor`.

| `GameRecord` (en la tabla) | `HistoryEntry` (para quien pregunta) |
|---|---|
| `whiteId = ana`, `blackId = bob` | `color = White`, `opponentName = "bob"` |
| `result = BlackWins` | `outcome = Loss` |
| ids de jugador | nombre del rival (vía `UserDirectory`) |

### 3.7 Reparto de responsabilidades

| Clase | Papel |
|---|---|
| `FileEventLog` | Lee los `*.jsonl` (puerto `EventLog`) |
| `MartProjector` | Orquesta: qué falta, cargar, calcular, guardar |
| `MartProjection` | **Cómo** cambia un dato al llegar un evento |
| `GameRecord` | **Cómo** se modifica cada campo (copias inmutables) |
| `Outcome` | Cambio de punto de vista del resultado |
| `MySqlAnalyticsStore` | Fachada: conexión única, `synchronized` y transacción de `apply` (`INSERT … ON DUPLICATE KEY UPDATE`) |
| `ProcessedEventsTable`, `GamesTable`, `PlayerStatsTable` | Una clase por tabla, con su SQL y sus `PreparedStatement` (package-private) |
| `GetHistoryUseCase` / `GetStatsUseCase` | Consultas: `catchUp()` y luego leer |

Es el mismo patrón que `UpdateGameUseCase` + `GameRules`/`MoveApplier` en `game-service`: el caso de uso mueve datos y
el servicio de dominio contiene la regla.

### 3.8 Guardar: `Game` frente a `GameRecord`

| | `game-service` | `analytics-service` |
|---|---|---|
| Objeto | `Game` | `GameRecord` |
| Se convierte a | JSON (`GameJsonSerializer`) | Columnas de una fila |
| Se guarda con | `GameStore` → `FileGameStore` | `AnalyticsStore` → `MySqlAnalyticsStore` |
| Naturaleza | **Fuente de verdad** (si se pierde, se pierde la partida) | **Dato derivado** (se puede borrar y recalcular) |

---

## 4. Carpeta `mysql/init/`

La imagen de MySQL recorre `/docker-entrypoint-initdb.d` **solo en el primer arranque con el volumen vacío**, en orden
alfabético, y ejecuta cada fichero según su extensión:

| Fichero | Tipo | Por qué |
|---|---|---|
| `01-auth-schema.sql`, `02-analytics-schema.sql` | `.sql` (cliente `mysql` como root) | Estructura fija de cada base, sin secretos |
| `03-accounts.sh` | `.sh` (shell) | Cuentas y permisos: necesita leer contraseñas del `.env` (`REGISTER_DB_PASSWORD`, `LOGIN_DB_PASSWORD`, `ANALYTICS_DB_PASSWORD`); un `.sql` no puede leer variables de entorno |

Recordatorios:

- Cada contraseña debe estar también en el `environment` de `mysql-db`; si no, la cuenta se crea con contraseña vacía.
- Para aplicar un cambio a una BD ya creada: `docker compose down -v` (pierde datos) o ejecutar a mano solo las
  sentencias nuevas. `03-accounts.sh` no se puede repetir sobre una BD existente: `CREATE USER` falla si la cuenta ya existe.

- Los `.sh` deben guardarse con finales de línea **LF** (`*.sh eol=lf` en `.gitattributes`); con CRLF falla con `\r: command not found`.

---

## 5. Estado de las pruebas (11 y 12 dic)

| Módulo | Tests | Resultado |
|---|---|---|
| `game-service` | 310 | en verde |
| `login-service` | 32 | en verde |
| `register-service` | 18 | en verde |
| `analytics-service` | 22 | en verde |
| `frontend` | 56 | en verde (51 + 5 nuevos de `SessionStorage`) |

Los dos `WARN` que salen en `analytics-service` (línea del lago ignorada, tipo `ChatSent` desconocido) son casos que
`FileEventLogTest` prueba a propósito.

El 12 dic se repitieron tras los refactores (mismos números) y además:

- **Docker:** pila entera recreada; mate del loco entre dos cuentas de prueba por nginx; `/api/history` y `/api/stats`
  correctos para las dos.
- **Reconstrucción Kappa:** se vaciaron `processed_events`, `games_history` y `player_stats` (51 eventos, 10 partidas,
  8 jugadores); una sola consulta a `/api/history` (1,1 s) las dejó idénticas (`diff`).
- **Frontend en el navegador** con dobles (`?fake`): registro, crear/unirse, polling, selección y movimiento,
  rendición, salir, logout y login erróneo.
- **No probados en el navegador:** promoción, pistas legales y cuenta atrás.
- `MySqlAnalyticsStore` sigue sin test automático (solo la prueba manual de arriba).

---

## 6. El patrón Observer (Listener), explicado a fondo

### 6.1 La idea en una frase

Un objeto **(el sujeto)** guarda una lista de **interesados (observadores)** y, cuando le ocurre algo, **les avisa a
todos**, sin saber quiénes son ni qué hacen con el aviso.

Analogía: una suscripción a un canal. El canal publica un vídeo; no sabe quién lo ve ni qué hace con él. Quien se suscribe
recibe el aviso. Se puede suscribir uno o mil, y darse de baja, sin que el canal cambie.

### 6.2 El problema que resuelve

Sin Observer, cuando se crea una partida, `CreateGameUseCase` tendría que hacer todo a mano:

```java
store.save(game);
log.info("partida creada");            // 1) escribir en el log
lake.append(json);                     // 2) escribir en el data lake
// 3) mañana: notificar al frontend, mandar un email, ...
```

Cada cosa nueva obliga a **tocar el caso de uso** y a que este conozca el log, el lago, etc. El caso de uso se acopla a
todo y deja de poder probarse sin ellos.

Con Observer, el caso de uso solo hace:

```java
store.save(game);
events.publish(GameCreated.of(game));   // "ha pasado esto"; da igual quién escuche
```

Y quien quiera reaccionar se suscribe aparte.

### 6.3 Los cuatro papeles

| Papel | Qué es | En el proyecto |
|---|---|---|
| **Evento** | El mensaje: *qué* ha pasado | `GameEvent` sellado: `GameCreated`, `PlayerJoined`, `MoveMade`, `GameFinished` |
| **Sujeto / publicador** | Guarda la lista y avisa | Puerto `EventPublisher`, adaptador `GameEventPublisher` |
| **Observador / listener** | Quien recibe el aviso (interfaz) | `EventListener` con `void on(GameEvent event)` |
| **Observadores concretos** | Quien reacciona de verdad | `LoggingGameEventListener`, `DataLakeGameEventListener` |

### 6.4 El código real, pieza a pieza

**1. El contrato del observador** (`application.ports.events`). Es un **puerto**: la aplicación define qué necesita y no
sabe quién lo implementa.

```java
public interface EventListener {
    void on(GameEvent event);
}
```

**2. El sujeto.** El puerto `EventPublisher` (`application.ports.events`) solo tiene `publish`, que es lo que necesitan los
casos de uso. Lo implementa `GameEventPublisher` (`infrastructure.adapters.events`), que además sabe suscribir:

```java
public interface EventPublisher {
    void publish(GameEvent event);
}

public class GameEventPublisher implements EventPublisher {
    private final List<EventListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(EventListener listener) { listeners.add(listener); }

    public void publish(GameEvent event) { listeners.forEach(listener -> listener.on(event)); }
}
```

- `subscribe` = "apúntame a la lista".
- `publish` = "recorre la lista y avisa a cada uno".
- `CopyOnWriteArrayList` porque Javalin atiende peticiones en **varios hilos**: se puede publicar mientras otro hilo se
  suscribe y la lista no se corrompe.

**3. El evento** (`application.model.event`). Una interfaz **sellada**: solo existen esos cuatro tipos, y un `switch` sobre
ella es exhaustivo (el compilador avisa si falta uno).

```java
public sealed interface GameEvent permits GameCreated, PlayerJoined, MoveMade, GameFinished {
    String gameId();
    Instant occurredAt();
}
```

**4. Los observadores concretos** (`infrastructure.adapters.events`). Son **adaptadores** que implementan el puerto:

```java
public class LoggingGameEventListener implements EventListener {
    public void on(GameEvent event) { LOG.info("[event] {}", event); }
}
```

`DataLakeGameEventListener` hace lo mismo, pero convierte el evento a una línea JSON y la añade al fichero del día.

**5. El montaje** (`Assembly.eventPublisher`, que llama `Main`). Aquí se decide quién escucha. Es el **único sitio** que
conoce a los observadores concretos:

```java
static EventPublisher eventPublisher(File lakeDir) {
    GameEventPublisher events = new GameEventPublisher();
    events.subscribe(new LoggingGameEventListener());
    events.subscribe(new DataLakeGameEventListener(lakeDir));
    return events;
}
```

**6. Quién publica** (los casos de uso). Publican **después de guardar**, así cuando alguien recibe el aviso la partida ya
está persistida:

| Caso de uso | Evento que publica |
|---|---|
| `CreateGameUseCase` | `GameCreated` |
| `JoinGameUseCase` | `PlayerJoined` |
| `UpdateGameUseCase` | `MoveMade` y, si hay mate o ahogado, también `GameFinished` |
| `ResignGameUseCase` | `GameFinished` |
| `ClaimDrawUseCase` | `GameFinished` |
| `GameLoader` (al abandonar o agotarse el tiempo) | `GameFinished` |

### 6.5 Recorrido de un movimiento

```
PUT /  (e2e4)
   │
   ▼
UpdateGameUseCase.execute
   ├─ valida, aplica la jugada, guarda la partida
   └─ events.publish(MoveMade.of(...))
          │
          ▼
   GameEventPublisher.publish
          ├─▶ LoggingGameEventListener.on   → escribe "[event] MoveMade..." en logs/game-service.log
          └─▶ DataLakeGameEventListener.on  → añade una línea a datalake/2026-12-11.jsonl
```

El caso de uso no conoce a ninguno de los dos.

### 6.6 Por qué es buena idea aquí (y cómo encaja con la hexagonal)

1. **Abierto a extensión, cerrado a modificación.** Añadir un listener nuevo (p. ej. uno que empuje al navegador por SSE)
   es escribir una clase y una línea `subscribe` en `Assembly.eventPublisher`. Los casos de uso no se tocan.
2. **Dependencias hacia dentro.** Los puertos `EventPublisher` y `EventListener` están en `application`; el publicador y los
   listeners concretos, en `infrastructure`. El caso de uso nunca importa infraestructura.
3. **Testeable.** En los tests se suscribe un `RecordingListener` que apunta lo que recibe y se comprueba
   (`GameEventsTest`, `GameEventPublisherTest`). Sirve además como evidencia de "sustituir un adaptador por un doble".
4. **Es el punto de entrada de la analítica.** Todo el data lake nace de un listener: sin Observer, habría que meter la
   escritura del lago dentro de cada caso de uso.

### 6.7 Observer frente a Listener: ¿es lo mismo?

Para este proyecto, sí. **Observer** es el nombre del patrón de diseño (sujeto + observadores). **Listener** es el nombre
que se le da en la práctica a la interfaz del observador (`EventListener`, `addEventListener` en JavaScript). Mismo
mecanismo, distinto vocabulario. El profesor confirmó que la variante con un sujeto aparte (`GameEventPublisher`) y una
`Game` inmutable le vale mientras se comporte como observable/listener.

### 6.8 El mismo patrón en el frontend

`GameSession` es el sujeto del lado del navegador. La UI (`GameScreen`) se suscribe y la sesión le avisa cuando cambia algo:

```js
subscribe(listener) {
    this.#listeners.add(listener);
    return () => this.#listeners.delete(listener);   // función para darse de baja
}

set game(game) {
    if (JSON.stringify(game) === JSON.stringify(this.#game)) return;   // si no cambió, no avisa
    this.#game = game;
    this.#notify("game");
}

#notify(change) { this.#listeners.forEach(listener => listener(change)); }
```

Efecto: los casos de uso (`MakeMove`, `RefreshGame`…) solo hacen `session.game = nuevaPartida`. La UI se repinta **sola**,
porque está suscrita. Ya no hay repintados "a mano" tras cada acción, y el polling puede traer la misma partida mil veces
sin repintar nada (el setter compara antes de avisar).

Diferencias con el backend: aquí el listener es una función (no una interfaz), `subscribe` devuelve la función de baja, y
se avisa solo si el valor cambia de verdad.

### 6.9 Cosas a tener en cuenta (límites para el README)

- **Síncrono:** `publish` llama a los listeners uno tras otro **en el hilo de la petición**. Un listener lento retrasa la
  respuesta HTTP.
- **Un fallo corta a los siguientes:** `forEach` no tiene `try/catch`. Si un listener lanzara una excepción, los que quedan
  después no recibirían el evento y la excepción subiría al caso de uso. Hoy no ocurre porque `DataLakeGameEventListener`
  captura su `IOException` y la registra con `LOG.error` sin relanzar (decisión: puede faltar un evento en el lago).
- **Sin garantía transaccional:** guardar la partida y escribir el evento son dos escrituras sin transacción; pueden
  descuadrarse.
- **El abandono no tiene ruta:** nadie "hace" una petición para abandonar; lo detecta `GameLoader` al cargar la partida y
  publica `GameFinished` desde ahí. Un timeout es una **ausencia** de evento, y un Observer no la detecta por sí solo.
- **Evolución posible:** un broker real (Kafka) en vez de un log en ficheros, o empujar al navegador con SSE en lugar de
  polling (ojo: `EventSource` no manda `Authorization` y nginx necesitaría `proxy_buffering off`).

---

## 7. Refactor del 12 dic: qué cambió y dónde está ahora

Objetivo: clean code, ninguna clase de más de 100 líneas (frontend y Java de `src/main`) y sin comentarios en el código.

### 7.1 Frontend: `App.js` (406 líneas) dividido en `ui/` y JS ordenados en carpetas

```
frontend/public/js/
├── main.js, config.js
├── ports/            GameService, AuthService, HistoryService, SessionStorage, ServiceError
├── application/      GameSession (estado observable + guarda token y partida), usecases, authUsecases, historyUsecases
├── adapters/
│   ├── http/         HttpGameService, HttpAuthService, HttpHistoryService, httpRequest, GameJsonMapper
│   ├── fake/         FakeGameService, FakeAuthService, FakeHistoryService, fakeGames
│   └── storage/      TabStorage (sessionStorage), MemoryStorage (doble de prueba)
└── ui/
    ├── App.js        navegación (toAuth/toLobby/toGame), enterGame/openGame, forgetSession, fail (401 → acceso)
    ├── shared/       dom ($), texts (textos y errores), Screens (mostrar/ocultar pantallas y error)
    ├── auth/         AuthScreen (login, registro, logout)
    ├── lobby/        LobbyScreen (crear/unirse), MyGamesView (lista "Mis partidas")
    └── game/         GameScreen, BoardView, GamePanel (estado, movimientos, cuenta atrás),
                      GamePoller (polling + temporizador), MoveInput (selección, pistas, promoción), PromotionDialog
```

Organizado por **funcionalidad** dentro de `ui/` (auth, lobby, game) y por **tipo de adaptador** dentro de `adapters/`.

Los controladores reciben `app` (pantallas, sesión, almacenamiento y navegación). `FakeGameService` baja a 100 líneas con
`#seat`/`#seatOnTurn` y los helpers en `adapters/fakeGames.js`.

### 7.2 Java

| Clase | Antes → después | Cómo |
|---|---|---|
| `MySqlAnalyticsStore` | 176 → 84 | Una clase por tabla (`ProcessedEventsTable`, `GamesTable`, `PlayerStatsTable`); helper `query` que envuelve `SQLException` |
| `Main` de `game-service` | 141 → 79 | `Settings` (variables de entorno) y `Assembly` (fábricas de serializadores, reglas, `GameExpiry` y publicador) |
| `Game` | 110 → 99 | `GameResult.after(status, loser)` y `Position.drawClaimable()`; `join` sin variables locales |

### 7.3 Comentarios

Eliminados en Java, JS y CSS (`src/main` y `src/test` de los cuatro servicios, `frontend/public` y `frontend/test`; 59
ficheros). Comprobado: el bytecode compilado con `-g:none` es idéntico antes y después. Se mantienen los comentarios de
configuración (`pom.xml`, `logback.xml`, `Dockerfile`, `nginx.conf`, `docker-compose.yaml`, `mysql/init/*.sh`, `.gitignore`).

### 7.4 Revisión de la arquitectura hexagonal (12 dic)

Comprobada con un script que lee los `import` de cada fichero y los clasifica por capa (no hay test de arquitectura
automático en el repo).

**Reglas en los cuatro servicios Java** (`game`, `login`, `register`, `analytics`):

| Capa | Puede depender de |
|---|---|
| `application.model` | solo del modelo |
| `application.domain` (servicios) | modelo y domain |
| `application.ports` | modelo y ports |
| `application.usecases` | modelo, domain, ports, usecases y `UseCase` |
| `infrastructure` | toda la aplicación |
| `Main`, `Assembly`, `Settings` | todo (raíz de composición) |

**Resultado: 0 violaciones.**

- Ningún `import` de `application` apunta a `infrastructure`.
- Ninguna librería externa (Javalin, Gson, SLF4J, JDBC, bcrypt) se usa dentro de `application`; solo aparece
  `java.nio.charset.StandardCharsets`, que es del JDK.
- Javalin solo está en `infrastructure.adapters` y en `Main`.
- Subpaquetes del modelo de `game-service` sin ciclos: `board` ← `position` ← `game` ← `event`.

**Frontend** (capas `ports`, `application`, `adapters`, `ui`, `main`):

| Capa | Puede depender de | Resultado |
|---|---|---|
| `ports` | nada | OK |
| `application` | `ports` | OK |
| `adapters` | `ports` | OK |
| `ui` | `application` y `ports` (nunca `adapters`) | OK, 0 violaciones |
| `main.js` | todo (composición) | OK |

Además: `fetch` solo en `adapters/http`, `sessionStorage` solo en `adapters/storage` y `document`/`window` solo en `ui/`
y `main.js`. La UI no importa ningún adaptador: recibe todo por el constructor desde `main.js`. Los dobles de prueba
(`adapters/fake/`) se enchufan en el mismo sitio que los HTTP, que es lo que pide el enunciado.

**Matices honestos (no son violaciones de dependencias, pero conviene saberlos para la defensa):**

1. ~~**`TabStorage` no tiene puerto en el frontend.**~~ **Resuelto el 12 dic:** puerto `ports/SessionStorage`
   (`loadToken`, `saveToken`, `loadGameId`, `saveGameId`); `TabStorage` lo implementa y `MemoryStorage` es el doble de
   prueba. `GameSession` (capa de aplicación) recibe el puerto por constructor y guarda sola: al asignar `session.token`
   guarda el token, al asignar `session.game` guarda el id de la partida (`null` lo borra) y `clear()` lo borra todo.
   `GameSession.savedToken()`/`savedGameId()` leen lo guardado al recargar. La UI ya no menciona el almacenamiento
   (`App` pierde el parámetro `storage`; `main.js` hace `new GameSession(new TabStorage())`).
2. **Los casos de uso del backend conocen códigos HTTP** (`Failure` guarda 400/404/409…) y construyen el JSON de error
   (`UseCaseOutput`). Viene impuesto por la interfaz del profesor (`Output(status, result)`), pero es un acoplamiento
   suave con el transporte. Los casos de uso no dependen de Javalin.
3. **`UseCaseOutput` está copiado en los cuatro servicios.** Duplicación aceptada para no compartir código entre
   servicios (el contrato es HTTP/JSON, no una librería común).
4. **`MOVE_TIMEOUT_SECONDS` está duplicado** entre `GameSession.js` y `game-service` (se mantiene a mano).
5. **`analytics-service` lee `auth.users`** (`MySqlUserDirectory`, solo `id` y `username`): acoplamiento por base de datos
   compartida, justificado con permisos mínimos; no afecta a la hexagonal interna.
6. **Sin test de arquitectura.** Una comprobación como la del script (o ArchUnit) en los tests evitaría regresiones.

### 7.5 Commits sugeridos (no se hacen solos)

1. Quitar comentarios (solo ese cambio; se revisa rápido con `git diff --stat`).
2. Refactor del frontend (`ui/`, `fakeGames.js`, JS en carpetas, puerto `SessionStorage` con sus 5 tests).
3. Refactor de `analytics-service` (`MySqlAnalyticsStore` y sus tablas) y de `game-service` (`Main`, `Settings`,
   `Assembly`, `Game`, `GameResult`, `Position`).

Antes de commitear: `docs/` y `CLAUDE.md` también se añaden (lo pide el profesor). Ojo con `git add -A`: las clases
nuevas están sin trackear y los 3 ficheros de eventos de `analytics-service` (`GameFinished`, `LakeEvent`, `MoveMade`)
traían cambios anteriores al refactor.
