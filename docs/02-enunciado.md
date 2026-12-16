# 02 · Enunciado (Ingeniería de Software 2, ULPGC): "Sistema de salas para jugar al ajedrez"

Fuente: PDF del enunciado (arquitectura de sistemas, frontend, backend y arquitectura hexagonal). Este documento recoge todo su contenido para no tener que consultar el PDF.

## 1. Objetivos
- **Proyecto individual, no kata**: no se repite ni lleva vídeo. Se entrega en **repositorio público**. El **README es la explicación evaluable**: ejecución de frontend y backend, arquitectura de sistemas, arquitectura hexagonal, capturas obligatorias, verificación e ideas propias.
- Sistema para crear salas de ajedrez y jugar partidas entre usuarios, con separación clara frontend/backend.
- Debe permitir: crear una sala, unirse a una existente, jugar o reproducir una partida desde el frontend, comunicar frontend con backend y registrar la información esencial de las partidas para consultarla después.
- Dos aplicaciones coordinadas con **contratos explícitos**. Ambas aplican arquitectura hexagonal proporcionada al alcance: dominio y casos de uso en el centro, puertos definidos por la aplicación, adaptadores para UI, HTTP, persistencia o comunicación.
- Ideas propias animadas: salas privadas con código, invitaciones, lista de salas disponibles, chat de sala, modo espectador, historial de partidas, reloj, análisis básico de movimientos, pequeñas mejoras de experiencia.

Competencias: arquitectura de sistemas con contratos; frontend con tablero, creación de salas e interacción básica; backend con API o comunicación bidireccional; hexagonal en backend (casos de uso, puertos de entrada/salida, adaptadores); hexagonal ligera en frontend (interfaz, casos de uso de interacción, puerto de servicio, adaptador de comunicación); modelar usuarios, partidas, movimientos y estados; registrar partidas de forma persistente; poner en contacto usuarios (salas, invitaciones, emparejamiento, códigos); separar interfaz, comunicación, dominio, persistencia y configuración; documentar ejecución local.

## 2. Requisitos
- Al menos **frontend y backend**. El frontend permite crear/entrar en sala y ofrece un tablero para mover o reproducir una partida. El backend coordina salas, usuarios o sesiones, registra partidas y ofrece un mecanismo para poner en contacto a dos usuarios.
- Idea base: un usuario crea una sala y otro se une. También se aceptan invitaciones, emparejamiento sencillo, lista de salas, modo espectador, chat, reproducción de partidas registradas.
- **No es obligatorio un motor de ajedrez completo ni IA.** Sí debe quedar claro qué reglas se validan, qué movimientos se registran y qué responsabilidades son del frontend y del backend.
- La arquitectura se explica en **dos niveles**: sistemas (frontend, backend, base de datos, contratos) e interna (puertos y adaptadores en cada aplicación).

### Desarrollo e ideas propias
Construcción progresiva con commits que muestren avance real y una **aportación personal** (mejora funcional, decisión de arquitectura, detalle de comunicación o mejora de experiencia) justificable en el README. Pasos sugeridos:
1. Diseñar el modelo mínimo: usuario, partida, movimiento, estado de partida y resultado si procede.
2. Definir contratos frontend/backend: rutas HTTP para salas y partidas, eventos WebSocket, mensajes de socket u otra alternativa documentada.
3. Backend hexagonal: crear salas, unirse, registrar movimientos, consultar histórico.
4. Frontend con separación entre UI del tablero, casos de uso de interacción y adaptador de comunicación.
5. Mecanismo para conectar usuarios: sala compartida, invitación, emparejamiento simple, código de sala o lista de salas.
6. Idea propia ajustada al alcance, descrita en el README.
7. Cerrar con persistencia, tratamiento de errores, capturas obligatorias y verificación reproducible.

### Requisitos funcionales
1. Frontend con tablero visible, creación o selección de sala e interacción mínima.
2. Backend ejecutable de forma independiente.
3. Comunicación frontend/backend por HTTP, WebSocket, sockets u otra alternativa documentada.
4. Contrato documentado: rutas, eventos, mensajes, cuerpos JSON o protocolo.
5. Backend hexagonal: dominio, casos de uso, puertos y adaptadores.
6. Frontend con hexagonal ligera: UI como adaptador de entrada, puerto de servicio y adaptador HTTP/WebSocket/socket.
7. Registro persistente de partidas con identificador de sala o partida, jugadores, movimientos y fecha o estado.
8. Mecanismo para poner usuarios en contacto: sala, invitación, emparejamiento o código compartido.
9. Consulta del estado de una partida o de su histórico.
10. Gestión de errores: partida inexistente, movimiento inválido según las reglas implementadas, usuario desconectado, datos incompletos.
11. Configuración documentada de puertos, base de datos y ejecución.

