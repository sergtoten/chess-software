package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.GamePlayer;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;
import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.MoveReader;
import software.ulpgc.chess.application.usecases.input.MoveReader.MoveRequest;
import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.Failure;
import java.util.Optional;

public class UpdateGameUseCase implements UseCase {

    private final GameStore store;
    private final GameLoader loader;
    private final Clock clock;
    private final GameSerializer serializer;
    private final GamePlayer player;
    private final GameEventPublisher events;

    public UpdateGameUseCase(GameStore store, GameLoader loader, Clock clock, GameSerializer serializer, GamePlayer player, GameEventPublisher events) {
        this.store = store;
        this.loader = loader;
        this.clock = clock;
        this.serializer = serializer;
        this.player = player;
        this.events = events;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> id = GameIdReader.from(input);
        if (id.isEmpty()) return Failure.MALFORMED_ID.output();
        Optional<Player> reader = PlayerReader.from(input);
        if (reader.isEmpty()) return Failure.MALFORMED_PLAYER.output();
        Optional<MoveRequest> request = MoveReader.from(input);
        if (request.isEmpty()) return Failure.MALFORMED_MOVE.output();
        String playerId = reader.get().id();
        Optional<Game> loaded = loader.load(id.get(), Optional.of(playerId));
        if (loaded.isEmpty()) return Failure.GAME_NOT_FOUND.output();
        Game game = loaded.get();
        if (!game.isInProgress()) return Failure.NOT_IN_PROGRESS.output();
        Optional<Color> color = game.colorOf(playerId);
        if (color.isEmpty()) return Failure.NOT_A_PLAYER.output();
        Color mover = color.get();
        if (mover != game.turn()) return Failure.NOT_YOUR_TURN.output();
        return player.play(game, playedMove(request.get(), mover), clock.now())
                .map(next -> updatedAndRespond(next, playerId, mover))
                .orElseGet(() -> Failure.ILLEGAL_MOVE.output());
    }

    private PlayedMove playedMove(MoveRequest request, Color mover) {
        Optional<Piece> promotion = request.promotionKind().map(kind -> Piece.valueOf(mover.name() + kind));
        return new PlayedMove(request.move(), promotion);
    }

    private Output updatedAndRespond(Game next, String playerId, Color mover) {
        Output output = GameSaver.saveAndRespond(store, serializer, next);
        events.publish(MoveMade.of(next, playerId, mover));
        if (next.result().isPresent()) events.publish(GameFinished.of(next));
        return output;
    }
}
