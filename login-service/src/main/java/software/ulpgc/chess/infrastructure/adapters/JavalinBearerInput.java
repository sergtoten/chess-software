package software.ulpgc.chess.infrastructure.adapters;

import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;

// Lee el token de la cabecera estándar "Authorization: Bearer <token>".
// Sirve para GET (sin cuerpo) sin poner el token en la URL.
public class JavalinBearerInput implements UseCase.Input {
    private static final String TOKEN = "token";
    private static final String PREFIX = "Bearer ";

    private final Context context;

    public JavalinBearerInput(Context context) {
        this.context = context;
    }

    @Override
    public String get(String key) {
        if (!TOKEN.equals(key)) return null;
        String header = context.header("Authorization");
        return header != null && header.startsWith(PREFIX) ? header.substring(PREFIX.length()) : null;
    }
}
