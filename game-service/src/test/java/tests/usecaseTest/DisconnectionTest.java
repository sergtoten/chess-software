package tests.usecaseTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.CastlingMoveGenerator;
import software.ulpgc.chess.application.domain.service.EnPassantMoveGenerator;
import software.ulpgc.chess.application.domain.service.DisconnectionPolicy;
import software.ulpgc.chess.application.domain.service.GameExpiry;
import software.ulpgc.chess.application.domain.service.InactivityPolicy;
import software.ulpgc.chess.application.domain.service.GameRules;
import software.ulpgc.chess.application.domain.service.GamePlayer;
import software.ulpgc.chess.application.domain.service.MoveApplier;
import software.ulpgc.chess.application.domain.service.MoveGenerate;
import software.ulpgc.chess.application.domain.service.PawnMoveGenerate;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameResult;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.LegalMovesUseCase;
import software.ulpgc.chess.application.usecases.ResignGameUseCase;
import software.ulpgc.chess.application.usecases.RetrieveGameUseCase;
import software.ulpgc.chess.application.usecases.UpdateGameUseCase;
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
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/** Abandono por desconexión a través de los casos de uso: GameLoader + DisconnectionPolicy con un límite real. */
class DisconnectionTest {

    private static final Duration LIMIT = Duration.ofSeconds(180);
    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");
    private static final String ID = "123e4567-e89b-42d3-a456-426614174000";
    private static final Player WHITE = new Player("p1", "Ana");
    private static final Player BLACK = new Player("p2", "Luis");
    private static final Player OUTSIDER = new Player("p3", "Carla");

