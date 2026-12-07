package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;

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
        if (id.isEmpty()) return UseCaseOutput.error(400, "missing or malformed id");
        Optional<Player> player = PlayerReader.from(input);
        if (player.isEmpty()) return UseCaseOutput.error(400, "missing or malformed playerId or playerName");
        Optional<Game> loaded = loader.load(id.get(), Optional.of(player.get().id()));
        if (loaded.isEmpty()) return UseCaseOutput.error(404, "game not found");
        Game game = loaded.get();
        if (!isInProgress(game.status())) return UseCaseOutput.error(409, "game is not in progress");
        Optional<Color> loser = game.colorOf(player.get().id());
        if (loser.isEmpty()) return UseCaseOutput.error(403, "not a player of this game");
        Game resigned = game.resign(loser.get(), clock.now());
        Output output = GameSaver.saveAndRespond(store, serializer, resigned);
        events.publish(GameFinished.of(resigned));
        return output;
    }

    private static boolean isInProgress(GameStatus status) {
        return status == GameStatus.Ongoing || status == GameStatus.Check;
    }
}
