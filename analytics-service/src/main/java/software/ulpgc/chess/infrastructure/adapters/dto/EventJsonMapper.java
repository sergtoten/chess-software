package software.ulpgc.chess.infrastructure.adapters.dto;

import software.ulpgc.chess.application.model.Color;
import software.ulpgc.chess.application.model.GameResult;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.LakeEvent;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.event.PlayerJoined;

import java.time.Instant;

public final class EventJsonMapper {
    private EventJsonMapper() {}

    public static LakeEvent toEvent(EventJson json) {
        return switch (json.type()) {
            case "GameCreated" -> created(json);
            case "PlayerJoined" -> joined(json);
            case "MoveMade" -> moveMade(json);
            case "GameFinished" -> finished(json);
            default -> throw new IllegalArgumentException("Unknown event type: " + json.type());
        };
    }

    private static GameCreated created(EventJson json) {
        return new GameCreated(json.eventId(), json.gameId(), occurredAt(json),
                json.data().get("playerId"), color(json));
    }

    private static PlayerJoined joined(EventJson json) {
        return new PlayerJoined(json.eventId(), json.gameId(), occurredAt(json),
                json.data().get("playerId"), color(json));
    }

    private static MoveMade moveMade(EventJson json) {
        return new MoveMade(json.eventId(), json.gameId(), occurredAt(json),
                json.data().get("move"), json.data().get("status"));
    }

    private static GameFinished finished(EventJson json) {
        return new GameFinished(json.eventId(), json.gameId(), occurredAt(json),
                GameResult.valueOf(json.data().get("result")), json.data().get("reason"));
    }

    private static Instant occurredAt(EventJson json) {
        return Instant.parse(json.occurredAt());
    }

    private static Color color(EventJson json) {
        return Color.valueOf(json.data().get("color"));
    }
}
