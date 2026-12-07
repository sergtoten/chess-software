package tests.usecaseTest;

import software.ulpgc.chess.application.model.Color;
import software.ulpgc.chess.application.model.GameResult;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.LakeEvent;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.event.PlayerJoined;

import java.time.Instant;
import java.util.UUID;

/** Eventos del lago para los tests, cada uno con su eventId distinto (como los pone game-service). */
final class TestEvents {

    static GameCreated created(String gameId, String playerId, Color color, Instant at) {
        return new GameCreated(id(), gameId, at, playerId, color);
    }

    static PlayerJoined joined(String gameId, String playerId, Color color, Instant at) {
        return new PlayerJoined(id(), gameId, at, playerId, color);
    }

    static MoveMade move(String gameId, String move, String status, Instant at) {
        return new MoveMade(id(), gameId, at, move, status);
    }

    static GameFinished finished(String gameId, GameResult result, String reason, Instant at) {
        return new GameFinished(id(), gameId, at, result, reason);
    }

    /** Mate del loco completo: 7 eventos, ganan negras. */
    static LakeEvent[] foolsMate(String gameId, String white, String black, Instant at) {
        return new LakeEvent[]{
                created(gameId, white, Color.White, at),
                joined(gameId, black, Color.Black, at.plusSeconds(1)),
                move(gameId, "f2f3", "Ongoing", at.plusSeconds(2)),
                move(gameId, "e7e5", "Ongoing", at.plusSeconds(3)),
                move(gameId, "g2g4", "Ongoing", at.plusSeconds(4)),
                move(gameId, "d8h4", "Checkmate", at.plusSeconds(5)),
                finished(gameId, GameResult.BlackWins, "Checkmate", at.plusSeconds(5)),
        };
    }

    private static String id() {
        return UUID.randomUUID().toString();
    }
}
