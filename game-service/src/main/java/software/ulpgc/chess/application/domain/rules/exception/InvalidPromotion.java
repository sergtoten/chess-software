package software.ulpgc.chess.application.domain.rules.exception;

public final class InvalidPromotion extends GameRuleViolation {

    public InvalidPromotion() {
        super("Invalid promotion");
    }
}
