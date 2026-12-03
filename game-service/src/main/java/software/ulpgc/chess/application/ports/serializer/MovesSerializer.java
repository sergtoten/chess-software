package software.ulpgc.chess.application.ports.serializer;

import software.ulpgc.chess.application.model.position.Move;

import java.util.List;

public interface MovesSerializer {

    String serialize(List<Move> moves);
}
