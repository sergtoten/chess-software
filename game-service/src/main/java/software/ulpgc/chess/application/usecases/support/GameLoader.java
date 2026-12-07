package software.ulpgc.chess.application.usecases.support;

import software.ulpgc.chess.application.domain.service.DisconnectionPolicy;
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
import java.util.Optional;

public class GameLoader {

    private final GameStore store;
    private final GameDeserializer deserializer;
    private final GameSerializer serializer;
    private final PresenceTracker presence;
    private final DisconnectionPolicy policy;
    private final Clock clock;
    private final GameEventPublisher events;

    public GameLoader(GameStore store, GameDeserializer deserializer, GameSerializer serializer,
                      PresenceTracker presence, DisconnectionPolicy policy, Clock clock, GameEventPublisher events) {
        this.store = store;
        this.deserializer = deserializer;
        this.serializer = serializer;
        this.presence = presence;
        this.policy = policy;
        this.clock = clock;
        this.events = events;
    }

    public Optional<Game> load(String gameId, Optional<String> playerId) {
        Optional<String> stored = store.load(gameId);
        if (stored.isEmpty()) return Optional.empty();
        Instant now = clock.now();
        Game game = abandonIfDisconnected(deserializer.deserialize(stored.get()), now);
        playerId.flatMap(game::colorOf).ifPresent(color -> presence.touch(gameId, color, now));
        return Optional.of(game);
    }

    private Game abandonIfDisconnected(Game game, Instant now) {
        Optional<Instant> white = presence.lastSeen(game.id(), Color.White);
        Optional<Instant> black = presence.lastSeen(game.id(), Color.Black);
        Optional<Game> abandoned = policy.check(game, white, black, now);
        if (abandoned.isEmpty()) return game;
        Game updated = abandoned.get();
        store.save(updated.id(), serializer.serialize(updated));
        events.publish(GameFinished.of(updated));
        return updated;
    }
}
