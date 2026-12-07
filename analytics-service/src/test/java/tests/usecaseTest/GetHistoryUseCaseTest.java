package tests.usecaseTest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.MartProjection;
import software.ulpgc.chess.application.model.Color;
import software.ulpgc.chess.application.usecases.GetHistoryUseCase;
import software.ulpgc.chess.application.usecases.MartProjector;
import software.ulpgc.chess.infrastructure.adapters.serializer.MartJsonSerializer;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static tests.usecaseTest.TestEvents.created;
import static tests.usecaseTest.TestEvents.foolsMate;

public class GetHistoryUseCaseTest {

    private static final Instant T0 = Instant.parse("2026-12-07T10:00:00Z");

    private final InMemoryEventLog lake = new InMemoryEventLog();
    private final InMemoryAnalyticsStore store = new InMemoryAnalyticsStore();
    private final InMemoryUserDirectory directory = new InMemoryUserDirectory();
    private final UseCase history = new GetHistoryUseCase(
            new MartProjector(lake, store, new MartProjection()), store, directory, new MartJsonSerializer());

    private static UseCase.Input as(String playerId) {
        return Map.of("playerId", playerId)::get;
    }

    private static String body(UseCase.Output output) {
        return new String(output.result(), StandardCharsets.UTF_8);
    }

    private static JsonArray games(UseCase.Output output) {
        return JsonParser.parseString(body(output)).getAsJsonObject().getAsJsonArray("games");
    }

    @Test
    public void missingOrBlankPlayerIs400() {
        assertThat(history.execute(key -> null).status()).isEqualTo(400);
        assertThat(history.execute(as(" ")).status()).isEqualTo(400);
    }

    @Test
    public void gamesComeNewestFirstSeenFromThePlayerWhoAsks() {
        directory.add("bob", "Bob");
        directory.add("carl", "Carl");
        lake.add(foolsMate("g1", "ana", "bob", T0));                       // ana blancas: pierde
        lake.add(foolsMate("g2", "carl", "ana", T0.plusSeconds(3600)));     // ana negras: gana

        UseCase.Output output = history.execute(as("ana"));

        assertThat(output.status()).isEqualTo(200);
        JsonArray games = games(output);
        assertThat(games).hasSize(2);
        JsonObject newest = games.get(0).getAsJsonObject();
        assertThat(newest.get("gameId").getAsString()).isEqualTo("g2");
        assertThat(newest.get("color").getAsString()).isEqualTo("Black");
        assertThat(newest.get("opponent").getAsString()).isEqualTo("Carl");
        assertThat(newest.get("outcome").getAsString()).isEqualTo("Win");
        assertThat(newest.get("status").getAsString()).isEqualTo("Checkmate");
        assertThat(newest.get("moves").getAsInt()).isEqualTo(4);
        JsonObject oldest = games.get(1).getAsJsonObject();
        assertThat(oldest.get("gameId").getAsString()).isEqualTo("g1");
        assertThat(oldest.get("color").getAsString()).isEqualTo("White");
        assertThat(oldest.get("opponent").getAsString()).isEqualTo("Bob");
        assertThat(oldest.get("outcome").getAsString()).isEqualTo("Loss");
    }

    @Test
    public void aRoomWithoutOpponentHasNoOpponentNorOutcome() {
        lake.add(created("g1", "ana", Color.White, T0));

        JsonObject game = games(history.execute(as("ana"))).get(0).getAsJsonObject();

        assertThat(game.get("status").getAsString()).isEqualTo("Waiting");
        assertThat(game.has("opponent")).isFalse();
        assertThat(game.has("outcome")).isFalse();
        assertThat(game.has("finishedAt")).isFalse();
    }

    @Test
    public void aPlayerWithoutGamesGetsAnEmptyList() {
        lake.add(foolsMate("g1", "bob", "carl", T0));

        UseCase.Output output = history.execute(as("ana"));

        assertThat(output.status()).isEqualTo(200);
        assertThat(body(output)).isEqualTo("{\"games\":[]}");
    }
}
