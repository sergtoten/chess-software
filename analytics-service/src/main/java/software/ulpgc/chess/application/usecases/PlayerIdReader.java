package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;

import java.util.Optional;

final class PlayerIdReader {

    static final String PLAYER_ID = "playerId";

    static Optional<String> from(UseCase.Input input) {
        String id = input.get(PLAYER_ID);
        return id == null || id.isBlank() ? Optional.empty() : Optional.of(id);
    }
}
