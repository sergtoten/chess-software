package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;

import java.util.Optional;

/** Lee el jugador de la sesión (lo pone nginx tras comprobar el token; el cliente no puede falsearlo). */
final class PlayerIdReader {

    static final String PLAYER_ID = "playerId";

    static Optional<String> from(UseCase.Input input) {
        String id = input.get(PLAYER_ID);
        return id == null || id.isBlank() ? Optional.empty() : Optional.of(id);
    }
}
