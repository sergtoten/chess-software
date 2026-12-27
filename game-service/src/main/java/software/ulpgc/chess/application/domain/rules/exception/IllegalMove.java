package software.ulpgc.chess.application.domain.rules.exception;

public final class IllegalMove extends GameRuleViolation {
    public IllegalMove() {
        super("Illegal Move");
    }
}
