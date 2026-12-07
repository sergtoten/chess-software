package tests.serviceTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.domain.IllegalMoveException;
import software.ulpgc.chess.application.domain.service.CastlingMoveGenerator;
import software.ulpgc.chess.application.domain.service.EnPassantMoveGenerator;
import software.ulpgc.chess.application.domain.service.GameRules;
import software.ulpgc.chess.application.domain.service.MoveApplier;
import software.ulpgc.chess.application.domain.service.MoveGenerate;
import software.ulpgc.chess.application.domain.service.PawnMoveGenerate;
import software.ulpgc.chess.application.model.board.Square;
import software.ulpgc.chess.application.model.position.Move;
import software.ulpgc.chess.application.model.position.Position;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenBoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenPositionDeserializer;
import software.ulpgc.chess.infrastructure.adapters.deserializer.FenStateDeserializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenBoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenPositionSerializer;
import software.ulpgc.chess.infrastructure.adapters.serializer.FenStateSerializer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Comer al paso: la casilla en el State, la captura legal solo justo después y el peón capturado fuera del tablero. */
class EnPassantTest {

    /** Blancas con peón en e5; negras acaban de jugar f7f5 (casilla al paso f6). */
    private static final String WHITE_CAN_CAPTURE = "rnbqkbnr/ppp1p1pp/8/3pPp2/8/8/PPPP1PPP/RNBQKBNR w KQkq f6 0 3";

    private final GameRules rules = new GameRules(
            new MoveGenerate(new PawnMoveGenerate()), new CastlingMoveGenerator(), new EnPassantMoveGenerator());
    private final MoveApplier applier = new MoveApplier(rules);
    private final FenPositionDeserializer deserializer =
            new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer());
    private final FenPositionSerializer serializer =
            new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer());

    private static Move move(String from, String to) {
        return new Move(Square.at(from), Square.at(to));
    }

    private Position play(String fen, String... moves) {
        Position position = deserializer.deserialize(fen);
        for (String uci : moves) position = applier.applyMove(position, move(uci.substring(0, 2), uci.substring(2, 4)));
        return position;
    }

    private List<Move> legalMoves(String fen) {
        Position position = deserializer.deserialize(fen);
        return rules.legalMoves(position.board(), position.turn(), position.state());
    }

    @Test
    @DisplayName("Un peón que avanza dos casillas deja en el State la casilla que salta")
    void doublePushStoresTheSkippedSquare() {
        Position afterBlack = play("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1", "d7d5");

        assertThat(afterBlack.state().onPassant()).contains(Square.at("d6"));
    }

    @Test
    @DisplayName("Cualquier otra jugada borra la casilla al paso")
    void anyOtherMoveClearsIt() {
        Position position = play("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1", "g8f6");

        assertThat(position.state().onPassant()).isEmpty();
    }

    @Test
    @DisplayName("Justo después, el peón de al lado puede comer al paso (y solo hacia esa casilla)")
    void captureIsLegalRightAfter() {
        assertThat(legalMoves(WHITE_CAN_CAPTURE)).contains(move("e5", "f6")).doesNotContain(move("e5", "d6"));
    }

    @Test
    @DisplayName("Blancas comen al paso: el peón negro de f5 desaparece")
    void whiteCaptureRemovesTheBlackPawn() {
        assertThat(serializer.serialize(play(WHITE_CAN_CAPTURE, "e5f6")))
                .isEqualTo("rnbqkbnr/ppp1p1pp/5P2/3p4/8/8/PPPP1PPP/RNBQKBNR b KQkq - 0 3");
    }

    @Test
    @DisplayName("Negras comen al paso: el peón blanco de e4 desaparece")
    void blackCaptureRemovesTheWhitePawn() {
        assertThat(serializer.serialize(play("rnbqkbnr/ppp1pppp/8/8/3pP3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 2", "d4e3")))
                .isEqualTo("rnbqkbnr/ppp1pppp/8/8/8/4p3/PPPP1PPP/RNBQKBNR w KQkq - 0 3");
    }

    @Test
    @DisplayName("Una jugada más tarde ya no se puede comer al paso")
    void captureIsNotLegalOneMoveLater() {
        Position later = play(WHITE_CAN_CAPTURE, "g1f3", "b8c6");

        assertThatThrownBy(() -> applier.applyMove(later, move("e5", "f6"))).isInstanceOf(IllegalMoveException.class);
    }

    @Test
    @DisplayName("No se puede comer al paso si, al quitar los dos peones de la fila, el rey queda en jaque")
    void captureThatExposesTheKingIsIllegal() {
        // Rey blanco en a5, torre negra en h5: entre ellos solo están los peones d5 y e5.
        assertThat(legalMoves("8/8/8/K2pP2r/8/8/8/4k3 w - d6 0 1")).doesNotContain(move("e5", "d6"));
    }
}
