package software.ulpgc.chess.application.usecases.support;

import software.ulpgc.chess.application.domain.rules.GameExpiry;
import software.ulpgc.chess.application.ports.events.EventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.ports.deserializer.GameDeserializer;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.persistence.PresenceTracker;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;

import java.time.Instant;
import java.util.Optional;

public class GameLoader {

    private final GameStore store;
    private final GameDeserializer deserializer;
    private final GameSerializer serializer;
    private final PresenceTracker presence;
    private final GameExpiry expiry;
    private final Clock clock;
    private final EventPublisher events;

    public GameLoader(GameStore store, GameDeserializer deserializer, GameSerializer serializer,
                      PresenceTracker presence, GameExpiry expiry, Clock clock, EventPublisher events) {
        this.store = store;
        this.deserializer = deserializer;
        this.serializer = serializer;
        this.presence = presence;
        this.expiry = expiry;
        this.clock = clock;
        this.events = events;
    }

    public Optional<Game> load(String gameId, Optional<String> playerId) {
        Optional<Game> stored = store.load(gameId).map(deserializer::deserialize);
        return stored.isEmpty() ?  Optional.empty() : loadGame(stored, playerId);
    }

    private Optional<Game> loadGame(Optional<Game> stored, Optional<String> playerId) {
        Instant now = clock.now();
        Game game = endIfExpired(stored.get(), now);
        recordPresence(game, playerId, now);
        return Optional.of(game);
    }
    private void recordPresence(Game game, Optional<String> playerId, Instant now) {
        playerId.flatMap(game::colorOf).ifPresent(color -> presence.touch(game.id(), color, now));
    }

    private Game endIfExpired(Game game, Instant now) {
        Optional<Game> ended = expiry.check(game, lastSeen(game, Color.White), lastSeen(game, Color.Black), now);
        ended.ifPresent(this::saveAndAnnounce);
        return ended.orElse(game);
    }

    private Optional<Instant> lastSeen(Game game, Color color) {
        return presence.lastSeen(game.id(), color);
    }

    private void saveAndAnnounce(Game finished) {
        store.save(finished.id(), serializer.serialize(finished));
        events.publish(GameFinished.of(finished));
    }
}
