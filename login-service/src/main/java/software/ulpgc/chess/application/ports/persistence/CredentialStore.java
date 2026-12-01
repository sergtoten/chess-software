package software.ulpgc.chess.application.ports.persistence;

import software.ulpgc.chess.application.model.StoredCredentials;

import java.util.Optional;

public interface CredentialStore {

    Optional<StoredCredentials> findByUsername(String username);

}
