package tests.jsonTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.infrastructure.adapters.serializer.MovesJsonSerializer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MovesJsonSerializerTest {

    private final MovesJsonSerializer serializer = new MovesJsonSerializer();

    @Test
    @DisplayName("Lista vacía: {\"moves\":[]}")
    void emptyList() {
        assertThat(serializer.serialize(List.of())).isEqualTo("{\"moves\":[]}");
    }

    @Test
    @DisplayName("Movimientos en UCI, casilla de origen y luego destino, en el mismo orden")
    void movesInUci() {
        List<Move> moves = List.of(
                new Move(Square.at("e2"), Square.at("e4")),
                new Move(Square.at("g1"), Square.at("f3")));

        assertThat(serializer.serialize(moves)).isEqualTo("{\"moves\":[\"e2e4\",\"g1f3\"]}");
    }
}
