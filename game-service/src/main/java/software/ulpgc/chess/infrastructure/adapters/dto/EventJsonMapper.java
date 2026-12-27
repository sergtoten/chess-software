package software.ulpgc.chess.infrastructure.adapters.dto;

import software.ulpgc.chess.application.model.event.*;
import software.ulpgc.chess.infrastructure.adapters.UciMoves;

import java.util.Map;
import java.util.UUID;

public final class EventJsonMapper {
    private EventJsonMapper() {}

    public static EventJson from(GameEvent event) {
        return switch (event) {
            case GameCreated e -> json(e, "GameCreated", created(e));
            case PlayerJoined e -> json(e, "PlayerJoined", joined(e));
            case MoveMade e -> json(e, "MoveMade", moveMade(e));
            case GameFinished e -> json(e, "GameFinished", finished(e));
        };
    }

    private static EventJson json(GameEvent event, String type, Map<String, String> data) {
        return new EventJson(UUID.randomUUID().toString(), type, event.occurredAt().toString(), event.gameId(), data);
    }

    private static Map<String, String> created(GameCreated event) {
        return Map.of("playerId", event.creatorId(),
                "color", event.creatorColor().name(), "roomCode", event.roomCode());
    }

    private static Map<String, String> joined(PlayerJoined event) {
        return Map.of("playerId", event.playerId(),
                "color", event.color().name());
    }

    private static Map<String, String> moveMade(MoveMade event) {
        return Map.of("playerId", event.playerId(),
                "color", event.color().name(), "move", UciMoves.toText(event.move()), "status", event.status().name());
    }

    private static Map<String, String> finished(GameFinished event) {
        return Map.of("result", event.result().name(),
                "reason", event.reason().name());
    }

}
