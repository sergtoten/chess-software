package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameLoader;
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
        if (id.isEmpty()) return UseCaseOutput.error(400, "missing or malformed id");
        Optional<String> playerId = PlayerReader.from(input).map(Player::id);
        Optional<Game> game = loader.load(id.get(), playerId);
        if (game.isEmpty()) return UseCaseOutput.error(404, "game not found");
        return new UseCaseOutput(200, serializer.serialize(game.get()).getBytes(StandardCharsets.UTF_8));
    }
}
