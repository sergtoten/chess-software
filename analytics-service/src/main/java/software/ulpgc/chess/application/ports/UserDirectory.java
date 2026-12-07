package software.ulpgc.chess.application.ports;

import java.util.Optional;

/** Puerto de salida: nombre visible de un usuario (el lago solo guarda ids, sin datos personales). */
public interface UserDirectory {
    Optional<String> usernameOf(String userId);
}
