package software.ulpgc.chess.infrastructure.adapters.deserializer;

import software.ulpgc.chess.application.model.position.CastlingRight;
import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.State;
import software.ulpgc.chess.application.ports.deserializer.StateDeserializer;
import software.ulpgc.chess.infrastructure.adapters.FenSymbols;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class FenStateDeserializer implements StateDeserializer {

    @Override
    public State deserialize(String value) {
        return deserialize(value.trim().split("\\s+"));
    }

    private State deserialize(String[] split) {
        return new State(colorTurn(split[1].charAt(0)), castlingRight(split[2]), onPassant(split[3]), halfMove(split[4]), fullmove(split[5]));
    }

    private int fullmove(String s) {
        return Integer.parseInt(s);
    }

    private int halfMove(String s) {
        return Integer.parseInt(s);
    }

    private Optional<Square> onPassant(String s) {
        return s.equals("-") ? Optional.empty() : Optional.of(Square.at(s));
    }

    private Set<CastlingRight> castlingRight(String s) {
        Set<CastlingRight> result = new HashSet<>();
        if (s.equals("-")) return result;
        for (char c : s.toCharArray())
            result.add(castlingRight(c));
        return result;
    }

    private CastlingRight castlingRight(char c) {
        return FenSymbols.CASTLING_BY_SYMBOL.get(c);
    }

    private Color colorTurn(char turn) {
        return FenSymbols.TURN_BY_SYMBOL.get(turn);
    }
}
