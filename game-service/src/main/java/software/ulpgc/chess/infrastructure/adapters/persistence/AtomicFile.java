package software.ulpgc.chess.infrastructure.adapters.persistence;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class AtomicFile {

    private AtomicFile() {
    }

    static void write(File file, String content) throws IOException {
        Path folder = Files.createDirectories(file.getParentFile().toPath());
        Path tmp = Files.createTempFile(folder, file.getName(), ".tmp");
        Files.writeString(tmp, content);
        Files.move(tmp, file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
