# chess-software

Proyecto de Ingeniería de Software II (GII, ULPGC).

## Objetivo

El objetivo de este proyecto es desarrollar un sistema para jugar al ajedrez entre dos personas a través del navegador.
Cada jugador tiene una cuenta. Uno crea una sala y recibe un código de seis caracteres; el otro lo introduce para
unirse y la partida empieza. El backend valida cada movimiento según las reglas implementadas y guarda la partida
(jugadores, movimientos, estado y fechas) para poder consultarla después.

Reglas implementadas: movimiento de todas las piezas, enroque, promoción, comer al paso, jaque, jaque mate, ahogado
y reclamación de tablas por la regla de los 50 movimientos. Quedan fuera la triple repetición y el material
insuficiente. Una partida también termina por rendición, por desconexión de un jugador y por inactividad.

El sistema está dividido en piezas independientes con contratos explícitos entre ellas:

- **Frontend**: aplicación web en HTML y JavaScript (módulos ES, sin framework), servida por nginx.
- **nginx**: además de servir la web, actúa de pasarela. Reparte las peticiones a cada servicio y comprueba la
  sesión del jugador antes de dejarlas pasar a `game-service` y `analytics-service`.
- **game-service**: microservicio en Java 27 con Javalin que gestiona salas, partidas y reglas, con persistencia
  en ficheros JSON. Publica un evento por cada cambio relevante de una partida.
- **register-service** y **login-service**: alta de usuarios e inicio de sesión sobre una base de datos MySQL,
  con una cuenta de MySQL por servicio y permisos mínimos. Las contraseñas se guardan con bcrypt.
- **analytics-service**: idea propia del proyecto. Los eventos de `game-service` se guardan como un registro de
  solo añadir (*data lake*, ficheros JSONL) y este servicio los proyecta a tablas MySQL para ofrecer el historial
  de partidas y las estadísticas de cada jugador.

Tanto el backend como el frontend siguen una arquitectura hexagonal proporcionada a su alcance: dominio y casos de
uso en el centro, puertos definidos por la aplicación y adaptadores para HTTP, persistencia e interfaz.
Todo el sistema se levanta con Docker Compose.

## Cómo compilar y ejecutar

**Requisito:** Docker Desktop (o Docker con Compose v2) en marcha. No hace falta instalar Java, Maven ni Node.js:
los servicios se compilan dentro de Docker.

### Arranque con el lanzador (Windows)

Doble clic en **`start.cmd`**. El lanzador:

1. Comprueba que Docker responde.
2. Crea el fichero `.env` a partir de `.env.example` si no existe (con contraseñas de ejemplo, válidas para uso local).
3. Construye y arranca todos los contenedores.
4. Espera a que la web responda y abre **http://localhost:8000** en el navegador.

La primera vez tarda unos minutos, porque compila los cuatro servicios Java y pasa sus tests. Las siguientes
veces usa la caché y arranca en unos segundos. Se puede ejecutar tantas veces como se quiera: levanta lo que falte y
deja como está lo que ya funciona.

Para parar, doble clic en **`stop.cmd`**. Se eliminan los contenedores, pero las partidas, los usuarios y el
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
   `-`; contraseña de 8 a 72 bytes).
2. Crear una sala: aparece un código de seis caracteres.
3. En otra pestaña o ventana privada, crear una segunda cuenta e introducir el código para unirse. Cada pestaña
   guarda su propia sesión, así que pueden jugar dos cuentas distintas a la vez.
4. Mover piezas. En el lobby, "Mis partidas" muestra el historial y las estadísticas, y permite reabrir una partida.

### Servicios y puertos

| Servicio | Acceso desde el equipo | Notas |
|---|---|---|
| Web y API (nginx) | http://localhost:8000 | Única entrada del sistema; la API cuelga de `/api/` |
| MySQL | `127.0.0.1:3306` | Solo accesible desde el propio equipo |
| Adminer | http://localhost:8081 | Cliente web de MySQL, solo para depurar |
| `game-service`, `login-service`, `register-service`, `analytics-service` | no publicados | Solo se alcanzan a través de nginx, dentro de la red de Docker |

### Configuración y datos

- Las contraseñas de MySQL se leen del fichero `.env`, que no se versiona. `.env.example` trae valores de ejemplo
  (`cambiame`): sirven para probar en local, pero hay que cambiarlos en cualquier otro uso. Si ya existe el volumen
  de MySQL, cambiarlas no tiene efecto hasta borrarlo con `docker compose down -v`.
- Los datos se guardan en volúmenes de Docker: `games-data` (partidas), `mysql_data` (usuarios, sesiones y marts) y
  `datalake-data` (eventos). Sobreviven a `stop.cmd`, a `docker compose down` y a reiniciar el equipo.
- Los registros de cada servicio se escriben en la carpeta `logs/` del proyecto.

### Tests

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

- JDK 27 (solo necesario para compilar o probar fuera de Docker)

### Dependencias

- **Java**: Javalin 7.2.4, Gson 2.15.0, Logback 1.5.18 (registros), MySQL Connector/J 26.10.0 y bcrypt 0.10.2
  (`login-service`, `register-service` y `analytics-service` usan MySQL; bcrypt solo los dos primeros),
  JUnit Jupiter 6.1.3 y AssertJ 3.27.7 (tests).
- **Frontend**: ninguna. JavaScript nativo; los tests usan el ejecutor de Node.js (`node --test`), sin paquetes.
- **Docker**: `maven:3-eclipse-temurin-27` (compilación), `eclipse-temurin:27-jre` (ejecución de los servicios),
  `nginx:stable`, `mysql:8.4` y `adminer`.
