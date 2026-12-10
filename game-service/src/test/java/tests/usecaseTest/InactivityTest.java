package tests.usecaseTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.CastlingMoveGenerator;
import software.ulpgc.chess.application.domain.service.DisconnectionPolicy;
import software.ulpgc.chess.application.domain.service.GameExpiry;
import software.ulpgc.chess.application.domain.service.EnPassantMoveGenerator;
import software.ulpgc.chess.application.domain.service.GameRules;
import software.ulpgc.chess.application.domain.service.InactivityPolicy;
import software.ulpgc.chess.application.domain.service.GamePlayer;
import software.ulpgc.chess.application.domain.service.MoveApplier;
import software.ulpgc.chess.application.domain.service.MoveGenerate;
import software.ulpgc.chess.application.domain.service.PawnMoveGenerate;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameResult;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.usecases.ResignGameUseCase;
import software.ulpgc.chess.application.usecases.RetrieveGameUseCase;
import software.ulpgc.chess.application.usecases.UpdateGameUseCase;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenBoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenPositionDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenStateDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.GameJsonDeserializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenBoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenPositionSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenStateSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.GameJsonSerializer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/** Tiempo agotado por inactividad a través de los casos de uso: GameLoader con los dos límites reales (180 s). */
class InactivityTest {

    private static final Duration LIMIT = Duration.ofSeconds(180);
    private static final Instant T0 = Instant.parse("2026-12-10T10:00:00Z");
    private static final String ID = "123e4567-e89b-42d3-a456-426614174000";
    private static final Player WHITE = new Player("p1", "Ana");
    private static final Player BLACK = new Player("p2", "Luis");

