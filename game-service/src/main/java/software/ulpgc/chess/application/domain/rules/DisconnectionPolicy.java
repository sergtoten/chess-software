package software.ulpgc.chess.application.domain.rules;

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
        return !game.isInProgress() ? Optional.empty() : abandon(game, whiteSeen, blackSeen, now);
    }

    private Optional<Game> abandon(Game game, Optional<Instant> whiteSeen, Optional<Instant> blackSeen, Instant now) {
        Instant white = whiteSeen.orElse(game.lastActivity());
        Instant black = blackSeen.orElse(game.lastActivity());
        Color loser = loserOf(white, black, game.turn());
        Instant lastSeen = loser == Color.White ? white : black;
        return isExpired(lastSeen, now) ? Optional.of(game.abandon(loser, lastSeen.plus(limit))) : Optional.empty();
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
