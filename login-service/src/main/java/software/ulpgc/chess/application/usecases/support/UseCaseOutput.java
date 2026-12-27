package software.ulpgc.chess.application.usecases.support;

import software.ulpgc.chess.application.UseCase;

import java.nio.charset.StandardCharsets;

public record UseCaseOutput(int status, byte[] result) implements UseCase.Output {
    public static UseCaseOutput json(int status, String body) {
        return new UseCaseOutput(status, body.getBytes(StandardCharsets.UTF_8));
    }

    public static UseCaseOutput error(int status, String message) {
        return json(status, "{\"error\":\"" + message + "\"}");
    }
}
