package software.ulpgc.chess.application.usecases.support;

import software.ulpgc.chess.application.UseCase.Input;
import software.ulpgc.chess.application.UseCase.Output;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.PlayerReader;

import java.util.Optional;
import java.util.function.BiFunction;

public final class GameRequest {

    private GameRequest() {}

    public static Output withGame(Input input, GameLoader loader, BiFunction<Game, String, Output> action) {
        Optional<String> id = GameIdReader.from(input);
        if (id.isEmpty()) return Failure.MALFORMED_ID.output();
        Optional<Player> player = PlayerReader.from(input);
        if (player.isEmpty()) return Failure.MALFORMED_PLAYER.output();
        String playerId = player.get().id();
        return loader.load(id.get(), Optional.of(playerId))
                .map(game -> action.apply(game, playerId))
                .orElseGet(Failure.GAME_NOT_FOUND::output);
    }

    public static Output withGameInProgress(Input input, GameLoader loader, BiFunction<Game, Color, Output> action) {
        return withGame(input, loader, (game, playerId) -> inProgress(game, playerId, action));
    }

    private static Output inProgress(Game game, String playerId, BiFunction<Game, Color, Output> action) {
        if (!game.isInProgress()) return Failure.NOT_IN_PROGRESS.output();
        return game.colorOf(playerId)
                .map(color -> action.apply(game, color))
                .orElseGet(Failure.NOT_A_PLAYER::output);
    }
}
