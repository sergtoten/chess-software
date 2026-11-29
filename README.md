# chess-software

Proyecto de Ingeniería de Software II (GII, ULPGC).

## OBJETIVO
El objetivo de este proyecto es desarrollar un sistema para jugar al ajedrez entre dos personas a través del navegador.
Un jugador crea una sala y recibe un código de seis caracteres; el otro lo introduce para unirse
y la partida empieza. El backend valida cada movimiento según las reglas implementadas y guarda
la partida (jugadores, movimientos, estado y fechas) para poder consultarla después.

El sistema está dividido en piezas independientes con contratos explícitos entre ellas:

- **Frontend**: aplicación web en HTML y JavaScript (módulos ES, sin framework), servida por nginx.
- **game-service**: microservicio en Java 27 con Javalin que gestiona salas, partidas y reglas,
  con persistencia en ficheros JSON.
- **Usuarios** (en desarrollo): `register-service` y `login-service` comparten una base de datos
  MySQL con permisos mínimos por servicio.

Tanto el backend como el frontend siguen una arquitectura hexagonal proporcionada a su alcance:
dominio y casos de uso en el centro, puertos definidos por la aplicación y adaptadores para HTTP,
persistencia e interfaz. Todo el sistema se levanta con Docker Compose.

## Cómo compilar y ejecutar

### Con Docker

**Requisito:** Docker Desktop.

```bash
cp .env.example .env          # en PowerShell: Copy-Item .env.example .env
docker compose up -d --build
```

Abrir **http://localhost:8000**. Para probar dos jugadores, usar dos pestañas.
La primera vez tarda unos minutos porque compila el backend y pasa los tests.

Para parar: `docker compose down` (`down -v` borra también las partidas y la base de datos).

### Sin Docker

**Requisitos:** JDK 27, Maven, Python 3 y Node.js.

1. Ejecutar `software.ulpgc.chess.Main` (módulo `game-service`) con la variable
   `CORS_ORIGIN=http://localhost:5500`.
2. Desde `frontend/public`: `python -m http.server 5500` y abrir http://localhost:5500.

### Tests

```bash
mvn -f game-service/pom.xml test
cd frontend && npm test
```

## Dependencias y versión de JDK
### Dependencias
- **Java**: Javalin, Gson, JUnit Jupiter (tests), AssertJ (tests)
- **Docker**: maven:3-eclipse-temurin-27, eclipse-temurin:27-jre, nginx:stable, mysql:8.4, adminer
### Version JDK
- JDK 27

