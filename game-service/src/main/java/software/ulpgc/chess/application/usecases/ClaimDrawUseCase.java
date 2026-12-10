package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;

import java.util.Optional;

public class ClaimDrawUseCase implements UseCase {

    private final GameStore store;
    private final GameLoader loader;
    private final Clock clock;
    private final GameSerializer serializer;
    private final GameEventPublisher events;

    public ClaimDrawUseCase(GameStore store, GameLoader loader, Clock clock, GameSerializer serializer, GameEventPublisher events) {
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
        if (!game.isInProgress()) return UseCaseOutput.error(409, "game is not in progress");
        Optional<Color> color = game.colorOf(player.get().id());
        if (color.isEmpty()) return UseCaseOutput.error(403, "not a player of this game");
        if (color.get() != game.turn()) return UseCaseOutput.error(409, "not your turn");
        if (!game.canClaimDraw()) return UseCaseOutput.error(409, "fifty-move rule not reached");
        Game drawn = game.claimDraw(clock.now());
        Output output = GameSaver.saveAndRespond(store, serializer, drawn);
        events.publish(GameFinished.of(drawn));
        return output;
    }
}
