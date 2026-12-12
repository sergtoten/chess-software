package tests.usecaseTest;

import software.ulpgc.chess.application.ports.security.PasswordVerifier;

import java.util.ArrayList;
import java.util.List;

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
