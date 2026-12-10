package software.ulpgc.chess.application.domain.service;

import software.ulpgc.chess.application.model.game.Game;

import java.time.Instant;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public class GameExpiry {

    private final DisconnectionPolicy disconnection;
    private final InactivityPolicy inactivity;

    public GameExpiry(DisconnectionPolicy disconnectionPolicy, InactivityPolicy inactivityPolicy) {
        this.disconnection = disconnectionPolicy;
        this.inactivity = inactivityPolicy;
    }

    public Optional<Game> check(Game game, Optional<Instant> whiteSeen, Optional<Instant> blackSeen, Instant now) {
        return Stream.of(disconnection.check(game, whiteSeen, blackSeen, now), inactivity.check(game, now))
                .flatMap(Optional::stream)
                .min(Comparator.comparing(Game::lastActivity));
    }

}
