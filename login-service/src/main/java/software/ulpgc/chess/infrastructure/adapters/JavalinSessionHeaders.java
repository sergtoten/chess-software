package software.ulpgc.chess.infrastructure.adapters;

import com.google.gson.Gson;
import io.javalin.http.Context;

import java.nio.charset.StandardCharsets;

public final class JavalinSessionHeaders {

    public static final String PLAYER_ID = "X-Player-Id";
    public static final String PLAYER_NAME = "X-Player-Name";
    private static final Gson GSON = new Gson();

    private JavalinSessionHeaders() {
    }

    public static void add(Context context, byte[] sessionJson) {
        SessionJson session = GSON.fromJson(new String(sessionJson, StandardCharsets.UTF_8), SessionJson.class);
        context.header(PLAYER_ID, session.userId());
        context.header(PLAYER_NAME, session.username());
    }

    private record SessionJson(String userId, String username) {
    }
}
