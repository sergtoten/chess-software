package software.ulpgc.chess.infrastructure.adapters.system;

import software.ulpgc.chess.application.ports.system.Clock;

import java.time.Instant;

public class SystemClock implements Clock {
    @Override
    public Instant now() {
        return Instant.now();
    }


}
