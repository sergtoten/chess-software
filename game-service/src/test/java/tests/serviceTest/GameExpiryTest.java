package tests.serviceTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.domain.service.DisconnectionPolicy;
import software.ulpgc.chess.application.domain.service.GameExpiry;
import software.ulpgc.chess.application.domain.service.InactivityPolicy;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class GameExpiryTest {

    private static final Duration SHORT = Duration.ofSeconds(60);
    private static final Duration LONG = Duration.ofSeconds(180);
    private static final Instant T0 = Instant.parse("2026-12-10T10:00:00Z");
    private static final Player WHITE = new Player("uuid-white", "Ana");
    private static final Player BLACK = new Player("uuid-black", "Luis");

    private static Instant at(long seconds) {
        return T0.plusSeconds(seconds);
    }

    private static Game ongoing() {
        return Game.start("game-1", "ROOM42", WHITE, Color.White, T0).join(BLACK, T0);
    }

    private static GameExpiry expiry(Duration disconnection, Duration inactivity) {
        return new GameExpiry(new DisconnectionPolicy(disconnection), new InactivityPolicy(inactivity));
    }

    private static Optional<Game> check(GameExpiry expiry, long nowSeconds) {
        return expiry.check(ongoing(), Optional.of(at(10)), Optional.of(at(50)), at(nowSeconds));
    }

    @Test
    @DisplayName("Si vencen las dos políticas, gana la desconexión cuando venció antes")
    void disconnectionWinsWhenItExpiredFirst() {
        Optional<Game> result = check(expiry(SHORT, LONG), 200);

        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(GameStatus.Abandoned);
        assertThat(result.get().lastActivity()).isEqualTo(at(70));
    }

    @Test
    @DisplayName("Si vencen las dos políticas, gana la inactividad cuando venció antes")
    void inactivityWinsWhenItExpiredFirst() {
        Optional<Game> result = check(expiry(LONG, SHORT), 200);

        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(GameStatus.TimedOut);
        assertThat(result.get().lastActivity()).isEqualTo(at(60));
    }

    @Test
    @DisplayName("Si no vence ninguna política no se termina la partida")
    void nothingExpires() {
        assertThat(check(expiry(SHORT, LONG), 30)).isEmpty();
    }

    @Test
    @DisplayName("Si solo vence la desconexión, se abandona la partida")
    void onlyDisconnectionExpires() {
        Optional<Game> result = check(expiry(SHORT, LONG), 100);

        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(GameStatus.Abandoned);
    }

    @Test
    @DisplayName("Si solo vence la inactividad, se agota el tiempo de la partida")
    void onlyInactivityExpires() {
        Optional<Game> result = check(expiry(LONG, SHORT), 100);

        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(GameStatus.TimedOut);
    }
}
