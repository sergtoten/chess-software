package software.ulpgc.chess;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.domain.rules.GamePlayer;
import software.ulpgc.chess.application.domain.rules.GameRules;
import software.ulpgc.chess.application.domain.rules.MoveApplier;
import software.ulpgc.chess.application.ports.events.EventPublisher;
import software.ulpgc.chess.application.ports.system.Clock;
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
import software.ulpgc.chess.infrastructure.adapters.system.RandomColorPicker;
import software.ulpgc.chess.infrastructure.adapters.system.RandomRoomCodeGenerator;
import software.ulpgc.chess.infrastructure.adapters.system.SystemClock;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileGameStore;
import software.ulpgc.chess.infrastructure.adapters.persistence.FilePresenceTracker;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileRoomIndex;
import software.ulpgc.chess.infrastructure.adapters.serializer.MovesJsonSerializer;

import java.io.File;

public class Main {

    static void main() {
        Settings settings = Settings.fromEnvironment();
        Javalin.create(config -> init(config, settings)).start(settings.port());
    }

    private static void init(JavalinConfig config, Settings settings) {
        GameStore store = new FileGameStore(settings.dataDir());
        RoomIndex index = new FileRoomIndex(new File(settings.dataDir(), "rooms"));
        PresenceTracker presence = new FilePresenceTracker(new File(settings.dataDir(), "presence"));
        GameSerializer serializer = Assembly.gameSerializer();
        GameDeserializer deserializer = Assembly.gameDeserializer();
        Clock clock = new SystemClock();
        GameRules rules = Assembly.gameRules();
        GamePlayer player = new GamePlayer(new MoveApplier(rules), rules);

        EventPublisher events = Assembly.eventPublisher(settings.lakeDir());

        GameLoader loader = new GameLoader(store, deserializer, serializer, presence, Assembly.gameExpiry(settings), clock, events);
        UseCase retrieve = new RetrieveGameUseCase(loader, serializer);
        UseCase update = new UpdateGameUseCase(store, loader, clock, serializer, player, events);
        UseCase create = new CreateGameUseCase(store, index, serializer, clock, new RandomColorPicker(), new RandomRoomCodeGenerator(), events);
        UseCase join = new JoinGameUseCase(store, clock, index, deserializer, serializer, events);
        UseCase resign = new ResignGameUseCase(store, loader, clock, serializer, events);
        UseCase claimDraw = new ClaimDrawUseCase(store, loader, clock, serializer, events);
        UseCase legalMoves = new LegalMovesUseCase(loader, new MovesJsonSerializer(), rules);

        routes(config, retrieve, update, create, join, resign, claimDraw, legalMoves);
    }

    private static void routes(JavalinConfig config, UseCase retrieve, UseCase update, UseCase create, UseCase join,
                        UseCase resign, UseCase claimDraw, UseCase legalMoves) {
        config.routes.get("/", c -> execute(c, retrieve));
        config.routes.put("/", c -> execute(c, update));
        config.routes.post("/", c -> execute(c, create));
        config.routes.put("/join", c -> execute(c, join));
        config.routes.put("/resign", c -> execute(c, resign));
        config.routes.put("/draw", c -> execute(c, claimDraw));
        config.routes.get("/moves", c -> execute(c, legalMoves));
    }

    private static void execute(Context context, UseCase operation) {
        UseCase.Output output = operation.execute(new JavalinContextInput(context));
        context.contentType("application/json");
        context.result(output.result());
        context.status(output.status());
    }
}
