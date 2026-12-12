package software.ulpgc.chess.application.ports;

import java.util.Optional;

public interface UserDirectory {
    Optional<String> usernameOf(String userId);
}
