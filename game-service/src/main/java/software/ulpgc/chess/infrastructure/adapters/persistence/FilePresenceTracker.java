package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.model.board.Color;
import software.ulpgc.chess.application.ports.persistence.PresenceTracker;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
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
            AtomicFile.write(toFile(gameId, color), now.toString());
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

    private File toFile(String id, Color color) {
        return new File(this.root, subPath(id, color));
    }

    private String subPath(String id, Color color) {
        return id + "-" + color + ".txt";
    }

}
