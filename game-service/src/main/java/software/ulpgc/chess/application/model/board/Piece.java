package software.ulpgc.chess.application.model.board;

public enum Piece {
    WhitePawn, WhiteRook, WhiteKnight, WhiteBishop, WhiteKing, WhiteQueen,
    BlackPawn, BlackRook, BlackKnight, BlackBishop, BlackKing, BlackQueen;

    public Color color() {
        return name().startsWith("White") ? Color.White : Color.Black;
    }

    public boolean isRook() {
        return name().endsWith("Rook");
    }

    public boolean isPawn() {
        return name().endsWith("Pawn");
    }

    public boolean isKnight() {
        return name().endsWith("Knight");
    }

    public boolean isBishop() {
        return name().endsWith("Bishop");
    }

    public boolean isQueen() {
        return name().endsWith("Queen");
    }

    public boolean isKing() {
        return name().endsWith("King");
    }

}
