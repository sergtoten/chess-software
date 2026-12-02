package software.ulpgc.chess.infrastructure.adapters;

import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;

import java.util.Map;

public class JavalinContextInput implements UseCase.Input {

    private static final Map<String, String> TRUSTED_HEADERS = Map.of(
            "playerId", "X-Player-Id",
            "playerName", "X-Player-Name");

    private final Context context;

    public JavalinContextInput(Context context) {
        this.context = context;
    }

    @Override
    public String get(String key) {
        String header = TRUSTED_HEADERS.get(key);
        if (header != null) return context.header(header);
        String value = context.queryParam(key);
        return value != null ? value : context.formParam(key);
    }
}