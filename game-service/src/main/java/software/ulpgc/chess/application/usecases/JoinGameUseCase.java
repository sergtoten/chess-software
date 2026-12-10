package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.input.RoomCodeReader;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.model.event.PlayerJoined;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.Clock;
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
    private final GameEventPublisher events;

    public JoinGameUseCase(GameStore store, Clock clock, RoomIndex index, GameDeserializer deserializer, GameSerializer serializer, GameEventPublisher events) {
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
        if (guest.isEmpty()) return UseCaseOutput.error(400, "missing or malformed playerId or playerName");
        Player player = guest.get();
        Optional<String> roomCode = RoomCodeReader.from(input);
        if (roomCode.isEmpty()) return UseCaseOutput.error(400, "missing or malformed roomCode");
        Optional<String> id = index.findGameId(roomCode.get());
        if (id.isEmpty()) return UseCaseOutput.error(404, "room not found");
        Optional<String> stored = store.load(id.get());
        if (stored.isEmpty()) return UseCaseOutput.error(404, "game not found");
        Game game = deserializer.deserialize(stored.get());
        if (game.status() != GameStatus.Waiting) return UseCaseOutput.error(409, "game is not waiting for a player");
        if (game.colorOf(player.id()).isPresent()) return UseCaseOutput.error(409, "player is already in this game");
        return joinAndResponse(game, player);
    }

    private Output joinAndResponse(Game game, Player player) {
        Game joined = game.join(player, clock.now());
        Output output = GameSaver.saveAndRespond(store, serializer, joined);
        events.publish(PlayerJoined.of(joined, player));
        return output;
    }
}
