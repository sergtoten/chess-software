package software.ulpgc.chess.infrastructure.adapters.serializer;

import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.File;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.ports.serializer.BoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.FenSymbols;

public class FenBoardSerializer implements BoardSerializer {

    @Override
    public String serialize(Board board) {
        StringBuilder fen = new StringBuilder();
        for (int rank = Rank.values().length - 1; rank >= 0; rank--) {
            fen.append(serializeRank(board, rank));
            if (rank > 0 ) fen.append("/");
        }
        return fen.toString();
    }

    private String serializeRank(Board board, int rank) {
        StringBuilder row = new StringBuilder();
        int empty = 0;
        for (int file = 0; file < File.values().length; file++) {
            Piece piece = board.pieces().get(Square.at(file, rank));
            if (piece == null) {
                empty++;
                continue;
            }
            appendEmpty(row, empty);
            empty = 0;
            row.append(pieceFor(piece));
        }
        appendEmpty(row, empty);
        return row.toString();
    }

    private void appendEmpty(StringBuilder row, int empty) {
        if (empty > 0) row.append(empty);
    }

    private char pieceFor(Piece piece) {
        return FenSymbols.PIECE_SYMBOLS.get(piece);
    }

}
