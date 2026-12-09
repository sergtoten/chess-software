package software.ulpgc.chess.application.model.board;

import java.util.Optional;

public enum File {
    A('a'), B('b'), C('c'),
    D('d'), E('e'), F('f'),
    G('g'), H('h');

    private final char symbol;

    File(char symbol) {
        this.symbol = symbol;
    }

    public char symbol() {
        return this.symbol;
    }

    public Optional<File> shift(int delta) {
        int index = ordinal() + delta;
        return index >= 0 && index < values().length ? Optional.of(values()[index]) : Optional.empty();
    }
}
