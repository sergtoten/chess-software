package software.ulpgc.chess.infrastructure.adapters.events;

import software.ulpgc.chess.application.model.event.GameEvent;
import software.ulpgc.chess.application.ports.events.EventListener;
import software.ulpgc.chess.application.ports.events.EventPublisher;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class GameEventPublisher implements EventPublisher {

    private final List<EventListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(EventListener listener) {
        listeners.add(listener);
    }

    @Override
    public void publish(GameEvent event) {
        listeners.forEach(listener -> listener.on(event));
    }
}
