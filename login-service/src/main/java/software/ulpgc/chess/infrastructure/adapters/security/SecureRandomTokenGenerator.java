package software.ulpgc.chess.infrastructure.adapters.security;

import software.ulpgc.chess.application.ports.security.TokenGenerator;

import java.security.SecureRandom;
import java.util.HexFormat;

public class SecureRandomTokenGenerator implements TokenGenerator {
    private static final int BYTES = 32;
    private static final SecureRandom random = new SecureRandom();

    @Override
    public String generate() {
        byte[] bytes = new byte[BYTES];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}