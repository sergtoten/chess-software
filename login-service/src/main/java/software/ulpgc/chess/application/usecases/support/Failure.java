package software.ulpgc.chess.application.usecases.support;

public enum Failure {
    MISSING_CREDENTIALS(400, "missing username or password"),
    INVALID_CREDENTIALS(401, "invalid username or password"),
    MISSING_TOKEN(401, "missing token"),
    INVALID_SESSION(401, "invalid or expired session");

    private final int status;
    private final String message;

    Failure(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public UseCaseOutput output() {
        return UseCaseOutput.error(status, message);
    }
}
