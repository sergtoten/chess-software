package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.application.ports.persistence.RoomIndex;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.util.Optional;

public class FileRoomIndex implements RoomIndex {

    private final File root;

    public FileRoomIndex(File root) {
        this.root = root;
    }

    @Override
    public void saveRoom(String roomCode, String id) {
        try {
            AtomicFile.write(toFile(roomCode), id);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<String> findGameId(String roomCode) {
        try {
            return Optional.of(Files.readString(toFile(roomCode).toPath()));
        }catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private File toFile(String id) {
        return new File(this.root, id + ".txt");
    }

}
