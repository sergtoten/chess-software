package software.ulpgc.chess.application.model;

/** Cómo le fue la partida a un jugador concreto (el resultado visto desde su color). */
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
