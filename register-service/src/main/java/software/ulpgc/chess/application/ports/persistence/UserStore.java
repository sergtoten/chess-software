package software.ulpgc.chess.application.ports.persistence;

import software.ulpgc.chess.application.model.User;

public interface UserStore {

    /**
     * Guarda el usuario y el hash de su contraseña de forma atómica (o los dos, o ninguno).
     *
     * @return {@code false} si ya existe un usuario con ese nombre; {@code true} si se ha guardado.
     */
    boolean save(User user, String passwordHash);
}
