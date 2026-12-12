package software.ulpgc.chess.application.model;

public enum Outcome {
    Win, Loss, Draw;

    public static Outcome of(GameResult result, Color color) {
        return switch (result) {
            case Draw -> Draw;
            case WhiteWins -> color == Color.White ? Win : Loss;
            case BlackWins -> color == Color.Black ? Win : Loss;
        };
    }
}
