package software.ulpgc.chess;

import software.ulpgc.chess.application.domain.rules.CastlingMoveGenerator;
import software.ulpgc.chess.application.domain.rules.DisconnectionPolicy;
import software.ulpgc.chess.application.domain.rules.EnPassantMoveGenerator;
import software.ulpgc.chess.application.domain.rules.GameExpiry;
import software.ulpgc.chess.application.domain.rules.GameRules;
import software.ulpgc.chess.application.domain.rules.InactivityPolicy;
import software.ulpgc.chess.application.domain.rules.MoveGenerate;
import software.ulpgc.chess.application.domain.rules.PawnMoveGenerate;
import software.ulpgc.chess.application.ports.events.EventPublisher;
import software.ulpgc.chess.application.ports.deserializer.GameDeserializer;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenBoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenPositionDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenStateDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.GameJsonDeserializer;
import software.ulpgc.chess.infrastructure.adapters.events.DataLakeGameEventListener;
import software.ulpgc.chess.infrastructure.adapters.events.GameEventPublisher;
import software.ulpgc.chess.infrastructure.adapters.events.LoggingGameEventListener;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenBoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenPositionSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenStateSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.GameJsonSerializer;

import java.io.File;

final class Assembly {

    private Assembly() {
    }

    static GameSerializer gameSerializer() {
        return new GameJsonSerializer(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()));
    }

    static GameDeserializer gameDeserializer() {
        return new GameJsonDeserializer(new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer()));
    }

    static GameRules gameRules() {
        return new GameRules(new MoveGenerate(new PawnMoveGenerate()), new CastlingMoveGenerator(), new EnPassantMoveGenerator());
    }

    static GameExpiry gameExpiry(Settings settings) {
        return new GameExpiry(new DisconnectionPolicy(settings.disconnectTimeout()), new InactivityPolicy(settings.moveTimeout()));
    }

    static EventPublisher eventPublisher(File lakeDir) {
        GameEventPublisher events = new GameEventPublisher();
        events.subscribe(new LoggingGameEventListener());
        events.subscribe(new DataLakeGameEventListener(lakeDir));
        return events;
    }
}
