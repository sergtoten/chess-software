package software.ulpgc.chess.application.events;

import software.ulpgc.chess.application.model.event.GameEvent;
import software.ulpgc.chess.application.ports.events.GameEventListener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Sujeto del patrón Observer: los casos de uso le pasan cada evento y él avisa a todos los listeners suscritos.
 * Los casos de uso no saben quién escucha; para añadir un oyente nuevo basta con suscribirlo en Main.
 */
public class GameEventPublisher {

    private final List<GameEventListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(GameEventListener listener) {
        listeners.add(listener);
    }

    public void publish(GameEvent event) {
        listeners.forEach(listener -> listener.on(event));
    }
}
