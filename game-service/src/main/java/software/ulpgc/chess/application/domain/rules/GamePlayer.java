package software.ulpgc.chess.application.domain.rules;

import software.ulpgc.chess.application.domain.rules.exception.GameRuleViolation;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.model.position.Position;

import java.time.Instant;
import java.util.Optional;

public class GamePlayer {

    private final MoveApplier applier;
    private final GameRules rules;

    public GamePlayer(MoveApplier applier, GameRules rules) {
        this.applier = applier;
        this.rules = rules;
    }

    public Optional<Game> play(Game game, PlayedMove played, Instant now) {
        return nextPosition(game.position(), played)
                .map(next -> game.withMove(played, next, statusOf(next), now));
    }

    private Optional<Position> nextPosition(Position position, PlayedMove played) {
        try {
            return Optional.of(applier.applyMove(position, played.move(), played.promotion()));
        } catch (GameRuleViolation e) {
            return Optional.empty();
        }
    }

    private GameStatus statusOf(Position position) {
        return rules.statusOf(position.board(), position.turn(), position.state());
    }
}
