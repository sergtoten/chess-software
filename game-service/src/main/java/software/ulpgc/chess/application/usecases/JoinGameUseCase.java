package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.input.RoomCodeReader;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.Failure;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.events.EventPublisher;
import software.ulpgc.chess.application.model.event.PlayerJoined;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.ports.deserializer.GameDeserializer;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.persistence.RoomIndex;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;

import java.util.Optional;

public class JoinGameUseCase implements UseCase {

    private final GameStore store;
    private final Clock clock;
    private final RoomIndex index;
    private final GameDeserializer deserializer;
    private final GameSerializer serializer;
    private final EventPublisher events;

    public JoinGameUseCase(GameStore store, Clock clock, RoomIndex index, GameDeserializer deserializer, GameSerializer serializer, EventPublisher events) {
        this.store = store;
        this.clock = clock;
        this.index = index;
        this.deserializer = deserializer;
        this.serializer = serializer;
        this.events = events;
    }

    @Override
    public Output execute(Input input) {
        Optional<Player> guest = PlayerReader.from(input);
        if (guest.isEmpty()) return Failure.MALFORMED_PLAYER.output();
        Player player = guest.get();
        Optional<String> roomCode = RoomCodeReader.from(input);
        if (roomCode.isEmpty()) return Failure.MALFORMED_ROOM_CODE.output();
        Optional<String> id = index.findGameId(roomCode.get());
        if (id.isEmpty()) return Failure.ROOM_NOT_FOUND.output();
        Optional<String> stored = store.load(id.get());
        if (stored.isEmpty()) return Failure.GAME_NOT_FOUND.output();
        Game game = deserializer.deserialize(stored.get());
        if (game.status() != GameStatus.Waiting) return Failure.NOT_WAITING.output();
        if (game.colorOf(player.id()).isPresent()) return Failure.ALREADY_IN_GAME.output();
        return joinAndResponse(game, player);
    }

    private Output joinAndResponse(Game game, Player player) {
        Game joined = game.join(player, clock.now());
        Output output = GameSaver.saveAndRespond(store, serializer, joined);
        events.publish(PlayerJoined.of(joined, player));
        return output;
    }
}
