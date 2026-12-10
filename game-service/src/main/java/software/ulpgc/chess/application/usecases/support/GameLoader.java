package software.ulpgc.chess.application.usecases.support;

import software.ulpgc.chess.application.domain.service.DisconnectionPolicy;
import software.ulpgc.chess.application.domain.service.InactivityPolicy;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.ports.deserializer.GameDeserializer;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.persistence.PresenceTracker;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;

import java.time.Instant;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public class GameLoader {

    private final GameStore store;
    private final GameDeserializer deserializer;
    private final GameSerializer serializer;
    private final PresenceTracker presence;
    private final DisconnectionPolicy disconnection;
    private final InactivityPolicy inactivity;
    private final Clock clock;
    private final GameEventPublisher events;

    public GameLoader(GameStore store, GameDeserializer deserializer, GameSerializer serializer,
                      PresenceTracker presence, DisconnectionPolicy disconnection, InactivityPolicy inactivity,
                      Clock clock, GameEventPublisher events) {
        this.store = store;
        this.deserializer = deserializer;
        this.serializer = serializer;
        this.presence = presence;
        this.disconnection = disconnection;
        this.inactivity = inactivity;
        this.clock = clock;
        this.events = events;
    }

    public Optional<Game> load(String gameId, Optional<String> playerId) {
        Optional<Game> stored = store.load(gameId).map(deserializer::deserialize);
        if (stored.isEmpty()) return Optional.empty();
        Instant now = clock.now();
        Game game = endIfExpired(stored.get(), now);
        recordPresence(game, playerId, now);
        return Optional.of(game);
    }

    private void recordPresence(Game game, Optional<String> playerId, Instant now) {
        playerId.flatMap(game::colorOf).ifPresent(color -> presence.touch(game.id(), color, now));
    }

    private Game endIfExpired(Game game, Instant now) {
        Optional<Game> ended = Stream.of(abandonedBy(game, now), inactivity.check(game, now))
                .flatMap(Optional::stream)
                .min(Comparator.comparing(Game::lastActivity));
        ended.ifPresent(this::saveAndAnnounce);
        return ended.orElse(game);
    }

    private Optional<Game> abandonedBy(Game game, Instant now) {
        Optional<Instant> white = presence.lastSeen(game.id(), Color.White);
        Optional<Instant> black = presence.lastSeen(game.id(), Color.Black);
        return disconnection.check(game, white, black, now);
    }

    private void saveAndAnnounce(Game finished) {
        store.save(finished.id(), serializer.serialize(finished));
        events.publish(GameFinished.of(finished));
    }
}
