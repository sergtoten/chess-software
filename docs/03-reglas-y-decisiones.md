# 03 · Reglas de trabajo y decisiones de diseño

## Reglas de trabajo (del usuario)
1. **"respro"** → regenerar los cuatro .md de resumen (01-estado, 02-enunciado, 03-reglas-y-decisiones, 04-proyecto).
2. Login y registro se hacen al final, **con MySQL** (LDAP descartado el 25 nov; ver "Decisión de autenticación y usuarios").
3. **Solo marcar algo como hecho si el usuario lo confirma explícitamente.** Lo visto en código → "detectado, pendiente de confirmación".
4. Revisar el código del usuario contra el enunciado y corregir errores.
5. **Validar solo donde aporta seguridad**: casos de uso, servicios y adaptadores de entrada (datos que manda el usuario). Nada de validaciones defensivas en el modelo ni en código interno.
6. El usuario prefiere escribir el código él mismo y que se le revise; pide que se escriba cuando se atasca. Cuando dice "no necesito código", dar solo guía.
7. Los .md de `docs/` y `CLAUDE.md` **sí se suben** al repositorio (lo pide el profesor, 26 dic; antes eran solo de uso personal). El repo es público: sin contraseñas, correos ni rutas personales en ellos.
8. **Tests: Claude puede escribirlos**, pero antes debe proponer la lista de casos al usuario para que descarte los que no vea necesarios.

## Arquitectura hexagonal (reglas)
- Las dependencias apuntan hacia dentro. `domain.model` no importa nada de service/ports/infrastructure.
- Los servicios dependen del modelo; los puertos viven en `application`; los adaptadores en `infrastructure`.
- Evitar dependencias circulares: `Board` no recibe `GameRules`; `Position` no usa servicios.
- Paquetes actuales (módulo `game-service`): `software.ulpgc.chess.application.model` y `...application.model.board` (modelo), `...application.domain.service` (servicios), `...application.domain.IllegalMoveException`, `...application.ports` (+ `deserializer`/`serializer`), `...application.usecases`, `...infrastructure.adapters` (+ `deserializer`, `serializer`, `persistence`; clases `Fen*`, `FileGameStore`, `JavalinContextInput`).
- Ojo: los servicios están en `application.domain.service` pero el modelo ya no está en `domain.model`; vigilar que `application.model` no importe nada de `domain.service`, `ports` ni `infrastructure`.
- Los símbolos FEN se mantienen en los adaptadores.

## Decisiones de reglas de ajedrez
- Movimientos pseudolegales en `MoveGenerate.movesOf` (incluye capturas de peón, usadas para detectar ataques).
- El enroque se genera aparte (`CastlingMoveGenerator`) y se filtra en `GameRules` (rey no en jaque, casilla de paso no atacada; la casilla final la cubre el filtro común).
- Legales = pseudolegales + enroque, filtrados porque el propio rey no quede atacado tras `board.move`.
- Jaque mate = sin movimientos legales y en jaque; ahogado = sin movimientos legales y sin jaque.
- Enroque = un único `Move` (el del rey); `Board.move` mueve la torre cuando el rey avanza más de una columna.
- Promoción: `Board.promote` + pieza pasada aparte a `MoveApplier` (`Optional<Piece>`); `Move` no cambia (`record Move(Square from, Square to)`); `GameRules` no cambia.
- Turno: implícito (los legales son solo los del bando que mueve).
- `State` tras mover: turno contrario, `fullMove`+1 tras negras, `halfMove` a 0 con peón/captura, derechos de enroque (mover rey quita ambos; tocar esquina a1/h1/a8/h8 quita ese derecho).
- ~~En passant: fuera de alcance~~ → **implementado el 7 dic** (a petición del usuario): `MoveApplier` guarda en `State.onPassant` la casilla que salta un peón al avanzar dos (siempre, como el FEN estándar); `EnPassantMoveGenerator` aparte (como el enroque, porque depende del `State`) y `GameRules` lo añade a los legales con el filtro común de seguridad del rey; `Board.move` quita el peón capturado (peón que cambia de columna hacia una casilla vacía). Siguen fuera: regla de 50 movimientos, triple repetición, material insuficiente.
- Movimiento ilegal → `IllegalMoveException` (unchecked), decisión del usuario; comentar con el profesor si procede.

