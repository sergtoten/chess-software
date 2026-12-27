package software.ulpgc.chess.application.domain.rules.exception;

public sealed class GameRuleViolation extends RuntimeException permits
        InvalidPromotion, UnexpectedPromotion, IllegalMove
{
    public GameRuleViolation(String message) {
        super(message);
    }
}