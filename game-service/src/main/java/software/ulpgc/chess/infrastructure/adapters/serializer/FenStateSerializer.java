package software.ulpgc.chess.infrastructure.adapters.serializer;

import software.ulpgc.chess.application.model.position.CastlingRight;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.State;
import software.ulpgc.chess.application.ports.serializer.StateSerializer;
import software.ulpgc.chess.infrastructure.adapters.FenSymbols;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class FenStateSerializer implements StateSerializer {

    @Override
    public String serialize(State state) {
        return fields(state.turn(), state.castlings(), state.onPassant(), state.halfMoveClock(), state.fullMoveNumber());
    }

    private String fields(Color turn, Set<CastlingRight> castlings, Optional<Square> onPassant, int halfmove, int fullmove) {
        return colorTurn(turn) + " " + castlingRight(castlings) + " " + passant(onPassant) + " " + half(halfmove) + " " + full(fullmove);
    }

    private String full(int fullmove) {
        return Integer.toString(fullmove);
    }

    private String half(int halfmove) {
        return Integer.toString(halfmove);
    }

    private String passant(Optional<Square> onPassant) {
        return onPassant.stream().map(Square::name).findFirst().orElse("-");
    }

    private String castlingRight(Set<CastlingRight> castlings) {
        if (castlings.isEmpty()) return "-";
        return Arrays.stream(CastlingRight.values())
                .filter(castlings::contains)
                .map(FenSymbols.CASTLING_SYMBOLS::get)
                .map(String::valueOf)
                .collect(Collectors.joining());
    }
    private String colorTurn(Color turn) {
        return FenSymbols.TURN_SYMBOLS.get(turn).toString();
    }
}
