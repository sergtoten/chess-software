package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.rules.GameRules;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;
import software.ulpgc.chess.application.ports.serializer.MovesSerializer;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.GameRequest;
import software.ulpgc.chess.application.usecases.support.Failure;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;

import java.nio.charset.StandardCharsets;
import java.util.List;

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
        return GameRequest.withGame(input, loader, this::legalMoves);
    }

    private Output legalMoves(Game game, String playerId) {
        return game.colorOf(playerId)
                .map(color -> movesOutput(legalMovesFor(game, color)))
                .orElseGet(Failure.NOT_A_PLAYER::output);
    }

    private Output movesOutput(List<Move> moves) {
        return new UseCaseOutput(200, movesSerializer.serialize(moves).getBytes(StandardCharsets.UTF_8));
    }

    private List<Move> legalMovesFor(Game game, Color color) {
        Position position = game.position();
        return game.isInProgress() && color == game.turn()
                ? rules.legalMoves(position.board(), color, position.state())
                : List.of();
    }
}
