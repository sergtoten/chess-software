package tests.usecaseTest;

import software.ulpgc.chess.application.ports.security.PasswordVerifier;

import java.util.ArrayList;
import java.util.List;

// Doble de BCryptPasswordVerifier: el "hash" de una contraseña es "hashed:" + contraseña.
// Apunta con qué hash se le llamó, para comprobar que se verifica aunque el usuario no exista.
class CountingPasswordVerifier implements PasswordVerifier {
    private final List<String> verifiedHashes = new ArrayList<>();

    static String hashOf(String password) {
        return "hashed:" + password;
    }

    @Override
    public boolean matches(String password, String hash) {
        verifiedHashes.add(hash);
        return hash.equals(hashOf(password));
    }

    List<String> verifiedHashes() {
        return verifiedHashes;
    }
}
