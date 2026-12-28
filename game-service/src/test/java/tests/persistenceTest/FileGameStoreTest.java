package tests.persistenceTest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileGameStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class FileGameStoreTest {

    private static final String ID = "6f1c0a52-0000-4000-8000-000000000001";

    @TempDir
    Path root;

    private FileGameStore store;

    @BeforeEach
    void setUp() {
        store = new FileGameStore(root.toFile());
    }

    private List<String> savedFiles() throws IOException {
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile).map(path -> path.getFileName().toString()).toList();
        }
    }

    @Test
    @DisplayName("Una partida guardada se lee igual, con tildes y eñes")
    void savedGameIsReadBack() {
        store.save(ID, "{\"name\":\"Íñigo Núñez\"}");

        assertThat(store.load(ID)).contains("{\"name\":\"Íñigo Núñez\"}");
    }

    @Test
    @DisplayName("Guardar dos veces deja la última versión y ningún fichero temporal")
    void savingAgainReplacesTheGame() throws IOException {
        store.save(ID, "primera versión, más larga");
        store.save(ID, "segunda");

        assertThat(store.load(ID)).contains("segunda");
        assertThat(savedFiles()).containsExactly(ID + ".json");
    }

    @Test
    @DisplayName("Una partida que no existe devuelve vacío")
    void missingGameIsEmpty() {
        assertThat(store.load(ID)).isEmpty();
    }
}
