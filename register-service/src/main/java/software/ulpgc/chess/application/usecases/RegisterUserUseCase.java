package software.ulpgc.chess.application.usecases;

import software.ulpgc.chess.application.UseCase;
import software.ulpgc.chess.application.model.User;
import software.ulpgc.chess.application.ports.persistence.UserStore;
import software.ulpgc.chess.application.ports.security.PasswordHasher;
import software.ulpgc.chess.application.ports.system.Clock;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;

public class RegisterUserUseCase implements UseCase {

    static final String USERNAME = "username";
    static final String PASSWORD = "password";
    static final int MIN_PASSWORD_LENGTH = 8;
    static final int MAX_PASSWORD_BYTES = 72;
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9_.-]{3,30}");

    private final PasswordHasher passwordHasher;
    private final UserStore userStore;
    private final Clock clock;

    public RegisterUserUseCase(PasswordHasher passwordHasher, UserStore userStore, Clock clock) {
        this.passwordHasher = passwordHasher;
        this.userStore = userStore;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        String username = input.get(USERNAME);
        String password = input.get(PASSWORD);
        if (!isValidUsername(username)) return UseCaseOutput.error(400, "missing or malformed username");
        if (!isValidPassword(password)) return UseCaseOutput.error(400, "password must have 8 to 72 bytes");
        User user = new User(UUID.randomUUID().toString(), username, clock.now());
        if (!userStore.save(user, passwordHasher.hash(password))) return UseCaseOutput.error(409, "username already exists");
        return UseCaseOutput.json(201, "{\"id\":\"" + user.id() + "\"}");
    }

    private static boolean isValidUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username).matches();
    }

    private static boolean isValidPassword(String password) {
        return password != null
                && !password.isBlank()
                && password.length() >= MIN_PASSWORD_LENGTH
                && password.getBytes(StandardCharsets.UTF_8).length <= MAX_PASSWORD_BYTES;
    }
}
