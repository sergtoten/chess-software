# Diagramas

Diagramas de arquitectura de `chess-software`: uno general del sistema y uno por microservicio. Cada diagrama está en
dos formatos: `.drawio`, que se edita con draw.io, y `.drawio.svg`, la imagen que se ve aquí.

## Sistema completo

El navegador solo habla con nginx, que sirve la web, comprueba la sesión y reparte las peticiones entre los cuatro
microservicios. MySQL guarda las cuentas y las estadísticas; las partidas y los eventos van en ficheros. Todo se
ejecuta en contenedores de Docker.

![Arquitectura del sistema](chess-software.drawio.svg)

## game-service

Gestiona las salas y las partidas, y valida cada movimiento con las reglas del ajedrez. Guarda cada partida en un
fichero JSON y, por cada cambio relevante, publica un evento que se añade al data lake. También da por terminada una
partida cuando un jugador se desconecta o deja de mover.

![Arquitectura de game-service](game-service/game-service.drawio.svg)

## login-service

Inicia y cierra sesiones. Comprueba la contraseña contra su hash bcrypt y entrega un token aleatorio que dura 24 horas.
nginx le pregunta por ese token antes de dejar pasar una petición a `game-service` o a `analytics-service`.

![Arquitectura de login-service](login-service/login-service.drawio.svg)

## register-service

Da de alta a los usuarios. Valida el nombre y la contraseña, calcula el hash bcrypt y guarda el usuario y sus
credenciales en una única transacción de MySQL. Su cuenta de MySQL solo puede insertar, no leer.

![Arquitectura de register-service](register-service/register-service.drawio.svg)

## analytics-service

Ofrece el historial y las estadísticas de cada jugador. Antes de cada consulta lee del data lake los eventos nuevos y
los aplica a sus tablas de MySQL, sin contar ninguno dos veces. Solo lee el data lake: quien escribe en él es
`game-service`.

![Arquitectura de analytics-service](analytics-service/analytics-service.drawio.svg)
