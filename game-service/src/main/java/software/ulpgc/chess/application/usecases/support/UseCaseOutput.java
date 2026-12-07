package software.ulpgc.chess.application.usecases.support;

import software.ulpgc.chess.application.UseCase;

import java.nio.charset.StandardCharsets;

public record UseCaseOutput(int status, byte[] result) implements UseCase.Output {
    public static UseCaseOutput error(int status, String message) {
        String body = "{\"error\":\"" + message + "\"}";
        return new UseCaseOutput(status, body.getBytes(StandardCharsets.UTF_8));
    }
}
