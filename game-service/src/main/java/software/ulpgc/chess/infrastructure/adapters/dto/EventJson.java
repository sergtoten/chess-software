package software.ulpgc.chess.infrastructure.adapters.dto;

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
