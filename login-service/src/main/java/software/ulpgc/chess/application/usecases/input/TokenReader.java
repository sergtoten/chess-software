package software.ulpgc.chess.application.usecases.input;

import software.ulpgc.chess.application.UseCase;

import java.util.Optional;

public final class TokenReader {

    private static final String TOKEN = "token";

    private TokenReader() {}

    public static Optional<String> from(UseCase.Input input) {
        return Optional.ofNullable(input.get(TOKEN)).filter(token -> !token.isBlank());
    }
}
