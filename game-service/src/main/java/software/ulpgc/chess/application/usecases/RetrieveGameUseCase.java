package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.Failure;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class RetrieveGameUseCase implements UseCase {
    private final GameLoader loader;
    private final GameSerializer serializer;

    public RetrieveGameUseCase(GameLoader loader, GameSerializer serializer) {
        this.loader = loader;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> id = GameIdReader.from(input);
        if (id.isEmpty()) return Failure.MALFORMED_ID.output();
        Optional<String> playerId = PlayerReader.from(input).map(Player::id);
        Optional<Game> game = loader.load(id.get(), playerId);
        return output(game);
    }

    private Output output(Optional<Game> game) {
        return game.map(value -> new UseCaseOutput(200, serializer.serialize(value)
                        .getBytes(StandardCharsets.UTF_8)))
                .orElseGet(Failure.GAME_NOT_FOUND::output);
    }
}
