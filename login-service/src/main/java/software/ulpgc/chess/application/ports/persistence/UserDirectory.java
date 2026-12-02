package software.ulpgc.chess.application.ports.persistence;

import java.util.Optional;

public interface UserDirectory {
    Optional<String> usernameOf(String userId);
}
