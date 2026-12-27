package tests.eventsTest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.event.PlayerJoined;
import software.ulpgc.chess.application.model.game.GameResult;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.infrastructure.adapters.events.DataLakeGameEventListener;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DataLakeGameEventListenerTest {

    private static final Instant T0 = Instant.parse("2026-12-07T10:00:00Z");

    @TempDir
    Path lake;

    private DataLakeGameEventListener listener() {
        return new DataLakeGameEventListener(lake.toFile());
    }

    private List<JsonObject> linesOf(String day) throws IOException {
        return Files.readAllLines(lake.resolve(day + ".jsonl")).stream()
                .map(line -> JsonParser.parseString(line).getAsJsonObject())
                .toList();
    }

    private static JsonObject dataOf(JsonObject line) {
        return line.getAsJsonObject("data");
    }

    @Test
    @DisplayName("GameCreated escribe una línea con tipo, id, partida, sala, jugador, color y hora")
    void gameCreatedLine() throws IOException {
        listener().on(new GameCreated("g1", "ABC234", "p1", Color.White, T0));

        List<JsonObject> lines = linesOf("2026-12-07");
        assertThat(lines).hasSize(1);
        JsonObject line = lines.getFirst();
        assertThat(line.get("type").getAsString()).isEqualTo("GameCreated");
        assertThat(line.get("eventId").getAsString()).isNotBlank();
        assertThat(line.get("gameId").getAsString()).isEqualTo("g1");
        assertThat(dataOf(line).get("roomCode").getAsString()).isEqualTo("ABC234");
        assertThat(dataOf(line).get("playerId").getAsString()).isEqualTo("p1");
        assertThat(dataOf(line).get("color").getAsString()).isEqualTo("White");
        assertThat(line.get("occurredAt").getAsString()).isEqualTo("2026-12-07T10:00:00Z");
    }

    @Test
    @DisplayName("MoveMade con promoción guarda la jugada en UCI (a7a8q) y el estado")
    void moveMadeWithPromotion() throws IOException {
        PlayedMove promotion = new PlayedMove(new Move(Square.at("a7"), Square.at("a8")), Optional.of(Piece.WhiteQueen));
        listener().on(new MoveMade("g1", "p1", Color.White, promotion, GameStatus.Check, T0));

        JsonObject line = linesOf("2026-12-07").getFirst();
        assertThat(line.get("type").getAsString()).isEqualTo("MoveMade");
        assertThat(dataOf(line).get("move").getAsString()).isEqualTo("a7a8q");
        assertThat(dataOf(line).get("status").getAsString()).isEqualTo("Check");
        assertThat(dataOf(line).get("playerId").getAsString()).isEqualTo("p1");
        assertThat(dataOf(line).get("color").getAsString()).isEqualTo("White");
    }

    @Test
    @DisplayName("GameFinished guarda el resultado y el motivo")
    void gameFinishedLine() throws IOException {
        listener().on(new GameFinished("g1", GameStatus.Checkmate, GameResult.BlackWins, T0));

        JsonObject line = linesOf("2026-12-07").getFirst();
        assertThat(line.get("type").getAsString()).isEqualTo("GameFinished");
        assertThat(dataOf(line).get("result").getAsString()).isEqualTo("BlackWins");
        assertThat(dataOf(line).get("reason").getAsString()).isEqualTo("Checkmate");
    }

    @Test
    @DisplayName("Los campos que no tiene el evento no se escriben (PlayerJoined sin result ni move)")
    void nullFieldsAreOmitted() throws IOException {
        listener().on(new PlayerJoined("g1", "p2", Color.Black, T0));

        JsonObject line = linesOf("2026-12-07").getFirst();
        assertThat(dataOf(line).get("playerId").getAsString()).isEqualTo("p2");
        assertThat(dataOf(line).get("color").getAsString()).isEqualTo("Black");
        assertThat(dataOf(line).has("result")).isFalse();
        assertThat(dataOf(line).has("reason")).isFalse();
        assertThat(dataOf(line).has("move")).isFalse();
        assertThat(dataOf(line).has("roomCode")).isFalse();
    }

    @Test
    @DisplayName("Dos eventos del mismo día se añaden al mismo fichero, en orden")
    void sameDayAppendsInOrder() throws IOException {
        DataLakeGameEventListener listener = listener();
        listener.on(new GameCreated("g1", "ABC234", "p1", Color.White, T0));
        listener.on(new PlayerJoined("g1", "p2", Color.Black, T0.plusSeconds(60)));

        List<JsonObject> lines = linesOf("2026-12-07");
        assertThat(lines).extracting(line -> line.get("type").getAsString())
                .containsExactly("GameCreated", "PlayerJoined");
    }

    @Test
    @DisplayName("Eventos de días distintos (en UTC) van a ficheros distintos")
    void differentDaysGoToDifferentFiles() throws IOException {
        DataLakeGameEventListener listener = listener();
        listener.on(new GameCreated("g1", "ABC234", "p1", Color.White, Instant.parse("2026-12-07T23:59:59Z")));
        listener.on(new PlayerJoined("g1", "p2", Color.Black, Instant.parse("2026-12-08T00:00:00Z")));

        assertThat(linesOf("2026-12-07")).hasSize(1);
        assertThat(linesOf("2026-12-08")).hasSize(1);
    }

    @Test
    @DisplayName("Cada línea tiene un eventId distinto")
    void eventIdsAreUnique() throws IOException {
        DataLakeGameEventListener listener = listener();
        GameCreated event = new GameCreated("g1", "ABC234", "p1", Color.White, T0);
        listener.on(event);
        listener.on(event);

        List<JsonObject> lines = linesOf("2026-12-07");
        assertThat(lines.get(0).get("eventId").getAsString())
                .isNotEqualTo(lines.get(1).get("eventId").getAsString());
    }

    @Test
    @DisplayName("Si la carpeta del lago no existe, se crea")
    void createsMissingFolder() {
        File missing = lake.resolve("datalake").resolve("nested").toFile();

        new DataLakeGameEventListener(missing).on(new GameCreated("g1", "ABC234", "p1", Color.White, T0));

        assertThat(new File(missing, "2026-12-07.jsonl")).exists();
    }
}
