package software.ulpgc.chess.infrastructure.adapters.serializer;

import com.google.gson.Gson;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.ports.serializer.MovesSerializer;

import java.util.List;
import java.util.Map;

public class MovesJsonSerializer implements MovesSerializer {

    private final Gson gson = new Gson();

    @Override
    public String serialize(List<Move> moves) {
        return gson.toJson(Map.of("moves", movesToText(moves)));
    }

    private List<String> movesToText(List<Move> moves) {
        return moves.stream().map(this::moveToText).toList();
    }

    private String moveToText(Move move) {
        return square(move.from()) + square(move.to());
    }

    private String square(Square square) {
        return "" + square.file().symbol() + square.rank().symbol();
    }
}
