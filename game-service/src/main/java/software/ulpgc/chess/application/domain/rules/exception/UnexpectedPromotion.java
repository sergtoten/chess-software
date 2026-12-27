package software.ulpgc.chess.application.domain.rules.exception;

public final class UnexpectedPromotion extends GameRuleViolation {

    public UnexpectedPromotion() {
        super("Promotion within a movement that does not promote");
    }
}
