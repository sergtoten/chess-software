package tests.serviceTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.domain.service.InactivityPolicy;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameResult;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenBoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenPositionDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenStateDeserializer;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class InactivityPolicyTest {

    private static final Duration LIMIT = Duration.ofSeconds(180);
    private static final Instant T0 = Instant.parse("2026-12-10T10:00:00Z");
    private static final Player WHITE = new Player("uuid-white", "Ana");
    private static final Player BLACK = new Player("uuid-black", "Luis");

    private final InactivityPolicy policy = new InactivityPolicy(LIMIT);
    private final FenPositionDeserializer fen =
            new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer());

    private static Instant at(long seconds) {
        return T0.plusSeconds(seconds);
    }

    private static Game waiting() {
        return Game.start("game-1", "ROOM42", WHITE, Color.White, T0);
    }

    private static Game ongoing() {
        return waiting().join(BLACK, T0);
    }

    private Game blackToMove() {
        return afterE4(GameStatus.Ongoing);
    }

    private Game afterE4(GameStatus status) {
        PlayedMove e2e4 = new PlayedMove(new Move(Square.at("e2"), Square.at("e4")), Optional.empty());
        Position afterE4 = fen.deserialize("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1");
        return ongoing().withMove(e2e4, afterE4, status, T0);
    }

    @Test
    @DisplayName("Un segundo antes del plazo todavía no se agota el tiempo")
    void oneSecondBeforeDeadline() {
        assertThat(policy.check(ongoing(), at(179))).isEmpty();
    }

    @Test
    @DisplayName("Justo en el plazo se agota el tiempo")
    void timesOutExactlyAtDeadline() {
        Optional<Game> result = policy.check(ongoing(), at(180));

        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(GameStatus.TimedOut);
    }

    @Test
    @DisplayName("Si le toca mover a las blancas y no mueven, pierden: ganan las negras")
    void whiteToMoveLoses() {
        Optional<Game> result = policy.check(ongoing(), at(180));

        assertThat(result.get().result()).contains(GameResult.BlackWins);
    }

    @Test
    @DisplayName("Si le toca mover a las negras y no mueven, pierden: ganan las blancas")
    void blackToMoveLoses() {
        Optional<Game> result = policy.check(blackToMove(), at(180));

        assertThat(result.get().status()).isEqualTo(GameStatus.TimedOut);
        assertThat(result.get().result()).contains(GameResult.WhiteWins);
    }

    @Test
    @DisplayName("Una partida en jaque también caduca si no se mueve")
    void checkAlsoTimesOut() {
        Optional<Game> result = policy.check(afterE4(GameStatus.Check), at(180));

        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(GameStatus.TimedOut);
    }

    @Test
    @DisplayName("Una partida en Waiting no caduca aunque pasen horas")
    void waitingNeverTimesOut() {
        assertThat(policy.check(waiting(), at(10_000))).isEmpty();
    }

    @Test
    @DisplayName("Una partida terminada no se toca aunque pasen horas")
    void finishedGamesAreNotTouched() {
        Game mated = afterE4(GameStatus.Checkmate);
        Game resigned = ongoing().resign(Color.Black, T0);

        assertThat(policy.check(mated, at(10_000))).isEmpty();
        assertThat(policy.check(resigned, at(10_000))).isEmpty();
    }
}
