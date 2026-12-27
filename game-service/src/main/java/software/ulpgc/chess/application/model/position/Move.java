package software.ulpgc.chess.application.model.position;

import software.ulpgc.chess.application.model.board.File;
import software.ulpgc.chess.application.model.board.Rank;
import software.ulpgc.chess.application.model.board.Square;

public record Move(Square from, Square to) {
    public File fromFile() {
        return from.file();
    }

    public Rank fromRank() {
        return from.rank();
    }

    public File toFile() {
        return to.file();
    }

    public Rank toRank() {
        return to.rank();
    }

}
