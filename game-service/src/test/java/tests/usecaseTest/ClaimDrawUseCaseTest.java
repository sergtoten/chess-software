package tests.usecaseTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.infrastructure.adapters.events.GameEventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.event.GameEvent;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameResult;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.model.game.Seat;
import software.ulpgc.chess.application.usecases.ClaimDrawUseCase;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenBoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenPositionDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenStateDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.GameJsonDeserializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenBoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenPositionSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenStateSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.GameJsonSerializer;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ClaimDrawUseCaseTest {

    private static final Instant CREATED = Instant.parse("2026-12-10T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-10T10:30:00Z");
    private static final String ID = "123e4567-e89b-42d3-a456-426614174000";
    private static final Player WHITE = new Player("p1", "Ana");
    private static final Player BLACK = new Player("p2", "Luis");
    private static final String WHITE_TO_MOVE_100 = "4k3/8/8/8/8/8/8/4K3 w - - 100 60";
    private static final String WHITE_TO_MOVE_99 = "4k3/8/8/8/8/8/8/4K3 w - - 99 60";

    private final InMemoryGameStore store = new InMemoryGameStore();
    private final GameEventPublisher events = new GameEventPublisher();
    private final RecordingListener recorder = new RecordingListener();
    private final FenPositionDeserializer fen =
            new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer());
    private final GameJsonSerializer serializer =
            new GameJsonSerializer(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()));
    private final GameJsonDeserializer deserializer = new GameJsonDeserializer(fen);
    private final ClaimDrawUseCase useCase = new ClaimDrawUseCase(
            store, TestLoaders.withoutTimeout(store, () -> NOW), () -> NOW, serializer, events);

    private Game gameWith(String position, GameStatus status) {
        return new Game(ID, "ABC234", new Seat(Optional.of(WHITE), Optional.of(BLACK)), fen.deserialize(position),
                List.of(), status, Optional.empty(), CREATED, CREATED);
    }

    private void saved(Game game) {
        store.save(ID, serializer.serialize(game));
    }

    private Game storedGame() {
        return deserializer.deserialize(store.load(ID).orElseThrow());
    }

    private UseCase.Output claim(Player player) {
        Map<String, String> params = Map.of("id", ID, "playerId", player.id(), "playerName", player.name());
        return useCase.execute(params::get);
    }

    private static String body(UseCase.Output output) {
        return new String(output.result(), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("El jugador con el turno y 100 medios movimientos reclama: 200, DrawClaimed, Draw y guardada con la hora del reloj")
    void claimWithTheTurnAndTheCounterAtLimit() {
        saved(gameWith(WHITE_TO_MOVE_100, GameStatus.Ongoing));

        UseCase.Output output = claim(WHITE);

        assertThat(output.status()).isEqualTo(200);
        Game game = deserializer.deserialize(body(output));
        assertThat(game.status()).isEqualTo(GameStatus.DrawClaimed);
        assertThat(game.result()).contains(GameResult.Draw);
        assertThat(game.lastActivity()).isEqualTo(NOW);
        assertThat(storedGame()).isEqualTo(game);
    }

    @Test
    @DisplayName("Con 99 medios movimientos todavía no se pueden pedir tablas: 409 y la partida no cambia")
    void claimBeforeTheLimit() {
        Game before = gameWith(WHITE_TO_MOVE_99, GameStatus.Ongoing);
        saved(before);

        UseCase.Output output = claim(WHITE);

        assertThat(output.status()).isEqualTo(409);
        assertThat(body(output)).contains("fifty-move rule not reached");
        assertThat(storedGame()).isEqualTo(before);
    }

    @Test
    @DisplayName("El rival, que no tiene el turno, no puede reclamar aunque se cumpla la regla: 409")
    void claimOutOfTurn() {
        Game before = gameWith(WHITE_TO_MOVE_100, GameStatus.Ongoing);
        saved(before);

        UseCase.Output output = claim(BLACK);

        assertThat(output.status()).isEqualTo(409);
        assertThat(body(output)).contains("not your turn");
        assertThat(storedGame()).isEqualTo(before);
    }

    @Test
    @DisplayName("Un tercero que no juega la partida recibe 403 y la partida no cambia")
    void thirdPlayerCannotClaim() {
        Game before = gameWith(WHITE_TO_MOVE_100, GameStatus.Ongoing);
        saved(before);

        assertThat(claim(new Player("p3", "Eva")).status()).isEqualTo(403);
        assertThat(storedGame()).isEqualTo(before);
    }

    @Test
    @DisplayName("En espera de rival o con la partida ya terminada devuelve 409 y no cambia nada")
    void claimWhenNotInProgress() {
        Game waiting = gameWith(WHITE_TO_MOVE_100, GameStatus.Waiting);
        saved(waiting);
        assertThat(claim(WHITE).status()).isEqualTo(409);
        assertThat(storedGame()).isEqualTo(waiting);

        Game resigned = gameWith(WHITE_TO_MOVE_100, GameStatus.Ongoing).resign(Color.Black, CREATED);
        saved(resigned);
        assertThat(claim(WHITE).status()).isEqualTo(409);
        assertThat(storedGame()).isEqualTo(resigned);
    }

    @Test
    @DisplayName("Sin id, con id mal formado o sin jugador devuelve 400; con un id que no existe, 404")
    void badInput() {
        saved(gameWith(WHITE_TO_MOVE_100, GameStatus.Ongoing));
        Map<String, String> noId = Map.of("playerId", WHITE.id(), "playerName", WHITE.name());
        Map<String, String> badId = Map.of("id", "../x", "playerId", WHITE.id(), "playerName", WHITE.name());
        Map<String, String> noPlayer = Map.of("id", ID);
        Map<String, String> unknown = Map.of("id", "223e4567-e89b-42d3-a456-426614174000",
                "playerId", WHITE.id(), "playerName", WHITE.name());

        assertThat(useCase.execute(noId::get).status()).isEqualTo(400);
        assertThat(useCase.execute(badId::get).status()).isEqualTo(400);
        assertThat(useCase.execute(noPlayer::get).status()).isEqualTo(400);
        assertThat(useCase.execute(unknown::get).status()).isEqualTo(404);
        assertThat(storedGame().status()).isEqualTo(GameStatus.Ongoing);
    }

    @Test
    @DisplayName("Publica GameFinished(DrawClaimed, Draw) una sola vez y cuando la partida ya está guardada")
    void publishesGameFinishedAfterSaving() {
        events.subscribe(recorder);
        List<GameStatus> storedWhenPublished = new ArrayList<>();
        events.subscribe((GameEvent event) -> storedWhenPublished.add(storedGame().status()));
        saved(gameWith(WHITE_TO_MOVE_100, GameStatus.Ongoing));

        claim(WHITE);

        assertThat(recorder.events()).containsExactly(new GameFinished(ID, GameStatus.DrawClaimed, GameResult.Draw, NOW));
        assertThat(storedWhenPublished).containsExactly(GameStatus.DrawClaimed);
    }
}