### Criterios de diseño
- El frontend no escribe directamente en la base de datos.
- El backend no depende de componentes visuales del frontend.
- El modelo de partida está separado de la capa de transporte.
- La persistencia queda encapsulada en un adaptador de salida que implementa un puerto definido por la aplicación.
- Los casos de uso del backend no dependen del framework HTTP/WebSocket/socket.
- La UI del frontend no construye directamente peticiones o mensajes de red si puede delegar en un puerto de servicio.
- El adaptador de comunicación del frontend es sustituible por un mock o doble de prueba.
- La validación de movimientos se documenta: reglas completas, subconjunto implementado o límites explícitos.
- No subir bases de datos con datos personales ni credenciales.
- Evitar rutas absolutas y configuración fija de máquina local.

### Verificación esperada
- Ejecutar backend y frontend desde una copia limpia del repositorio.
- Crear una sala, unir dos usuarios y registrar varios movimientos.
- Conectar dos frontends o simular dos usuarios sobre la misma sala.
- Consultar el histórico de una partida registrada.
- Probar un movimiento o petición inválida y documentar la respuesta.
- Sustituir al menos un adaptador por un doble de prueba (o demostrar cómo hacerlo sin tocar el caso de uso).
- Reiniciar el backend y comprobar que la persistencia conserva las partidas (si es la opción implementada).

## 3. Entregables
### 3.1 Repositorio
- Se llama **`chess-software`** (`https://github.com/[tu cuenta]/chess-software`). **Público.**
- La rama principal contiene la versión final evaluable.
- Commits con avance progresivo: creación, implementación, verificación, refactorización, documentación.
- Sin binarios ni resultados de compilación: `target`, `out`, `build`, `bin`, `.class`, `.jar`, `.war`, `.zip`, `.exe`, artefactos temporales.
- `.gitignore` adecuado para Java e IntelliJ IDEA.
- Incluir `pom.xml` o `build.gradle`, `src`, `README.md` y recursos pequeños imprescindibles.
- Nunca credenciales, tokens, claves de API ni rutas personales.

### 3.2 Contenido del README
Objetivo · cómo compilar y ejecutar · dependencias y versión de JDK · estructura y clases principales · arquitectura de sistemas (frontend, backend, BD, contrato) · hexagonal del backend con clases/paquetes/módulos concretos · hexagonal ligera del frontend con clases/paquetes/módulos concretos · cómo ejecutar backend y frontend (puertos, BD, dependencias) · modelo de datos (usuarios, salas, partidas, movimientos) · mecanismo para conectar usuarios · idea propia y justificación · **capturas obligatorias** (tablero funcionando, sala, partida o histórico registrado) · verificación realizada (pruebas automatizadas o comprobaciones manuales documentadas).

Debe quedar claro: diagrama simple de arquitectura de sistemas; hexagonal backend; hexagonal ligera frontend; ejecución; contrato de comunicación; modelo de datos; mecanismo de salas; capturas (tablero, creación/unión a sala, partida/histórico); idea propia y por qué mejora el trabajo; **límites conocidos** (reglas de ajedrez implementadas, persistencia, concurrencia, comunicación).

### Elementos finales a entregar
Repositorio `chess-software`; README con ejecución, arquitectura y configuración; explicación de ideas propias; capturas obligatorias; evidencia de verificación de comunicación frontend/backend y registro de partidas.

## 4. Evaluación
| Criterio | Peso | Evidencias esperadas |
|---|---|---|
| Cumplimiento funcional | 25 % | Usar un tablero, conectar usuarios y registrar partidas con flujos principales completos |
| Arquitectura de sistema y hexagonal | 25 % | Frontend, backend, contratos, puertos, casos de uso y adaptadores separados con responsabilidades reconocibles |
| Persistencia y trazabilidad | 15 % | Partidas, usuarios y movimientos registrados de forma consultable y reproducible |
| Aportación propia | 15 % | Idea propia justificada, visible en el software y coherente con el objetivo |
| README | 15 % | Permite instalar, ejecutar, entender la arquitectura, ver capturas y probar el sistema |
| Verificación | 5 % | Pruebas automatizadas o comprobaciones manuales documentadas de frontend, backend y casos de error |

### Checklist antes de entregar
- Compila desde cero.
- README explica objetivo, ejecución y dependencias.
- Sin rutas absolutas personales ni credenciales.
- Los commits permiten entender el avance.
- Frontend y backend se ejecutan y comunican de forma reproducible.
- README con capturas obligatorias del tablero y del registro/histórico.
- Mecanismo de conexión de usuarios explicado y probado.
- Separadas interfaz, comunicación, dominio y persistencia.
