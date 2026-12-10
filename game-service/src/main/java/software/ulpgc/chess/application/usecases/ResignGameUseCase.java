package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;
import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.Failure;

import java.util.Optional;

public class ResignGameUseCase implements UseCase {

    private final GameStore store;
    private final GameLoader loader;
    private final Clock clock;
    private final GameSerializer serializer;
    private final GameEventPublisher events;
    public ResignGameUseCase(GameStore store, GameLoader loader, Clock clock, GameSerializer serializer, GameEventPublisher events) {
        this.store = store;
        this.loader = loader;
        this.clock = clock;
        this.serializer = serializer;
        this.events = events;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> id = GameIdReader.from(input);
        if (id.isEmpty()) return Failure.MALFORMED_ID.output();
        Optional<Player> player = PlayerReader.from(input);
        if (player.isEmpty()) return Failure.MALFORMED_PLAYER.output();
        Optional<Game> loaded = loader.load(id.get(), Optional.of(player.get().id()));
        if (loaded.isEmpty()) return Failure.GAME_NOT_FOUND.output();
        Game game = loaded.get();
        if (!game.isInProgress()) return Failure.NOT_IN_PROGRESS.output();
        Optional<Color> color = game.colorOf(player.get().id());
        return color.map(loser -> resignAndRespond(game, loser))
                .orElseGet(() -> Failure.NOT_A_PLAYER.output());
    }

    private Output resignAndRespond(Game game, Color loser) {
        Game resigned = game.resign(loser, clock.now());
        Output output = GameSaver.saveAndRespond(store, serializer, resigned);
        events.publish(GameFinished.of(resigned));
        return output;
    }
}
