package software.ulpgc.chess.application.ports.events;

import software.ulpgc.chess.application.model.event.GameEvent;

public interface GameEventListener {
    void on(GameEvent event);
}
