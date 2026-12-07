package software.ulpgc.chess.application.model.board;

import java.util.HashMap;
import java.util.Map;

public record Board(Map<Square, Piece> pieces) {
    public static Board initial() {
        return new Board(initialMap());
    }

    public Board move(Square from, Square to) {
        Map<Square, Piece> newPieces = new HashMap<>(this.pieces);
        Piece movingPiece = newPieces.remove(from);
        if (movingPiece.isKing() && Math.abs(from.file().ordinal() - to.file().ordinal()) > 1) {
            moveCastlingRook(newPieces, from, to);
        }
        if (isEnPassantCapture(movingPiece, from, to)) {
            newPieces.remove(new Square(to.file(), from.rank()));   // el peón capturado está al lado, no en el destino
        }
        newPieces.put(to, movingPiece);
        return new Board(Map.copyOf(newPieces));
    }

    public Board promote(Square to, Piece piece) {
        Map<Square, Piece> newPieces = new HashMap<>(this.pieces);
        newPieces.put(to, piece);
        return new Board(Map.copyOf(newPieces));
    }

    /** Un peón que cambia de columna hacia una casilla vacía solo puede estar capturando al paso. */
    private boolean isEnPassantCapture(Piece movingPiece, Square from, Square to) {
        return movingPiece.isPawn() && from.file() != to.file() && pieces.get(to) == null;
    }

    private void moveCastlingRook(Map<Square, Piece> newPieces, Square from, Square to) {
        int rank = from.rank().ordinal();
        if (from.file().ordinal() > to.file().ordinal()) {
            Piece rook = newPieces.remove(Square.at(to.file().ordinal() - 2, rank));
            Square rookTo = Square.at(to.file().ordinal() + 1, rank);
            newPieces.put(rookTo, rook);
        }
        else {
            Piece rook = newPieces.remove(Square.at(to.file().ordinal() + 1, rank));
            Square rookTo = Square.at(to.file().ordinal() - 1, rank);
            newPieces.put(rookTo, rook);
        }
    }

    private static Map<Square, Piece> initialMap() {
        return Map.ofEntries(
                // Piezas blancas (fila 1)
                Map.entry(Square.at("a1"), Piece.WhiteRook),
                Map.entry(Square.at("b1"), Piece.WhiteKnight),
                Map.entry(Square.at("c1"), Piece.WhiteBishop),
                Map.entry(Square.at("d1"), Piece.WhiteQueen),
                Map.entry(Square.at("e1"), Piece.WhiteKing),
                Map.entry(Square.at("f1"), Piece.WhiteBishop),
                Map.entry(Square.at("g1"), Piece.WhiteKnight),
                Map.entry(Square.at("h1"), Piece.WhiteRook),

                // Peones blancos (fila 2)
                Map.entry(Square.at("a2"), Piece.WhitePawn),
                Map.entry(Square.at("b2"), Piece.WhitePawn),
                Map.entry(Square.at("c2"), Piece.WhitePawn),
                Map.entry(Square.at("d2"), Piece.WhitePawn),
                Map.entry(Square.at("e2"), Piece.WhitePawn),
                Map.entry(Square.at("f2"), Piece.WhitePawn),
                Map.entry(Square.at("g2"), Piece.WhitePawn),
                Map.entry(Square.at("h2"), Piece.WhitePawn),

                // Peones negros (fila 7)
                Map.entry(Square.at("a7"), Piece.BlackPawn),
                Map.entry(Square.at("b7"), Piece.BlackPawn),
                Map.entry(Square.at("c7"), Piece.BlackPawn),
                Map.entry(Square.at("d7"), Piece.BlackPawn),
                Map.entry(Square.at("e7"), Piece.BlackPawn),
                Map.entry(Square.at("f7"), Piece.BlackPawn),
                Map.entry(Square.at("g7"), Piece.BlackPawn),
                Map.entry(Square.at("h7"), Piece.BlackPawn),

                // Piezas negras (fila 8)
                Map.entry(Square.at("a8"), Piece.BlackRook),
                Map.entry(Square.at("b8"), Piece.BlackKnight),
                Map.entry(Square.at("c8"), Piece.BlackBishop),
                Map.entry(Square.at("d8"), Piece.BlackQueen),
                Map.entry(Square.at("e8"), Piece.BlackKing),
                Map.entry(Square.at("f8"), Piece.BlackBishop),
                Map.entry(Square.at("g8"), Piece.BlackKnight),
                Map.entry(Square.at("h8"), Piece.BlackRook)
        );
    }

    public Piece pieceAt(Square square) {
        return pieces().get(square);
    }

}
