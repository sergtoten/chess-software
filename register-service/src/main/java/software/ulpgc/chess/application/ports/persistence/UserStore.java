package software.ulpgc.chess.application.ports.persistence;

import software.ulpgc.chess.application.model.User;

public interface UserStore {

    boolean save(User user, String passwordHash);
}
