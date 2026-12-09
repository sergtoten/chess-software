package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.usecases.input.GameIdReader;
import software.ulpgc.chess.application.usecases.input.MoveReader;
import software.ulpgc.chess.application.usecases.input.PlayerReader;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.support.GameSaver;
import software.ulpgc.chess.application.usecases.support.UseCaseOutput;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.IllegalMoveException;
import software.ulpgc.chess.application.domain.service.GameRules;
import software.ulpgc.chess.application.domain.service.MoveApplier;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;
import software.ulpgc.chess.application.usecases.input.MoveReader.MoveRequest;

import java.util.Optional;

public class UpdateGameUseCase implements UseCase {

    private final GameStore store;
    private final GameLoader loader;
    private final Clock clock;
    private final GameSerializer serializer;
    private final MoveApplier applier;
    private final GameRules rules;
    private final GameEventPublisher events;

    public UpdateGameUseCase(GameStore store, GameLoader loader, Clock clock, GameSerializer serializer, MoveApplier applier, GameRules rules, GameEventPublisher events) {
        this.store = store;
        this.loader = loader;
        this.clock = clock;
        this.serializer = serializer;
        this.applier = applier;
        this.rules = rules;
        this.events = events;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> id = GameIdReader.from(input);
        if (id.isEmpty()) return UseCaseOutput.error(400, "missing or malformed id");
        Optional<Player> player = PlayerReader.from(input);
        if (player.isEmpty()) return UseCaseOutput.error(400, "missing or malformed playerId or playerName");
        Optional<MoveRequest> request = MoveReader.from(input);
        if (request.isEmpty()) return UseCaseOutput.error(400, "missing or malformed move or promotion");
        Optional<Game> loaded = loader.load(id.get(), Optional.of(player.get().id()));
        if (loaded.isEmpty()) return UseCaseOutput.error(404, "game not found");
        Game game = loaded.get();
        if (!isInProgress(game.status())) return UseCaseOutput.error(409, "game is not in progress");
        Optional<Color> color = game.colorOf(player.get().id());
        if (color.isEmpty()) return UseCaseOutput.error(403, "not a player of this game");
        Color mover = color.get();
        if (mover != game.turn()) return UseCaseOutput.error(409, "not your turn");
        Optional<Game> moved = play(game, mover, request.get());
        if (moved.isEmpty()) return UseCaseOutput.error(422, "illegal move");
        Game next = moved.get();
        Output output = GameSaver.saveAndRespond(store, serializer, next);
        publishMove(next, player.get().id(), mover);
        return output;
    }

    private void publishMove(Game game, String playerId, Color mover) {
        events.publish(new MoveMade(game.id(), playerId, mover, game.moves().getLast(), game.status(), game.lastActivity()));
        if (game.result().isPresent()) events.publish(GameFinished.of(game));
    }

    private Optional<Position> nextPosition(Position position, Move move, Optional<Piece> promotion) {
        try {
            return Optional.of(applier.applyMove(position, move, promotion));
        } catch (IllegalMoveException e) {
            return Optional.empty();
        }
    }

    private static boolean isInProgress(GameStatus status) {
        return status == GameStatus.Ongoing || status == GameStatus.Check;
    }

    private Optional<Game> play(Game game, Color color, MoveRequest request) {
        Optional<Piece> promotion = request.promotionKind().map(kind -> Piece.valueOf(color.name() + kind));
        Optional<Position> next = nextPosition(game.position(), request.move(), promotion);
        if (next.isEmpty()) return Optional.empty();
        Position nextPosition = next.get();
        GameStatus status = rules.statusOf(nextPosition.board(), nextPosition.turn(), nextPosition.state());
        PlayedMove playedMove = new PlayedMove(request.move(), promotion);
        return Optional.of(game.withMove(playedMove, nextPosition, status, clock.now()));
    }
}