## Decisiones de estructura
- **Sin `pom.xml` raíz**: proyecto modular, cada módulo (`game-service`, `login-store`, `backend`, `fronted`) con su propio `pom.xml`, por indicación del profesor (no monolito).

## Decisiones de casos de uso
- Decisión previa del usuario: una clase por caso de uso con `execute(Command)`, **sin** `UseCase<I,O>` genérico.
- **El profesor ha dado** `UseCase` con `Output execute(Input)` (`Input.get(String key)`; `Output.status()` y `result()` como `byte[]`) y `GameStore` (`load`/`save` de `String`). **Pendiente de decidir** si se adopta tal cual o se adapta (ver 01-estado).
- Puertos de salida: `GameStore` (profesor) / `GameRepository` propio, y `Clock`.
- Agregado `Game`: id, código, jugadores, historial de movimientos, estado, resultado.
- Timeout de inactividad (opcional): comprobación perezosa, pierde el bando al que le toca mover.

## Decisión de autenticación y usuarios (25 nov; sustituye a "Decisión de LDAP" y "Decisión de usuarios y datos" del 23 nov)
- **LDAP descartado** (no es obligatorio; era idea inicial del usuario). Motivo: no hay un directorio externo que compartir; añadía un contenedor, una librería (UnboundID), un `.ldif` y una compensación sin transacción en el registro. Se cuenta en el README como alternativa: sería otro adaptador de `SessionHandler` sin tocar `LoginUseCase`.
- **SQLite descartado** para usuarios: es una librería embebida (un fichero); dos servicios en contenedores distintos no pueden compartirlo de forma fiable (bloqueos de fichero en volúmenes). Para compartir datos entre servicios hace falta un servidor de BD → **MySQL**.
- **Juntar login y registro en un `auth-service`: descartado** por el usuario (se busca la máxima modularidad). Se mantienen `login-service` y `register-service` separados.
- **MySQL compartido** entre `login-service` y `register-service` (contenedor `mysql`, imagen oficial `mysql:8.4` LTS). Decisión consciente frente a "una BD por servicio": el esquema de autenticación es común a los dos; se limita con **un usuario de MySQL por servicio y `GRANT` mínimos**. Si cambia el esquema hay que revisar ambos servicios (justificarlo en el README).
- **Modelo tipo `/etc/passwd` + `/etc/shadow`** (idea propia del usuario), dos tablas en la **misma base** (las claves foráneas no cruzan bases):
  - `users` (≈ passwd, datos públicos): `id` PK, `username` `UNIQUE`, `display_name`, `created_at`…
  - `credentials` (≈ shadow): `user_id` PK y FK → `users(id)` `ON DELETE CASCADE`, `password_hash`, `updated_at`. Relación 1 a 1.
  - Permisos: `register` → `INSERT` en `users` y `credentials`; `login` → `SELECT` en las dos, sin escribir. Un futuro lector de perfiles tendría `SELECT` solo en `users` (como `passwd` legible y `shadow` no).
