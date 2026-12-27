package software.ulpgc.chess.infrastructure.adapters.dto;

import java.util.Map;

public record EventJson(
        String eventId,
        String type,
        String occurredAt,
        String gameId,
        Map<String, String> data
) {
}
