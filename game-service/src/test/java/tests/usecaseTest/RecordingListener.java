package tests.usecaseTest;

import software.ulpgc.chess.application.model.event.GameEvent;
import software.ulpgc.chess.application.ports.events.GameEventListener;

import java.util.ArrayList;
import java.util.List;

/** Doble del observador: apunta los eventos que recibe, en orden. */
class RecordingListener implements GameEventListener {
    private final List<GameEvent> events = new ArrayList<>();

    @Override
    public void on(GameEvent event) {
        events.add(event);
    }

    List<GameEvent> events() {
        return List.copyOf(events);
    }
}
