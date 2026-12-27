package software.ulpgc.chess.application.ports.system;

import java.time.Instant;

public interface Clock {

    Instant now();

}
