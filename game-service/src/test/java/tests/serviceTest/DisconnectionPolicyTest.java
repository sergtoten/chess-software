package tests.serviceTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.domain.service.DisconnectionPolicy;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameResult;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DisconnectionPolicyTest {

    private static final Duration LIMIT = Duration.ofSeconds(180);
    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");
    private static final Player WHITE = new Player("uuid-white", "Ana");
    private static final Player BLACK = new Player("uuid-black", "Luis");

    private final DisconnectionPolicy policy = new DisconnectionPolicy(LIMIT);

    private static Instant at(long seconds) {
        return T0.plusSeconds(seconds);
    }

    private static Game waiting() {
        return Game.start("game-1", "ROOM42", WHITE, Color.White, T0);
    }

    private static Game ongoing() {
        return waiting().join(BLACK, T0);
    }

    private static Game withStatus(GameStatus status) {
        PlayedMove e2e4 = new PlayedMove(new Move(Square.at("e2"), Square.at("e4")), Optional.empty());
        return ongoing().withMove(e2e4, Position.initial(), status, T0);
    }

    @Test
    @DisplayName("Si los dos han dado señal hace menos del límite, no pasa nada")
    void bothRecentlySeen() {
        Optional<Game> result = policy.check(ongoing(), Optional.of(at(100)), Optional.of(at(150)), at(200));
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Un segundo antes del plazo todavía no se abandona")
    void oneSecondBeforeDeadline() {
        Optional<Game> result = policy.check(ongoing(), Optional.of(T0), Optional.of(at(179)), at(179));
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Una partida en Waiting no tiene límite")
    void waitingHasNoLimit() {
        Optional<Game> result = policy.check(waiting(), Optional.empty(), Optional.empty(), at(10_000));
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Una partida terminada no se toca aunque pasen horas")
    void finishedGamesAreNotTouched() {
        Game mated = withStatus(GameStatus.Checkmate);
        Game resigned = ongoing().resign(Color.Black, T0);
        assertThat(policy.check(mated, Optional.of(T0), Optional.of(T0), at(10_000))).isEmpty();
        assertThat(policy.check(resigned, Optional.of(T0), Optional.of(T0), at(10_000))).isEmpty();
    }

    @Test
    @DisplayName("Justo en el plazo, las blancas sin señal pierden por abandono")
    void whiteAbandonsExactlyAtDeadline() {
        Optional<Game> result = policy.check(ongoing(), Optional.of(T0), Optional.of(at(180)), at(180));
        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(GameStatus.Abandoned);
        assertThat(result.get().result()).contains(GameResult.BlackWins);
    }

    @Test
    @DisplayName("Si las negras dejan de dar señal, ganan las blancas")
    void blackAbandons() {
        Optional<Game> result = policy.check(ongoing(), Optional.of(at(300)), Optional.of(at(100)), at(300));
        assertThat(result).isPresent();
        assertThat(result.get().result()).contains(GameResult.WhiteWins);
    }

    @Test
    @DisplayName("Con los dos desconectados, pierde el que dejó de dar señal primero")
    void bothDisconnectedFirstOneLoses() {
        Optional<Game> result = policy.check(ongoing(), Optional.of(at(50)), Optional.of(at(20)), at(1_000));
        assertThat(result).isPresent();
        assertThat(result.get().result()).contains(GameResult.WhiteWins);
    }

    @Test
    @DisplayName("La hora de fin es la última señal más el límite, no la hora de la consulta")
    void endTimeIsLastSeenPlusLimit() {
        Optional<Game> result = policy.check(ongoing(), Optional.of(at(100)), Optional.of(at(700)), at(700));
        assertThat(result).isPresent();
        assertThat(result.get().lastActivity()).isEqualTo(at(280));
    }

    @Test
    @DisplayName("Una partida en jaque también se puede abandonar")
    void checkCanBeAbandoned() {
        Optional<Game> result = policy.check(withStatus(GameStatus.Check), Optional.of(T0), Optional.of(at(200)), at(200));
        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(GameStatus.Abandoned);
    }

    @Test
    @DisplayName("Un jugador sin señal se cuenta desde la última actividad de la partida")
    void missingSignalCountsFromLastActivity() {
        Optional<Game> result = policy.check(ongoing(), Optional.of(at(180)), Optional.empty(), at(180));
        assertThat(result).isPresent();
        assertThat(result.get().result()).contains(GameResult.WhiteWins);
        assertThat(result.get().lastActivity()).isEqualTo(at(180));
    }

    @Test
    @DisplayName("Si ninguno tiene señal, pierde el bando al que le toca mover")
    void tieLosesSideToMove() {
        Optional<Game> result = policy.check(ongoing(), Optional.empty(), Optional.empty(), at(180));
        assertThat(result).isPresent();
        assertThat(result.get().result()).contains(GameResult.BlackWins);
    }

    @Test
    @DisplayName("La partida original no cambia")
    void originalGameIsNotModified() {
        Game game = ongoing();
        policy.check(game, Optional.of(T0), Optional.of(T0), at(1_000));
        assertThat(game.status()).isEqualTo(GameStatus.Ongoing);
        assertThat(game.result()).isEmpty();
    }
}
