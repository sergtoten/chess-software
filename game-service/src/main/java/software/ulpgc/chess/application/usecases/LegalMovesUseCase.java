package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.GameRules;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;
import software.ulpgc.chess.application.ports.serializer.MovesSerializer;
import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.Failure;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

public class LegalMovesUseCase implements UseCase {

    private final GameLoader loader;
    private final MovesSerializer movesSerializer;
    private final GameRules rules;

    public LegalMovesUseCase(GameLoader loader, MovesSerializer movesSerializer, GameRules gameRules) {
        this.loader = loader;
        this.movesSerializer = movesSerializer;
        this.rules = gameRules;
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
        Optional<Color> color = game.colorOf(player.get().id());
        if (color.isEmpty()) return Failure.NOT_A_PLAYER.output();
        List<Move> moves = legalMovesFor(game, color.get());
        return new UseCaseOutput(200, movesSerializer.serialize(moves).getBytes(StandardCharsets.UTF_8));
    }

    private List<Move> legalMovesFor(Game game, Color color) {
        Position position = game.position();
        return game.isInProgress() && color == game.turn()
                ? rules.legalMoves(position.board(), color, position.state())
                : List.of();
    }
}
