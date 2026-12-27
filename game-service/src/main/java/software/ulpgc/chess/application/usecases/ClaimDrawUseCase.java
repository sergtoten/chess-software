package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.Failure;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.events.EventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;

import java.util.Optional;

public class ClaimDrawUseCase implements UseCase {

    private final GameStore store;
    private final GameLoader loader;
    private final Clock clock;
    private final GameSerializer serializer;
    private final EventPublisher events;

    public ClaimDrawUseCase(GameStore store, GameLoader loader, Clock clock, GameSerializer serializer, EventPublisher events) {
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
        if (color.isEmpty()) return Failure.NOT_A_PLAYER.output();
        if (color.get() != game.turn()) return Failure.NOT_YOUR_TURN.output();
        if (!game.canClaimDraw()) return Failure.FIFTY_MOVE_NOT_REACHED.output();
        return drawnAndRespond(game);
    }

    private Output drawnAndRespond(Game game) {
        Game drawn = game.claimDraw(clock.now());
        Output output = GameSaver.saveAndRespond(store, serializer, drawn);
        events.publish(GameFinished.of(drawn));
        return output;
    }
}
