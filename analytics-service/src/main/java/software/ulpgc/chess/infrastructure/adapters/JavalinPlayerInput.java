package software.ulpgc.chess.infrastructure.adapters;

import io.javalin.http.Context;
import software.ulpgc.chess.application.UseCase;

/**
 * Adaptador de entrada: el jugador sale SOLO de la cabecera X-Player-Id, que pone nginx
 * después de comprobar el token con login-service (y que sobrescribe la que mande el cliente).
 * Nunca de la URL ni del formulario.
 */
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
