package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.GameRules;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;
import software.ulpgc.chess.application.ports.deserializer.GameDeserializer;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.serializer.MovesSerializer;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

public class LegalMovesUseCase implements UseCase {

    private final GameStore store;
    private final MovesSerializer movesSerializer;
    private final GameDeserializer gameDeserializer;
    private final GameRules rules;

    public LegalMovesUseCase(GameStore gameStore, MovesSerializer movesSerializer, GameDeserializer gameDeserializer, GameRules gameRules) {
        this.store = gameStore;
        this.movesSerializer = movesSerializer;
        this.gameDeserializer = gameDeserializer;
        this.rules = gameRules;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> id = GameIdReader.from(input);
        if (id.isEmpty()) return UseCaseOutput.error(400, "missing or malformed id");
        Optional<Player> player = PlayerReader.from(input);
        if (player.isEmpty()) return UseCaseOutput.error(400, "missing or malformed playerId or playerName");
        Optional<String> stored = store.load(id.get());
        if (stored.isEmpty()) return UseCaseOutput.error(404, "game not found");
        Game game = gameDeserializer.deserialize(stored.get());
        Optional<Color> color = game.colorOf(player.get().id());
        if (color.isEmpty()) return UseCaseOutput.error(403, "not a player of this game");
        Position position = game.position();
        List<Move> moves = isInProgress(game.status()) && color.get() == position.turn()
                ? rules.legalMoves(position.board(), position.turn(), position.state())
                : List.of();
        return new UseCaseOutput(200, movesSerializer.serialize(moves).getBytes(StandardCharsets.UTF_8));
    }

    private static boolean isInProgress(GameStatus status) {
        return status == GameStatus.Ongoing || status == GameStatus.Check;
    }
}
