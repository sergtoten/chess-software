package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.model.Color;
import software.ulpgc.chess.application.model.GameRecord;
import software.ulpgc.chess.application.model.Outcome;
import software.ulpgc.chess.application.model.PlayerStats;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.LakeEvent;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.event.PlayerJoined;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

public class MartProjection {

    public Optional<GameRecord> apply(Optional<GameRecord> current, LakeEvent event) {
        return switch (event) {
            case GameCreated e -> Optional.of(GameRecord.created(e.gameId(), e.playerId(), e.color(), e.occurredAt()));
            case PlayerJoined e -> current.map(game -> game.withPlayer(e.playerId(), e.color()));
            case MoveMade e -> current.map(game -> game.withMove(e.status()));
            case GameFinished e -> current.map(game -> game.finished(e.result(), e.reason(), e.occurredAt()));
        };
    }

    public List<PlayerStats> statsAfter(GameRecord finished, Function<String, PlayerStats> currentStats) {
        if (finished.result().isEmpty()) return List.of();
        return Stream.of(Color.White, Color.Black)
                .flatMap(color -> playerOf(finished, color).stream()
                        .map(id -> currentStats.apply(id).with(Outcome.of(finished.result().get(), color))))
                .toList();
    }

    private Optional<String> playerOf(GameRecord game, Color color) {
        return color == Color.White ? game.whiteId() : game.blackId();
    }
}
