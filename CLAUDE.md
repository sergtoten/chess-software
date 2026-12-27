# chess-software

Proyecto de Ingeniería de Software 2 (ULPGC): sistema de salas para jugar al ajedrez,
en Java 27 con arquitectura hexagonal. Entrega: **11 de enero de 2027**.
Estoy integrando el esqueleto del profesor (UseCase, GameStore, FileGameStore, Javalin).

## Estructura (modular a propósito)
- Módulos independientes, cada uno con su `pom.xml`: `game-service`, `login-store`, `backend`, `fronted`.
- **No existe `pom.xml` raíz y es intencionado** (el profesor no quiere un monolito).
  No crear uno ni "arreglarlo". Se compila y se prueba módulo a módulo.

## Compilar y probar (Windows, Git Bash)
`mvn` no está en el PATH y el `java` del PATH es el 26; el pom exige 27.
```bash
export JAVA_HOME="$HOME/.jdks/openjdk-27.0.1.0.3"
MVN="$LOCALAPPDATA/Programs/IntelliJ IDEA/plugins/maven-plugin/lib/maven3/bin/mvn"
"$MVN" -B -f game-service/pom.xml test        # compilar + tests de game-service
"$MVN" -B -f game-service/pom.xml compile     # solo compilar
"$MVN" -B -f login-store/pom.xml compile      # otro módulo: cambiar la ruta del -f
"$MVN" -B -f game-service/pom.xml test -Dtest=GameRulesTest   # una sola clase de test
```
También vale entrar en la carpeta del módulo y ejecutar `"$MVN" test`.
Tests: `game-service/src/test/java/tests/` (JUnit Jupiter + AssertJ, basados en FEN).

## Memoria del proyecto
@docs/01-estado.md
@docs/02-enunciado.md
@docs/03-reglas-y-decisiones.md
@docs/04-proyecto.md

## Reglas de trabajo
- **Solo marcar algo como "hecho" si yo lo confirmo explícitamente.** Lo que veas en el
  código va en `docs/01-estado.md` como "detectado, pendiente de confirmación".
- Revisar mi código contra el enunciado (`docs/02-enunciado.md`) y **avisarme** de los
  errores; no corregirlos sin preguntar.
- Prefiero escribir el código yo y que se me revise. Si digo "no necesito código", dar solo guía.
- **Validar solo donde aporta seguridad.** Sí en los puntos por donde entra lo que
  manda un usuario: casos de uso, servicios y adaptadores de entrada (HTTP/Javalin,
  deserializar datos que vienen de fuera). Ahí hay que rechazar ids inexistentes,
  movimientos ilegales, datos incompletos o mal formados, y que un jugador actúe
  fuera de turno o en una partida ajena.
  No en el modelo ni en el código interno que solo recibe datos ya validados:
  nada de null-checks repetidos ni try/catch "por si acaso".
  Si dudo de que un caso lo merezca, preguntar antes de añadirlo.
- **Preguntarme antes de hacer cambios grandes** (varios archivos, mover paquetes,
  cambiar contratos o puertos, tocar el esqueleto del profesor).
- No hacer commits ni push salvo que lo pida.

## Arquitectura hexagonal
- Las dependencias apuntan hacia dentro. El modelo (`application.model`, `application.model.board`)
  **no importa** nada de `application.domain.service`, `application.ports` ni `infrastructure`.
- Servicios de dominio (`application.domain.service`) dependen solo del modelo.
- Puertos en `application.ports`; adaptadores (FEN, ficheros, Javalin) en `infrastructure.adapters`.
- Los casos de uso no dependen de Javalin ni de ningún framework HTTP.
- **Sin dependencias circulares** (p. ej. `Board` no recibe `GameRules`; `Position` no usa servicios).
- Los símbolos FEN viven solo en los adaptadores.

## Privacidad del repositorio
`docs/` y `CLAUDE.md` **sí se suben** al repo (el profesor lo pide, 26 dic 2026).
Como `chess-software` es público, no escribir en ellos contraseñas, correos,
rutas personales ni otros datos privados.

## Al terminar una tarea
1. Actualizar `docs/01-estado.md` (sección "Detectado…" y "Pendiente").
2. Proponerme qué elementos pasar a "Hecho"; no moverlos hasta que lo confirme.
