package software.ulpgc.chess.infrastructure.adapters.dto;

/**
 * Una línea del data lake. Es el contrato con game-service, que la escribe con su propio EventJson:
 * si cambia el formato hay que cambiar los dos.
 */
public record EventJson(
        String eventId,
        String type,
        String occurredAt,
        String gameId,
        String playerId,
        String color,
        String roomCode,
        String move,
        String status,
        String result,
        String reason
) {
}
