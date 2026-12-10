package tests.usecaseTest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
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
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.event.GameEvent;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.event.PlayerJoined;
import software.ulpgc.chess.application.model.game.Game;
import software.ulpgc.chess.application.model.game.GameResult;
import software.ulpgc.chess.application.model.game.GameStatus;
import software.ulpgc.chess.application.model.game.PlayedMove;
import software.ulpgc.chess.application.model.game.Player;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.usecases.CreateGameUseCase;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.application.usecases.JoinGameUseCase;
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

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/** Qué eventos publica cada caso de uso (y cuándo no publica ninguno). */
class GameEventsTest {

    private static final Instant T0 = Instant.parse("2026-12-04T10:00:00Z");
    private static final String ID = "123e4567-e89b-42d3-a456-426614174000";
    private static final String CODE = "ABC234";
    private static final Player WHITE = new Player("p1", "Ana");
    private static final Player BLACK = new Player("p2", "Luis");
    private static final Player OUTSIDER = new Player("p3", "Carla");
    private static final String STALEMATE_IN_ONE = "k7/8/1K6/8/8/8/8/2Q5 w - - 0 1";

    private final AtomicReference<Instant> time = new AtomicReference<>(T0);
    private final Clock clock = time::get;
    private final InMemoryGameStore store = new InMemoryGameStore();
    private final InMemoryRoomIndex index = new InMemoryRoomIndex();
    private final GameJsonSerializer serializer =
            new GameJsonSerializer(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()));
    private final FenPositionDeserializer fen = new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer());
    private final GameJsonDeserializer deserializer = new GameJsonDeserializer(fen);
    private final GameRules rules = new GameRules(new MoveGenerate(new PawnMoveGenerate()), new CastlingMoveGenerator(), new EnPassantMoveGenerator());

    private final GameEventPublisher events = new GameEventPublisher();
    private final RecordingListener recorder = new RecordingListener();
    private final GameLoader loader = new GameLoader(store, deserializer, serializer, new InMemoryPresenceTracker(),
            new GameExpiry(new DisconnectionPolicy(Duration.ofSeconds(180)), new InactivityPolicy(Duration.ofDays(36_500))), clock, events);

    private final CreateGameUseCase create =
            new CreateGameUseCase(store, index, serializer, clock, () -> Color.White, () -> CODE, events);
    private final JoinGameUseCase join = new JoinGameUseCase(store, clock, index, deserializer, serializer, events);
    private final UpdateGameUseCase update =
            new UpdateGameUseCase(store, loader, clock, serializer, new GamePlayer(new MoveApplier(rules), rules), events);
    private final ResignGameUseCase resign = new ResignGameUseCase(store, loader, clock, serializer, events);
    private final RetrieveGameUseCase retrieve = new RetrieveGameUseCase(loader, serializer);
    private final LegalMovesUseCase legalMoves = new LegalMovesUseCase(loader, new MovesJsonSerializer(), rules);

    GameEventsTest() {
        events.subscribe(recorder);
    }

    // --- ayudas ---

    private void saveOngoing() {
        save(Game.start(ID, CODE, WHITE, Color.White, T0).join(BLACK, T0));
    }

    private void save(Game game) {
        store.save(ID, serializer.serialize(game));
    }

    private static Map<String, String> params(Player player, String... extra) {
        Map<String, String> params = new HashMap<>(Map.of("id", ID, "playerId", player.id(), "playerName", player.name()));
        for (int i = 0; i < extra.length; i += 2) params.put(extra[i], extra[i + 1]);
        return params;
    }

    private UseCase.Output run(UseCase useCase, Map<String, String> params) {
        return useCase.execute(params::get);
    }

    private UseCase.Output move(Player player, String move) {
        return run(update, params(player, "move", move));
    }

    private static PlayedMove played(String from, String to) {
        return new PlayedMove(new Move(Square.at(from), Square.at(to)), Optional.empty());
    }

    // --- un evento por cada cambio ---

    @Test
    @DisplayName("Crear una partida publica un solo GameCreated con sus datos")
    void createPublishesGameCreated() {
        UseCase.Output output = create.execute(Map.of("playerId", WHITE.id(), "playerName", WHITE.name())::get);

        assertThat(output.status()).isEqualTo(200);
        assertThat(recorder.events()).hasSize(1);
        GameCreated created = (GameCreated) recorder.events().getFirst();
        assertThat(created.roomCode()).isEqualTo(CODE);
        assertThat(created.creatorId()).isEqualTo(WHITE.id());
        assertThat(created.creatorColor()).isEqualTo(Color.White);
        assertThat(created.occurredAt()).isEqualTo(T0);
        assertThat(store.load(created.gameId())).isPresent();
    }

    @Test
    @DisplayName("Unirse publica PlayerJoined con el invitado y el color que le toca")
    void joinPublishesPlayerJoined() {
        create.execute(Map.of("playerId", WHITE.id(), "playerName", WHITE.name())::get);
        time.set(T0.plusSeconds(30));

        join.execute(Map.of("playerId", BLACK.id(), "playerName", BLACK.name(), "roomCode", CODE)::get);

        assertThat(recorder.events()).hasSize(2);
        String gameId = recorder.events().getFirst().gameId();
        assertThat(recorder.events().getLast())
                .isEqualTo(new PlayerJoined(gameId, BLACK.id(), Color.Black, T0.plusSeconds(30)));
    }

    @Test
    @DisplayName("Un movimiento normal publica un solo MoveMade y ningún GameFinished")
    void moveIsPublished() {
        saveOngoing();
        time.set(T0.plusSeconds(5));

        move(WHITE, "e2e4");

        assertThat(recorder.events()).containsExactly(
                new MoveMade(ID, WHITE.id(), Color.White, played("e2", "e4"), GameStatus.Ongoing, T0.plusSeconds(5)));
    }

    @Test
    @DisplayName("El mate publica MoveMade con Checkmate y después GameFinished")
    void checkmatePublishesMoveThenFinished() {
        saveOngoing();
        move(WHITE, "f2f3");
        move(BLACK, "e7e5");
        move(WHITE, "g2g4");

        move(BLACK, "d8h4");

        List<GameEvent> events = recorder.events();
        assertThat(events).hasSize(5);
        assertThat(events.get(3)).isInstanceOf(MoveMade.class);
        assertThat(((MoveMade) events.get(3)).status()).isEqualTo(GameStatus.Checkmate);
        assertThat(events.get(4)).isEqualTo(new GameFinished(ID, GameStatus.Checkmate, GameResult.BlackWins, T0));
    }

    @Test
    @DisplayName("El ahogado publica MoveMade con Stalemate y GameFinished en tablas")
    void stalematePublishesDraw() {
        Game ongoing = Game.start(ID, CODE, WHITE, Color.White, T0).join(BLACK, T0);
        save(new Game(ID, CODE, ongoing.white(), ongoing.black(), fen.deserialize(STALEMATE_IN_ONE), List.of(),
                GameStatus.Ongoing, Optional.empty(), T0, T0));

        move(WHITE, "c1c7");

        assertThat(recorder.events()).hasSize(2);
        assertThat(((MoveMade) recorder.events().getFirst()).status()).isEqualTo(GameStatus.Stalemate);
        assertThat(recorder.events().getLast()).isEqualTo(new GameFinished(ID, GameStatus.Stalemate, GameResult.Draw, T0));
    }

    @Test
    @DisplayName("Rendirse publica GameFinished con el rival como ganador")
    void resignPublishesGameFinished() {
        saveOngoing();
        time.set(T0.plusSeconds(60));

        run(resign, params(BLACK));

        assertThat(recorder.events()).containsExactly(
                new GameFinished(ID, GameStatus.Resigned, GameResult.WhiteWins, T0.plusSeconds(60)));
    }

    @Test
    @DisplayName("El abandono por desconexión publica GameFinished")
    void abandonPublishesGameFinished() {
        saveOngoing();
        time.set(T0.plusSeconds(200));

        run(retrieve, params(BLACK));

        assertThat(recorder.events()).containsExactly(
                new GameFinished(ID, GameStatus.Abandoned, GameResult.BlackWins, T0.plusSeconds(180)));
    }

    // --- sin eventos cuando no cambia nada ---

    @Test
    @DisplayName("Las peticiones que fallan no publican nada")
    void failedRequestsPublishNothing() {
        saveOngoing();

        assertThat(run(update, params(WHITE)).status()).isEqualTo(400);
        assertThat(move(WHITE, "e2e4").status()).isEqualTo(200);
        int afterValidMove = recorder.events().size();
        assertThat(run(update, Map.of("id", "123e4567-e89b-42d3-a456-000000000000", "playerId", "p1",
                "playerName", "Ana", "move", "e7e5")).status()).isEqualTo(404);
        assertThat(move(WHITE, "d2d4").status()).isEqualTo(409);
        assertThat(move(OUTSIDER, "e7e5").status()).isEqualTo(403);
        assertThat(move(BLACK, "e7e4").status()).isEqualTo(422);

        assertThat(recorder.events()).hasSize(afterValidMove);
    }

    @Test
    @DisplayName("Consultar la partida o pedir las pistas no publica nada")
    void readsPublishNothing() {
        saveOngoing();

        run(retrieve, params(WHITE));
        run(legalMoves, params(WHITE));

        assertThat(recorder.events()).isEmpty();
    }

    @Test
    @DisplayName("Un abandono ya guardado no se vuelve a publicar")
    void abandonIsPublishedOnce() {
        saveOngoing();
        time.set(T0.plusSeconds(200));
        run(retrieve, params(BLACK));
        time.set(T0.plusSeconds(260));

        run(retrieve, params(BLACK));
        run(retrieve, params(WHITE));

        assertThat(recorder.events()).hasSize(1);
    }

    // --- orden respecto al guardado ---

    @Test
    @DisplayName("Cuando llega el evento, la partida ya está guardada con el cambio")
    void eventArrivesAfterSaving() {
        saveOngoing();
        List<Integer> movesStoredWhenNotified = new ArrayList<>();
        events.subscribe(event -> movesStoredWhenNotified.add(
                deserializer.deserialize(store.load(ID).orElseThrow()).moves().size()));

        move(WHITE, "e2e4");

        assertThat(movesStoredWhenNotified).containsExactly(1);
    }
}
