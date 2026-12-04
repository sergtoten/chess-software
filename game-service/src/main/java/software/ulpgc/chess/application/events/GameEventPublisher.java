package software.ulpgc.chess.application.events;

import software.ulpgc.chess.application.model.event.GameEvent;
import software.ulpgc.chess.application.ports.events.GameEventListener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class GameEventPublisher {

    private final List<GameEventListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(GameEventListener listener) {
        listeners.add(listener);
    }

    public void publish(GameEvent event) {
        listeners.forEach(listener -> listener.on(event));
    }
}
