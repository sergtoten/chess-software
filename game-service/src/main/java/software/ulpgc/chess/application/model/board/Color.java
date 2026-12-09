package software.ulpgc.chess.application.model.board;

public enum Color {

    White, Black;
    public Color oppositeColor() {
        return this == White ? Black : White;
    }

}
