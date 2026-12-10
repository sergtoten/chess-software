package software.ulpgc.chess.application.ports.persistence;

import java.util.Optional;

public interface GameStore {
    Optional<String> load(String id);
    void save(String id, String game);
}
