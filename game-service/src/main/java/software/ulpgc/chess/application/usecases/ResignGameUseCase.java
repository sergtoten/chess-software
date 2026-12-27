package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.ports.events.EventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.GameRequest;
import software.ulpgc.chess.application.usecases.support.GameSaver;

public class ResignGameUseCase implements UseCase {

    private final GameStore store;
    private final GameLoader loader;
    private final Clock clock;
    private final GameSerializer serializer;
    private final EventPublisher events;
    public ResignGameUseCase(GameStore store, GameLoader loader, Clock clock, GameSerializer serializer, EventPublisher events) {
        this.store = store;
        this.loader = loader;
        this.clock = clock;
        this.serializer = serializer;
        this.events = events;
    }

    @Override
    public Output execute(Input input) {
        return GameRequest.withGameInProgress(input, loader, this::resignAndRespond);
    }

    private Output resignAndRespond(Game game, Color loser) {
        Game resigned = game.resign(loser, clock.now());
        Output output = GameSaver.saveAndRespond(store, serializer, resigned);
        events.publish(GameFinished.of(resigned));
        return output;
    }
}