    private final AtomicReference<Instant> time = new AtomicReference<>(T0);
    private final Clock clock = time::get;
    private final InMemoryGameStore store = new InMemoryGameStore();
    private final InMemoryPresenceTracker presence = new InMemoryPresenceTracker();
    private final GameJsonSerializer serializer =
            new GameJsonSerializer(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()));
    private final GameJsonDeserializer deserializer =
            new GameJsonDeserializer(new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer()));
    private final GameRules rules = new GameRules(new MoveGenerate(new PawnMoveGenerate()), new CastlingMoveGenerator(), new EnPassantMoveGenerator());
    private final GameLoader loader =
            new GameLoader(store, deserializer, serializer, presence, new GameExpiry(new DisconnectionPolicy(LIMIT), new InactivityPolicy(Duration.ofDays(36_500))), clock, new GameEventPublisher());

    private final RetrieveGameUseCase retrieve = new RetrieveGameUseCase(loader, serializer);
    private final UpdateGameUseCase update =
            new UpdateGameUseCase(store, loader, clock, serializer, new GamePlayer(new MoveApplier(rules), rules), new GameEventPublisher());
    private final ResignGameUseCase resign = new ResignGameUseCase(store, loader, clock, serializer, new GameEventPublisher());
    private final LegalMovesUseCase legalMoves = new LegalMovesUseCase(loader, new MovesJsonSerializer(), rules);

    @BeforeEach
    void ongoingGameJoinedAtT0() {
        save(Game.start(ID, "ABC234", WHITE, Color.White, T0).join(BLACK, T0));
    }

    private void save(Game game) {
        store.save(ID, serializer.serialize(game));
    }

    private Game storedGame() {
        return deserializer.deserialize(store.load(ID).orElseThrow());
    }

    private static Instant at(long seconds) {
        return T0.plusSeconds(seconds);
    }

    private static Map<String, String> params(Player player) {
        Map<String, String> params = new HashMap<>(Map.of("id", ID));
        if (player != null) {
            params.put("playerId", player.id());
            params.put("playerName", player.name());
        }
        return params;
    }

    private UseCase.Output run(UseCase useCase, Map<String, String> params, long seconds) {
        time.set(at(seconds));
        return useCase.execute(params::get);
    }

    private UseCase.Output poll(Player player, long seconds) {
        return run(retrieve, params(player), seconds);
    }

    private Game gameIn(UseCase.Output output) {
        return deserializer.deserialize(new String(output.result(), StandardCharsets.UTF_8));
    }

    private static String body(UseCase.Output output) {
        return new String(output.result(), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("Un GET con jugador apunta su señal a la hora actual")
    void pollRecordsSignal() {
        poll(WHITE, 30);

        assertThat(presence.lastSeen(ID, Color.White)).contains(at(30));
        assertThat(presence.lastSeen(ID, Color.Black)).isEmpty();
    }

    @Test
    @DisplayName("Un GET sin jugador o de un tercero responde 200 y no apunta señal")
    void pollWithoutPlayerRecordsNothing() {
        assertThat(poll(null, 30).status()).isEqualTo(200);
        assertThat(poll(OUTSIDER, 40).status()).isEqualTo(200);

        assertThat(presence.lastSeen(ID, Color.White)).isEmpty();
        assertThat(presence.lastSeen(ID, Color.Black)).isEmpty();
    }

    @Test
    @DisplayName("Si las blancas no dan señal en 180 s, el GET de las negras devuelve y guarda la partida abandonada")
    void silentWhiteAbandonsAtDeadline() {
        poll(BLACK, 60);
        poll(BLACK, 120);
        poll(BLACK, 170);

        UseCase.Output output = poll(BLACK, 180);

        assertThat(output.status()).isEqualTo(200);
        assertThat(gameIn(output).status()).isEqualTo(GameStatus.Abandoned);
        assertThat(gameIn(output).result()).contains(GameResult.BlackWins);
        assertThat(storedGame().status()).isEqualTo(GameStatus.Abandoned);
        assertThat(storedGame().result()).contains(GameResult.BlackWins);
    }

    @Test
    @DisplayName("Un segundo antes del plazo la partida sigue en curso")
    void beforeDeadlineStillOngoing() {
        poll(BLACK, 170);

        UseCase.Output output = poll(BLACK, 179);

        assertThat(gameIn(output).status()).isEqualTo(GameStatus.Ongoing);
        assertThat(storedGame().status()).isEqualTo(GameStatus.Ongoing);
    }

    @Test
    @DisplayName("Si las blancas vuelven tras 10 minutos, su propio GET les da la partida perdida")
    void returningPlayerDoesNotEscape() {
        poll(WHITE, 10);
        poll(BLACK, 150);

        UseCase.Output output = poll(WHITE, 600);

        assertThat(gameIn(output).status()).isEqualTo(GameStatus.Abandoned);
        assertThat(gameIn(output).result()).contains(GameResult.BlackWins);
        assertThat(gameIn(output).lastActivity()).isEqualTo(at(190));
    }

    @Test
    @DisplayName("Mover cuando el rival ya superó el plazo da 409 y no se aplica el movimiento")
    void moveAfterRivalExpiredIsRejected() {
        poll(WHITE, 100);
        Map<String, String> params = params(WHITE);
        params.put("move", "e2e4");

        UseCase.Output output = run(update, params, 200);

        assertThat(output.status()).isEqualTo(409);
        assertThat(storedGame().status()).isEqualTo(GameStatus.Abandoned);
        assertThat(storedGame().result()).contains(GameResult.WhiteWins);
        assertThat(storedGame().moves()).isEmpty();
    }

    @Test
    @DisplayName("Rendirse en una partida ya caducada da 409 y se mantiene el resultado del abandono")
    void resignAfterExpiryKeepsAbandonResult() {
        poll(WHITE, 100);

        UseCase.Output output = run(resign, params(WHITE), 200);

        assertThat(output.status()).isEqualTo(409);
        assertThat(storedGame().status()).isEqualTo(GameStatus.Abandoned);
        assertThat(storedGame().result()).contains(GameResult.WhiteWins);
    }

    @Test
    @DisplayName("Las pistas de una partida caducada son una lista vacía")
    void legalMovesAfterExpiryAreEmpty() {
        poll(WHITE, 100);

        UseCase.Output output = run(legalMoves, params(WHITE), 200);

        assertThat(output.status()).isEqualTo(200);
        assertThat(body(output)).isEqualTo("{\"moves\":[]}");
    }

    @Test
    @DisplayName("Una partida en Waiting no caduca aunque pasen horas")
    void waitingNeverExpires() {
        save(Game.start(ID, "ABC234", WHITE, Color.White, T0));

        UseCase.Output output = poll(WHITE, 10_000);

        assertThat(gameIn(output).status()).isEqualTo(GameStatus.Waiting);
    }

    @Test
    @DisplayName("Si los dos hacen polling cada minuto, la partida sigue en curso")
    void bothPollingKeepsGameAlive() {
        for (long second = 60; second <= 600; second += 60) {
            poll(WHITE, second);
            poll(BLACK, second);
        }

        assertThat(storedGame().status()).isEqualTo(GameStatus.Ongoing);
    }
}
