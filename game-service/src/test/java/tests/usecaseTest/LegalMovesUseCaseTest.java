package tests.usecaseTest;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.CastlingMoveGenerator;
import software.ulpgc.chess.application.domain.service.EnPassantMoveGenerator;
import software.ulpgc.chess.application.domain.service.GameRules;
import software.ulpgc.chess.application.domain.service.MoveGenerate;
import software.ulpgc.chess.application.domain.service.PawnMoveGenerate;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.usecases.LegalMovesUseCase;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenBoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenPositionDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenStateDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.GameJsonDeserializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenBoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenPositionSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenStateSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.GameJsonSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.MovesJsonSerializer;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class LegalMovesUseCaseTest {

    private static final Instant CREATED = Instant.parse("2026-12-03T10:00:00Z");
    private static final Instant JOINED = Instant.parse("2026-12-03T10:05:00Z");
    private static final String ID = "123e4567-e89b-42d3-a456-426614174000";
    private static final String CODE = "ABC234";
    private static final Player WHITE = new Player("p1", "Ana");
    private static final Player BLACK = new Player("p2", "Luis");
    private static final Player OUTSIDER = new Player("p3", "Carla");
    private static final String AFTER_E4_FEN = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1";
    private static final String WHITE_IN_CHECK_FEN = "4k3/8/8/8/8/8/4r3/4K3 w - - 0 1";

    private final InMemoryGameStore store = new InMemoryGameStore();
    private final GameJsonSerializer serializer =
            new GameJsonSerializer(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()));
    private final FenPositionDeserializer fen =
            new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer());
    private final GameJsonDeserializer deserializer = new GameJsonDeserializer(fen);
    private final GameRules rules = new GameRules(new MoveGenerate(new PawnMoveGenerate()), new CastlingMoveGenerator(), new EnPassantMoveGenerator());
    private final LegalMovesUseCase useCase = new LegalMovesUseCase(TestLoaders.withoutTimeout(store, () -> JOINED), new MovesJsonSerializer(), rules);

    private static Game waitingGame() {
        return Game.start(ID, CODE, WHITE, Color.White, CREATED);
    }

    private static Game ongoingGame() {
        return waitingGame().join(BLACK, JOINED);
    }

    private Game gameFrom(String fenPosition, GameStatus status) {
        return new Game(ID, CODE, Optional.of(WHITE), Optional.of(BLACK), fen.deserialize(fenPosition), List.of(),
                status, Optional.empty(), CREATED, JOINED);
    }

    private void saved(Game game) {
        store.save(ID, serializer.serialize(game));
    }

    private UseCase.Output movesFor(Player player) {
        return execute(Map.of("id", ID, "playerId", player.id(), "playerName", player.name()));
    }

    private UseCase.Output execute(Map<String, String> params) {
        return useCase.execute(params::get);
    }

    private static String body(UseCase.Output output) {
        return new String(output.result(), StandardCharsets.UTF_8);
    }

    private static List<String> moves(UseCase.Output output) {
        return JsonParser.parseString(body(output)).getAsJsonObject().getAsJsonArray("moves")
                .asList().stream().map(e -> e.getAsString()).toList();
    }

    // ---------- movimientos devueltos ----------

    @Test
    @DisplayName("Posición inicial, pide blancas con su turno: 200 con los 20 movimientos")
    void initialPositionWhite() {
        saved(ongoingGame());

        UseCase.Output output = movesFor(WHITE);

        assertThat(output.status()).isEqualTo(200);
        assertThat(moves(output)).hasSize(20).contains("e2e4", "g1f3");
    }

    @Test
    @DisplayName("Pide negras con turno de blancas: 200 con la lista vacía")
    void notYourTurn() {
        saved(ongoingGame());

        UseCase.Output output = movesFor(BLACK);

        assertThat(output.status()).isEqualTo(200);
        assertThat(body(output)).isEqualTo("{\"moves\":[]}");
    }

    @Test
    @DisplayName("Tras e2e4, pide negras: 200 con sus 20 movimientos, entre ellos e7e5")
    void blackAfterE4() {
        saved(gameFrom(AFTER_E4_FEN, GameStatus.Ongoing));

        UseCase.Output output = movesFor(BLACK);

        assertThat(output.status()).isEqualTo(200);
        assertThat(moves(output)).hasSize(20).contains("e7e5");
    }

    @Test
    @DisplayName("Partida en Waiting (sin rival): 200 con la lista vacía")
    void waitingGameHasNoMoves() {
        saved(waitingGame());

        UseCase.Output output = movesFor(WHITE);

        assertThat(output.status()).isEqualTo(200);
        assertThat(body(output)).isEqualTo("{\"moves\":[]}");
    }

    @Test
    @DisplayName("En jaque: solo los movimientos que salen del jaque (capturar la torre o apartarse)")
    void onlyMovesThatEscapeCheck() {
        saved(gameFrom(WHITE_IN_CHECK_FEN, GameStatus.Check));

        UseCase.Output output = movesFor(WHITE);

        assertThat(output.status()).isEqualTo(200);
        assertThat(moves(output)).containsExactlyInAnyOrder("e1e2", "e1d1", "e1f1");
    }

    // ---------- errores ----------

    @Test
    @DisplayName("Id ausente o mal formado: 400")
    void missingOrMalformedId() {
        saved(ongoingGame());

        assertThat(execute(Map.of("playerId", WHITE.id(), "playerName", WHITE.name())).status()).isEqualTo(400);
        assertThat(execute(Map.of("id", "../x", "playerId", WHITE.id(), "playerName", WHITE.name())).status()).isEqualTo(400);
    }

    @Test
    @DisplayName("Sin jugador: 400")
    void missingPlayer() {
        saved(ongoingGame());

        assertThat(execute(Map.of("id", ID)).status()).isEqualTo(400);
    }

    @Test
    @DisplayName("Partida inexistente: 404 game not found")
    void gameNotFound() {
        UseCase.Output output = movesFor(WHITE);

        assertThat(output.status()).isEqualTo(404);
        assertThat(body(output)).contains("game not found");
    }

    @Test
    @DisplayName("Un tercero que no juega: 403 not a player of this game")
    void outsiderIsForbidden() {
        saved(ongoingGame());

        UseCase.Output output = movesFor(OUTSIDER);

        assertThat(output.status()).isEqualTo(403);
        assertThat(body(output)).contains("not a player of this game");
    }
}
