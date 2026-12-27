package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.rules.GamePlayer;
import software.ulpgc.chess.application.ports.events.EventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.ports.system.Clock;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;
import software.ulpgc.chess.application.usecases.input.MoveReader;
import software.ulpgc.chess.application.usecases.input.MoveReader.MoveRequest;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.GameRequest;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.Failure;

import java.util.Optional;

public class UpdateGameUseCase implements UseCase {

    private final GameStore store;
    private final GameLoader loader;
    private final Clock clock;
    private final GameSerializer serializer;
    private final GamePlayer player;
    private final EventPublisher events;

    public UpdateGameUseCase(GameStore store, GameLoader loader, Clock clock, GameSerializer serializer, GamePlayer player, EventPublisher events) {
        this.store = store;
        this.loader = loader;
        this.clock = clock;
        this.serializer = serializer;
        this.player = player;
        this.events = events;
    }

    @Override
    public Output execute(Input input) {
        Optional<MoveRequest> request = MoveReader.from(input);
        if (request.isEmpty()) return Failure.MALFORMED_MOVE.output();
        return GameRequest.withGameInProgress(input, loader,
                (game, mover) -> playAndRespond(game, mover, request.get()));
    }

    private Output playAndRespond(Game game, Color mover, MoveRequest request) {
        if (mover != game.turn()) return Failure.NOT_YOUR_TURN.output();
        return player.play(game, playedMove(request, mover), clock.now())
                .map(next -> updatedAndRespond(next, mover))
                .orElseGet(Failure.ILLEGAL_MOVE::output);
    }

    private PlayedMove playedMove(MoveRequest request, Color mover) {
        Optional<Piece> promotion = request.promotionKind().map(kind -> Piece.valueOf(mover.name() + kind));
        return new PlayedMove(request.move(), promotion);
    }

    private Output updatedAndRespond(Game next, Color mover) {
        Output output = GameSaver.saveAndRespond(store, serializer, next);
        events.publish(MoveMade.of(next, mover));
        if (next.result().isPresent()) events.publish(GameFinished.of(next));
        return output;
    }
}
