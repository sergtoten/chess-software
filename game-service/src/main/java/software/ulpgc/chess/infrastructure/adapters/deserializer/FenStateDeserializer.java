package software.ulpgc.chess.infrastructure.adapters.deserializer;

import software.ulpgc.chess.application.model.position.CastlingRight;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.State;
import software.ulpgc.chess.application.ports.deserializer.StateDeserializer;
import software.ulpgc.chess.infrastructure.adapters.FenSymbols;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class FenStateDeserializer implements StateDeserializer {

    @Override
    public State deserialize(String value) {
        return deserialize(value.trim().split("\\s+"));
    }

    private State deserialize(String[] split) {
        return new State(colorTurn(split[1].charAt(0)), castlingRight(split[2]),
                onPassant(split[3]), halfMove(split[4]), fullmove(split[5]));
    }

    private int fullmove(String number) {
        return Integer.parseInt(number);
    }

    private int halfMove(String number) {
        return Integer.parseInt(number);
    }

    private Optional<Square> onPassant(String square) {
        return square.equals("-") ? Optional.empty() : Optional.of(Square.at(square));
    }

    private Set<CastlingRight> castlingRight(String castlings) {
        if (castlings.equals("-")) return Set.of();
        return castlings.chars()
                .mapToObj(c -> castlingRight((char) c))
                .collect(Collectors.toSet());
    }

    private CastlingRight castlingRight(char c) {
        return FenSymbols.CASTLING_BY_SYMBOL.get(c);
    }

    private Color colorTurn(char turn) {
        return FenSymbols.TURN_BY_SYMBOL.get(turn);
    }
}
