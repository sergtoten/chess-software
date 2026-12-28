package tests.persistenceTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileRoomIndex;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FileRoomIndexTest {

    @TempDir
    Path root;

    private FileRoomIndex index;

    @BeforeEach
    void setUp() {
        index = new FileRoomIndex(root.resolve("rooms").toFile());
    }

    @Test
    @DisplayName("El código de una sala guardada devuelve el id de su partida")
    void savedRoomIsFound() {
        index.saveRoom("ABC234", "g1");

        assertThat(index.findGameId("ABC234")).contains("g1");
    }

    @Test
    @DisplayName("Un código que no existe devuelve vacío")
    void unknownRoomIsEmpty() {
        assertThat(index.findGameId("ABC234")).isEmpty();
    }
}
