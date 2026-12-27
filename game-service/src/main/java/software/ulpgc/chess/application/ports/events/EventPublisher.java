package software.ulpgc.chess.application.ports.events;

import software.ulpgc.chess.application.model.event.GameEvent;

public interface EventPublisher {
    void publish(GameEvent event);
}
