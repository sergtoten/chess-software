package software.ulpgc.chess.infrastructure.adapters.events;

import software.ulpgc.chess.application.model.event.GameEvent;
import software.ulpgc.chess.application.ports.events.GameEventListener;

public class LoggingGameEventListener implements GameEventListener {

    @Override
    public void on(GameEvent event) {
        System.out.println("[event] " + event);
    }
}