- **Contraseñas con hash lento y sal, nunca cifradas ni en claro:** bcrypt (`org.mindrot:jbcrypt`) o Argon2id (p. ej. Password4j), detrás de un puerto `PasswordHasher` (`hash`, `matches`) con doble trivial en los tests.
- **Registro atómico:** insertar en `users` y `credentials` en **una transacción** de MySQL (desaparece la compensación que exigía LDAP).
- **Login:** se conserva el puerto `SessionHandler` y `LoginUseCase` del esqueleto; el adaptador `LdapSessionHandler` se sustituye por uno de MySQL (p. ej. `MySqlSessionHandler`) que comprueba el hash. Mensaje de error genérico ("usuario o contraseña incorrectos", sin decir cuál falla). Validación de entrada en el caso de uso.
- **Tests:** casos de uso con repositorio en memoria (como `InMemoryGameStore`); el adaptador MySQL, si se prueba, con Docker (p. ej. Testcontainers) o a mano.
- **Configuración:** URL, usuario y contraseña de MySQL por variables de entorno; `.env` en el `.gitignore` y un `.env.example` versionado; usuario de prueba solo en el script de arranque, nunca uno real.
- **Abierto:**
  - Sesión tras el login: cómo sabe el `backend` (gateway) quién es el jugador (token UUID en una tabla `sessions` o JWT). El `playerId` no debe venir del cliente.
  - Papel de `player-service`: los perfiles básicos ya están en `users`. Opciones: quitarlo, o dejarlo como lector (`SELECT` solo en `users`) para búsqueda de jugadores y perfil público.
  - Historial y estadísticas: siguen fuera de MySQL (`game-service` con ficheros y `analytics-service` con marts). Camino A (`GET /games?playerId=…`) en revisión.
- Prioridad acordada: primero el núcleo (MakeMove, frontend, gateway), luego login/registro.

## Data lake simplificado (7 dic; sustituye a la ingesta `POST /events` de abajo)
- **Escribe el lago `game-service`**, con el listener `DataLakeGameEventListener` (Observer), en el volumen `datalake-data` (`LAKE_DIR=/datalake`). Es el único escritor.
- **`analytics-service` lo lee** montando el mismo volumen en **solo lectura** (`:ro`) y es el dueño de los marts (tablas MySQL, base `analytics`).
- El lago no "pertenece" a ninguno de los dos: es un volumen de Docker; el contrato entre ellos es el formato de la línea JSONL.
- Motivo: sin HTTP entre servicios (sin reintentos ni qué hacer si `analytics-service` está caído) y menos código. Evolución si emitieran eventos más servicios: volver a la ingesta `POST /events` en `analytics-service` (único escritor) o un broker.

## Respuestas del profesor (7 dic, contadas por el usuario)
- **Gateway:** nginx con `auth_request` le sirve; no hace falta el módulo `backend`.
- **Observer:** le sirve la variante (sujeto `GameEventPublisher` aparte, `Game` inmutable) mientras cumpla el comportamiento de observable/listener.
- **Esqueleto de mediados de diciembre:** se ignora; se defiende lo que esté hecho.
- **Data lake:** es la idea propia principal; debe ser sencillo y explicable.

## Eventos, data lake y data marts (24 nov, explicado por el profesor)
- **Estado ≠ eventos.** El `GameStore` (estado actual de cada partida) **no cambia**. Además, los casos de uso publican **eventos** (hechos ocurridos) que van al data lake. No es Event Sourcing: el estado no se reconstruye desde los eventos.
- **Arquitectura elegida: Kappa** (un solo camino de streaming; para corregir o cambiar una vista se borra y se reprocesa el log desde el principio). Lambda descartada: dos implementaciones (batch + speed) sin beneficio con nuestro volumen. Justificarlo en el README.
- **Puerto de salida `EventPublisher`** (`application.ports`) en cada servicio que emite eventos; adaptador HTTP en `infrastructure`; doble en memoria en los tests.
- **Eventos de `game-service`:** `GameCreated` (Create), `PlayerJoined` (Join), `MoveMade` (Update: movimiento `"e2e4"`, turno, estado resultante), `GameFinished` (mate/ahogado; más adelante rendición/timeout).
- **Formato del evento:** `eventId` (UUID, evita procesar dos veces), `type` (qué pasó), `service` (quién lo generó), `occurredAt` (ISO) + datos propios (`gameId`, `playerId`, `result`…). Solo `playerId`, sin nombres ni datos personales.
- **El evento NO lleva a qué mart va.** Motivos: un evento alimenta varios marts; un mart nuevo no encontraría su etiqueta en eventos antiguos (el lago no se reescribe); el productor no debe conocer a los consumidores. La tabla `type → marts` vive **solo en el proyector**.
- **`analytics-service`** (microservicio nuevo, **no** en el `backend`/gateway, que no tiene datos ni dominio): custodio del lago y de los marts.
  - Ingesta: `POST /events` desde los demás servicios → añade el evento al lago (un solo escritor: evita escrituras concurrentes desde varios contenedores).
  - Proyector: tras cada ingesta aplica los eventos nuevos a los marts. Cada mart guarda `lastEvent` para continuar tras un reinicio sin contar dos veces.
  - API de lectura: `GET /stats?playerId=…`, `GET /openings`…; el gateway enruta hacia ella.
  - Hexagonal: casos de uso `IngestEvent`, `ProjectEvents`, consultas (`GetPlayerStats`…); puertos `EventLog` y `MartStore`; adaptadores `FileEventLog` (`.jsonl`), `FileMartStore` (JSON), Javalin.
