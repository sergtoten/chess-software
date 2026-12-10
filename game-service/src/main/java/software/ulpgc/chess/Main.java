package software.ulpgc.chess;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.service.CastlingMoveGenerator;
import software.ulpgc.chess.application.domain.service.DisconnectionPolicy;
import software.ulpgc.chess.application.domain.service.EnPassantMoveGenerator;
import software.ulpgc.chess.application.domain.service.GameExpiry;
import software.ulpgc.chess.application.domain.service.GamePlayer;
import software.ulpgc.chess.application.domain.service.GameRules;
import software.ulpgc.chess.application.domain.service.InactivityPolicy;
import software.ulpgc.chess.application.domain.service.MoveApplier;
import software.ulpgc.chess.application.domain.service.MoveGenerate;
import software.ulpgc.chess.application.domain.service.PawnMoveGenerate;
import software.ulpgc.chess.application.events.GameEventPublisher;
import software.ulpgc.chess.application.ports.Clock;
import software.ulpgc.chess.application.ports.deserializer.GameDeserializer;
import software.ulpgc.chess.application.ports.persistence.GameStore;
import software.ulpgc.chess.application.ports.persistence.PresenceTracker;
import software.ulpgc.chess.application.ports.persistence.RoomIndex;
import software.ulpgc.chess.application.ports.serializer.GameSerializer;
import software.ulpgc.chess.application.usecases.ClaimDrawUseCase;
import software.ulpgc.chess.application.usecases.CreateGameUseCase;
import software.ulpgc.chess.application.usecases.JoinGameUseCase;
import software.ulpgc.chess.application.usecases.LegalMovesUseCase;
import software.ulpgc.chess.application.usecases.ResignGameUseCase;
import software.ulpgc.chess.application.usecases.RetrieveGameUseCase;
import software.ulpgc.chess.application.usecases.UpdateGameUseCase;
import software.ulpgc.chess.application.usecases.support.GameLoader;
import software.ulpgc.chess.infrastructure.adapters.JavalinContextInput;
import software.ulpgc.chess.infrastructure.adapters.RandomColorPicker;
import software.ulpgc.chess.infrastructure.adapters.RandomRoomCodeGenerator;
import software.ulpgc.chess.infrastructure.adapters.SystemClock;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenBoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenPositionDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenStateDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.GameJsonDeserializer;
import software.ulpgc.chess.infrastructure.adapters.events.DataLakeGameEventListener;
import software.ulpgc.chess.infrastructure.adapters.events.LoggingGameEventListener;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileGameStore;
import software.ulpgc.chess.infrastructure.adapters.persistence.FilePresenceTracker;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileRoomIndex;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenBoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenPositionSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenStateSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.GameJsonSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.MovesJsonSerializer;

import java.io.File;
import java.time.Duration;

public class Main {

    static void main() {
        Settings settings = Settings.fromEnvironment();
        Javalin.create(config -> init(config, settings)).start(settings.port());
    }

    private record Settings(int port, File dataDir, File lakeDir, Duration disconnectTimeout, Duration moveTimeout) {

        static Settings fromEnvironment() {
            return new Settings(
                    Integer.parseInt(envOrDefault("PORT", "8080")),
                    new File(envOrDefault("DATA_DIR", "games")),
                    new File(envOrDefault("LAKE_DIR", "datalake")),
                    seconds("DISCONNECT_TIMEOUT", "180"),
                    seconds("MOVE_TIMEOUT", "180"));
        }
    }

    private static void init(JavalinConfig config, Settings settings) {
        GameStore store = new FileGameStore(settings.dataDir());
        RoomIndex index = new FileRoomIndex(new File(settings.dataDir(), "rooms"));
        PresenceTracker presence = new FilePresenceTracker(new File(settings.dataDir(), "presence"));
        GameSerializer serializer = gameSerializer();
        GameDeserializer deserializer = gameDeserializer();
        Clock clock = new SystemClock();
        GameRules rules = gameRules();
        GamePlayer player = new GamePlayer(new MoveApplier(rules), rules);

        GameEventPublisher events = eventPublisher(settings.lakeDir());

        GameLoader loader = new GameLoader(store, deserializer, serializer, presence, gameExpiry(settings), clock, events);
        UseCase retrieve = new RetrieveGameUseCase(loader, serializer);
        UseCase update = new UpdateGameUseCase(store, loader, clock, serializer, player, events);
        UseCase create = new CreateGameUseCase(store, index, serializer, clock, new RandomColorPicker(), new RandomRoomCodeGenerator(), events);
        UseCase join = new JoinGameUseCase(store, clock, index, deserializer, serializer, events);
        UseCase resign = new ResignGameUseCase(store, loader, clock, serializer, events);
        UseCase claimDraw = new ClaimDrawUseCase(store, loader, clock, serializer, events);
        UseCase legalMoves = new LegalMovesUseCase(loader, new MovesJsonSerializer(), rules);

        config.routes.get("/", c -> execute(c, retrieve));
        config.routes.put("/", c -> execute(c, update));
        config.routes.post("/", c -> execute(c, create));
        config.routes.put("/join", c -> execute(c, join));
        config.routes.put("/resign", c -> execute(c, resign));
        config.routes.put("/draw", c -> execute(c, claimDraw));
        config.routes.get("/moves", c -> execute(c, legalMoves));
    }

    private static GameSerializer gameSerializer() {
        return new GameJsonSerializer(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()));
    }

    private static GameDeserializer gameDeserializer() {
        return new GameJsonDeserializer(new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer()));
    }

    private static GameRules gameRules() {
        return new GameRules(new MoveGenerate(new PawnMoveGenerate()), new CastlingMoveGenerator(), new EnPassantMoveGenerator());
    }

    private static GameExpiry gameExpiry(Settings settings) {
        return new GameExpiry(new DisconnectionPolicy(settings.disconnectTimeout()), new InactivityPolicy(settings.moveTimeout()));
    }

    private static GameEventPublisher eventPublisher(File lakeDir) {
        GameEventPublisher events = new GameEventPublisher();
        events.subscribe(new LoggingGameEventListener());
        events.subscribe(new DataLakeGameEventListener(lakeDir));
        return events;
    }

    private static void execute(Context context, UseCase operation) {
        UseCase.Output output = operation.execute(new JavalinContextInput(context));
        context.contentType("application/json");
        context.result(output.result());
        context.status(output.status());
    }

    private static Duration seconds(String name, String defaultValue) {
        return Duration.ofSeconds(Long.parseLong(envOrDefault(name, defaultValue)));
    }

    private static String envOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value != null ? value : defaultValue;
    }
}
