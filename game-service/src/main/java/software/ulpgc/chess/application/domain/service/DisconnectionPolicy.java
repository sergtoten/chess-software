package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public class DisconnectionPolicy {

    private final Duration limit;

    public DisconnectionPolicy(Duration limit) {
        this.limit = limit;
    }

    public Optional<Game> check(Game game, Optional<Instant> whiteSeen, Optional<Instant> blackSeen, Instant now) {
        if (!game.isInProgress()) return Optional.empty();
        Instant white = whiteSeen.orElse(game.lastActivity());
        Instant black = blackSeen.orElse(game.lastActivity());
        Color loser = loserOf(white, black, game.turn());
        Instant lastSeen = loser == Color.White ? white : black;
        if (!isExpired(lastSeen, now)) return Optional.empty();
        Instant deadline = lastSeen.plus(limit);
        return Optional.of(game.abandon(loser, deadline));
    }

    private Color loserOf(Instant white, Instant black, Color turn) {
        if (white.isBefore(black)) return Color.White;
        if (black.isBefore(white)) return Color.Black;
        return turn;
    }

    private boolean isExpired(Instant lastSeen, Instant now) {
        return !now.isBefore(lastSeen.plus(limit));
    }
}