- **El lago es global en contenido** (eventos de todos los servicios, por zonas: `datalake/<servicio>/<fecha>.jsonl`), aunque lo escriba un único servicio. No contradice "una BD por servicio": es analítico, solo se añade y nadie lo usa para funcionar. Alternativa descartada por ahora: lago como almacenamiento puro (volumen compartido u objeto tipo MinIO/S3) donde cada servicio escribe directamente.
- ~~**Almacenamiento:** marts en ficheros JSON~~ → **sustituido el 7 dic (decisión del usuario, opción C):** el **lago** son ficheros JSONL en bruto (solo se añade) y los **marts son tablas en MySQL**, en una base aparte `analytics` del mismo servidor, con usuario `analytics` y permisos mínimos. Motivo: el usuario entiende que es lo que espera el profesor (lago en bruto → marts estructurados). Diseño concreto propuesto el 7 dic en 01-estado.
- **Tabla del proyector (inicial):** `GameCreated` → historial; `MoveMade` (primer movimiento) → aperturas; `GameFinished` → estadísticas del jugador + historial.
- **Límites a documentar:** guardar la partida y publicar el evento son dos escrituras sin transacción (pueden descuadrarse); reprocesar un lago muy grande sería lento.
- **Abierto:** proyectar tras cada ingesta (preferido) o periódicamente; si el historial lo sirve `analytics-service` o `player-service` se lo pide (sustituiría el camino A); nombres visibles en los marts → obtenerlos de `users` (MySQL) al consultar, a través del servicio que tenga permiso de lectura. Preguntar al profesor si espera un broker real (Kafka) o basta un log en ficheros, y si los marts deben ser un servicio aparte.

## Notas de Java acordadas
- Records; `Set.copyOf`/`List.copyOf`/`Stream.toList()` inmutables; `EnumSet.noneOf(X.class)` (necesita el objeto Class por el borrado de genéricos); copiar con `new ArrayList<>(...)` antes de `addAll`.
- Comparar constantes enum, no `char`/`int`.
- `Square.at(int file, int rank)` recibe la columna primero; `Rank` R1..R8 (ordinal 0..7).
- Ley de Demeter: se tolera encadenar en records; preguntar mediante métodos como `pieceAt`.
- `throw` lanza, `throws` declara; las excepciones unchecked heredan de `RuntimeException`.

## Pruebas
- JUnit Jupiter 6.1.3 + AssertJ 3.27.7 (según el pom de `game-service`); Javalin 7.2.4 y Gson 2.15.0 como dependencias de compilación. Tests basados en FEN con `FenPositionDeserializer/Serializer`. Expectativas verificadas con python-chess.

## Higiene de git
- Repo remoto: `https://github.com/sergtoten/chess-software.git` (debe ser público). `.idea/` fuera del repo (hoy tiene archivos versionados); sin binarios (`*.class`, `*.jar`, `target`); sin rutas personales ni credenciales; commits progresivos y con mensaje útil.
