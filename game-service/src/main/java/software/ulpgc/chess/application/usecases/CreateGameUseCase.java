package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.Failure;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.events.EventPublisher;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.ports.system.CodeGenerator;
import software.ulpgc.chess.application.ports.system.ColorPicker;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.persistence.RoomIndex;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;

import java.util.Optional;
import java.util.UUID;

public class CreateGameUseCase implements UseCase {
    private final GameStore store;
    private final RoomIndex index;
    private final GameSerializer serializer;
    private final Clock clock;
    private final ColorPicker colorPicker;
    private final CodeGenerator codeGenerator;
    private final EventPublisher events;
    public CreateGameUseCase(GameStore store, RoomIndex index, GameSerializer serializer, Clock clock, ColorPicker colorPicker, CodeGenerator codeGenerator, EventPublisher events) {
        this.store = store;
        this.index = index;
        this.serializer = serializer;
        this.clock = clock;
        this.colorPicker = colorPicker;
        this.codeGenerator = codeGenerator;
        this.events = events;
    }
    @Override
    public Output execute(Input input) {
        Optional<Player> creator = PlayerReader.from(input);
        if (creator.isEmpty()) return Failure.MALFORMED_PLAYER.output();
        Game game = startGame(creator.get());
        Output output = GameSaver.saveAndRespond(store, serializer, game);
        registerRoom(game);
        return output;
    }

    private Game startGame(Player creator) {
        return Game.start(UUID.randomUUID().toString(), codeGenerator.generateCode(),
                creator, colorPicker.pick(), clock.now());
    }

    private void registerRoom(Game game) {
        index.saveRoom(game.roomCode(), game.id());
        events.publish(GameCreated.of(game));
    }
}
