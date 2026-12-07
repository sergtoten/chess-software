package software.ulpgc.chess.infrastructure.adapters.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.application.model.event.GameEvent;
import software.ulpgc.chess.application.ports.events.GameEventListener;

public class LoggingGameEventListener implements GameEventListener {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingGameEventListener.class);

    @Override
    public void on(GameEvent event) {
        LOG.info("[event] {}", event);
    }
}
