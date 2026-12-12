package software.ulpgc.chess.infrastructure.adapters;

import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;

public class JavalinPlayerInput implements UseCase.Input {

    private final Context context;

    public JavalinPlayerInput(Context context) {
        this.context = context;
    }

    @Override
    public String get(String key) {
        return "playerId".equals(key) ? context.header("X-Player-Id") : null;
    }
}
