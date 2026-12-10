package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.model.game.Game;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public class InactivityPolicy {

    private final Duration limit;

    public InactivityPolicy(Duration limit) {
        this.limit = limit;
    }

    public Optional<Game> check(Game game, Instant now) {
        if (!game.isInProgress()) return Optional.empty();
        Instant deadline = game.lastActivity().plus(limit);
        if (now.isBefore(deadline)) return Optional.empty();
        return Optional.of(game.timeOut(game.turn(), deadline));
    }
}