    private final AtomicReference<Instant> time = new AtomicReference<>(T0);
    private final Clock clock = time::get;
    private final InMemoryGameStore store = new InMemoryGameStore();
    private final InMemoryPresenceTracker presence = new InMemoryPresenceTracker();
    private final GameJsonSerializer serializer =
            new GameJsonSerializer(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()));
    private final GameJsonDeserializer deserializer =
            new GameJsonDeserializer(new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer()));
    private final GameRules rules = new GameRules(new MoveGenerate(new PawnMoveGenerate()), new CastlingMoveGenerator(), new EnPassantMoveGenerator());
    private final GameEventPublisher events = new GameEventPublisher();
    private final RecordingListener recorder = new RecordingListener();
    private final GameLoader loader = new GameLoader(store, deserializer, serializer, presence,
            new GameExpiry(new DisconnectionPolicy(LIMIT), new InactivityPolicy(LIMIT)), clock, events);

    private final RetrieveGameUseCase retrieve = new RetrieveGameUseCase(loader, serializer);
    private final UpdateGameUseCase update =
            new UpdateGameUseCase(store, loader, clock, serializer, new GamePlayer(new MoveApplier(rules), rules), events);
    private final ResignGameUseCase resign = new ResignGameUseCase(store, loader, clock, serializer, events);

    @BeforeEach
    void ongoingGameJoinedAtT0() {
        events.subscribe(recorder);
        store.save(ID, serializer.serialize(Game.start(ID, "ABC234", WHITE, Color.White, T0).join(BLACK, T0)));
    }

    private Game storedGame() {
        return deserializer.deserialize(store.load(ID).orElseThrow());
    }

    private static Instant at(long seconds) {
        return T0.plusSeconds(seconds);
    }

    private static Map<String, String> params(Player player) {
        Map<String, String> params = new HashMap<>(Map.of("id", ID));
        params.put("playerId", player.id());
        params.put("playerName", player.name());
        return params;
    }

    private UseCase.Output run(UseCase useCase, Map<String, String> params, long seconds) {
        time.set(at(seconds));
        return useCase.execute(params::get);
    }

    private UseCase.Output poll(Player player, long seconds) {
        return run(retrieve, params(player), seconds);
    }

    private UseCase.Output move(Player player, String move, long seconds) {
        Map<String, String> params = params(player);
        params.put("move", move);
        return run(update, params, seconds);
    }

    private Game gameIn(UseCase.Output output) {
        return deserializer.deserialize(new String(output.result(), StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Con los dos conectados pero sin mover, a los 180 s el GET devuelve y guarda TimedOut")
    void connectedPlayersWhoNeverMoveTimeOut() {
        poll(WHITE, 60);
        poll(BLACK, 60);
        poll(WHITE, 120);
        poll(BLACK, 120);
        poll(WHITE, 170);
        poll(BLACK, 170);

        UseCase.Output output = poll(BLACK, 180);

        assertThat(output.status()).isEqualTo(200);
        assertThat(gameIn(output).status()).isEqualTo(GameStatus.TimedOut);
        assertThat(gameIn(output).result()).contains(GameResult.BlackWins);
        assertThat(storedGame().status()).isEqualTo(GameStatus.TimedOut);
        assertThat(storedGame().lastActivity()).isEqualTo(at(180));
    }

    @Test
    @DisplayName("Cada jugada reinicia el plazo: tras mover a los 170 s, las negras pierden a los 350 s")
    void aMoveResetsTheDeadline() {
        poll(BLACK, 100);
        assertThat(move(WHITE, "e2e4", 170).status()).isEqualTo(200);
        poll(BLACK, 250);
        poll(WHITE, 290);

        assertThat(poll(BLACK, 300).status()).isEqualTo(200);
        assertThat(storedGame().status()).isEqualTo(GameStatus.Ongoing);
        poll(BLACK, 340);
        assertThat(storedGame().status()).isEqualTo(GameStatus.Ongoing);

        UseCase.Output output = poll(WHITE, 350);

        assertThat(gameIn(output).status()).isEqualTo(GameStatus.TimedOut);
        assertThat(gameIn(output).result()).contains(GameResult.WhiteWins);
        assertThat(gameIn(output).lastActivity()).isEqualTo(at(350));
    }

    @Test
    @DisplayName("Mover cuando ya se agotó el tiempo da 409 y no se aplica la jugada")
    void moveAfterTimeoutIsRejected() {
        poll(WHITE, 100);
        poll(BLACK, 100);

        UseCase.Output output = move(WHITE, "e2e4", 190);

        assertThat(output.status()).isEqualTo(409);
        assertThat(storedGame().status()).isEqualTo(GameStatus.TimedOut);
        assertThat(storedGame().moves()).isEmpty();
    }

    @Test
    @DisplayName("Rendirse cuando ya se agotó el tiempo da 409 y se mantiene el resultado del timeout")
    void resignAfterTimeoutKeepsTimeoutResult() {
        poll(WHITE, 100);
        poll(BLACK, 100);

        UseCase.Output output = run(resign, params(BLACK), 190);

        assertThat(output.status()).isEqualTo(409);
        assertThat(storedGame().status()).isEqualTo(GameStatus.TimedOut);
        assertThat(storedGame().result()).contains(GameResult.BlackWins);
    }

    @Test
    @DisplayName("El timeout publica GameFinished(TimedOut) una sola vez, con la hora del plazo")
    void timeoutIsPublishedOnce() {
        poll(WHITE, 100);
        poll(BLACK, 100);

        poll(BLACK, 190);
        poll(WHITE, 250);
        poll(BLACK, 300);

        assertThat(recorder.events().stream().filter(GameFinished.class::isInstance).toList())
                .containsExactly(new GameFinished(ID, GameStatus.TimedOut, GameResult.BlackWins, at(180)));
    }

    @Test
    @DisplayName("Si vencen las dos reglas, gana la que venció antes: aquí el tiempo (180 s) y no la desconexión (350 s)")
    void inactivityWinsWhenItExpiredFirst() {
        poll(WHITE, 170);
        poll(BLACK, 175);

        UseCase.Output output = poll(BLACK, 400);

        assertThat(gameIn(output).status()).isEqualTo(GameStatus.TimedOut);
        assertThat(gameIn(output).result()).contains(GameResult.BlackWins);
        assertThat(gameIn(output).lastActivity()).isEqualTo(at(180));
    }

    @Test
    @DisplayName("Si vencen las dos reglas, gana la que venció antes: aquí la desconexión (190 s) y no el tiempo (280 s)")
    void disconnectionWinsWhenItExpiredFirst() {
        poll(BLACK, 10);
        move(WHITE, "e2e4", 100);

        UseCase.Output output = poll(WHITE, 300);

        assertThat(gameIn(output).status()).isEqualTo(GameStatus.Abandoned);
        assertThat(gameIn(output).result()).contains(GameResult.WhiteWins);
        assertThat(gameIn(output).lastActivity()).isEqualTo(at(190));
    }
}
