package tests.usecaseTest;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.MartProjection;
import software.ulpgc.chess.application.model.Color;
import software.ulpgc.chess.application.model.GameResult;
import software.ulpgc.chess.application.usecases.GetStatsUseCase;
import software.ulpgc.chess.application.usecases.MartProjector;
import software.ulpgc.chess.infrastructure.adapters.serializer.MartJsonSerializer;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static tests.usecaseTest.TestEvents.created;
import static tests.usecaseTest.TestEvents.finished;
import static tests.usecaseTest.TestEvents.joined;
import static tests.usecaseTest.TestEvents.move;

public class GetStatsUseCaseTest {

    private static final Instant T0 = Instant.parse("2026-12-07T10:00:00Z");

    private final InMemoryEventLog lake = new InMemoryEventLog();
    private final InMemoryAnalyticsStore store = new InMemoryAnalyticsStore();
    private final UseCase stats = new GetStatsUseCase(
            new MartProjector(lake, store, new MartProjection()), store, new MartJsonSerializer());

    private static UseCase.Input as(String playerId) {
        return Map.of("playerId", playerId)::get;
    }

    private static String body(UseCase.Output output) {
        return new String(output.result(), StandardCharsets.UTF_8);
    }

    @Test
    public void missingPlayerIs400() {
        UseCase.Output output = stats.execute(key -> null);

        assertThat(output.status()).isEqualTo(400);
        assertThat(body(output)).isEqualTo("{\"error\":\"missing playerId\"}");
    }

    @Test
    public void aPlayerWithoutGamesHasEverythingAtZero() {
        UseCase.Output output = stats.execute(as("ana"));

        assertThat(output.status()).isEqualTo(200);
        assertThat(body(output)).isEqualTo("{\"played\":0,\"wins\":0,\"losses\":0,\"draws\":0}");
    }

    @Test
    public void statsShowAFinishedGameOnTheNextQuery() {
        lake.add(created("g1", "ana", Color.White, T0),
                joined("g1", "bob", Color.Black, T0.plusSeconds(1)),
                move("g1", "e2e4", "Ongoing", T0.plusSeconds(2)));
        assertThat(body(stats.execute(as("ana")))).isEqualTo("{\"played\":0,\"wins\":0,\"losses\":0,\"draws\":0}");

        lake.add(finished("g1", GameResult.BlackWins, "Resigned", T0.plusSeconds(3)));   // game-service escribe el final

        assertThat(body(stats.execute(as("ana")))).isEqualTo("{\"played\":1,\"wins\":0,\"losses\":1,\"draws\":0}");
        assertThat(body(stats.execute(as("bob")))).isEqualTo("{\"played\":1,\"wins\":1,\"losses\":0,\"draws\":0}");
    }
}
