package tests.usecaseTest;

import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.domain.service.DisconnectionPolicy;
import software.ulpgc.chess.application.domain.service.GameExpiry;
import software.ulpgc.chess.application.domain.service.InactivityPolicy;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenBoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenPositionDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenStateDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.GameJsonDeserializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenBoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenPositionSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenStateSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.GameJsonSerializer;

import java.time.Duration;

/** Loaders para los tests de casos de uso que no prueban la desconexión: límite tan largo que nunca salta. */
final class TestLoaders {

    private static final Duration NEVER = Duration.ofDays(36_500);

    private TestLoaders() {
    }

    static GameLoader withoutTimeout(GameStore store, Clock clock) {
        return new GameLoader(store, deserializer(), serializer(), new InMemoryPresenceTracker(),
                new GameExpiry(new DisconnectionPolicy(NEVER), new InactivityPolicy(NEVER)), clock, new GameEventPublisher());
    }

    private static GameJsonSerializer serializer() {
        return new GameJsonSerializer(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()));
    }

    private static GameJsonDeserializer deserializer() {
        return new GameJsonDeserializer(new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer()));
    }
}
