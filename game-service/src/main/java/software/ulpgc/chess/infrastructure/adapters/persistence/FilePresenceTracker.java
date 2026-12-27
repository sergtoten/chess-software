package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.ports.persistence.PresenceTracker;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Optional;

public class FilePresenceTracker implements PresenceTracker {
    private final File root;

    public FilePresenceTracker(File root) {
        this.root = root;
    }

    @Override
    public void touch(String gameId, Color color, Instant now) {
        try {
            savePresence(gameId, color, now);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<Instant> lastSeen(String gameId, Color color) {
        try {
            String content = Files.readString(toFile(gameId, color).toPath());
            return Optional.of(Instant.parse(content));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void savePresence(String gameId, Color color, Instant now) throws IOException {
        File file = toFile(gameId, color);
        Path folder = Files.createDirectories(file.getParentFile().toPath());
        Path tmp = Files.createTempFile(folder, "presence", ".tmp");
        Files.writeString(tmp, now.toString(), StandardCharsets.UTF_8);
        Files.move(tmp, file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private File toFile(String id, Color color) {
        return new File(this.root, subPath(id, color));
    }

    private String subPath(String id, Color color) {
        return id + "-" + color + ".txt";
    }

}
