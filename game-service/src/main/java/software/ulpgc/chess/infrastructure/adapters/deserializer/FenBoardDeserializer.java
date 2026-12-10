package software.ulpgc.chess.infrastructure.adapters.deserializer;

import software.ulpgc.chess.application.model.board.Board;
import software.ulpgc.chess.application.model.board.Piece;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.ports.deserializer.BoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.FenSymbols;

import java.util.HashMap;
import java.util.Map;

public class FenBoardDeserializer implements BoardDeserializer {

    @Override
    public Board deserialize(String value) {
        return deserialize(value.trim().split("\\s+"));
    }

    private Board deserialize(String[] value) {
        return new Board(piecesIn(value[0].split("/")));
    }

    private Map<Square, Piece> piecesIn(String[] ranks) {
        Map<Square, Piece> map = new HashMap<>();
        int rank = Rank.values().length - 1;
        for (String row : ranks)
            map.putAll(piecesInRank(rank--, row));
        return Map.copyOf(map);
    }

    private Map<Square, Piece> piecesInRank(int rank, String row) {
        Map<Square, Piece> map = new HashMap<>();
        int file = 0;
        for (char c : row.toCharArray()) {
            if (c >= '1' && c <= '8')
                file += c - '0';
            else
                map.put(Square.at(file++, rank), pieceFor(c));
        }
        return map;
    }

    private Piece pieceFor(char c) {
        return FenSymbols.PIECE_BY_SYMBOL.get(c);
    }
}