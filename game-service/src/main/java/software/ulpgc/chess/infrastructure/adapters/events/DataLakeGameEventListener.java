package software.ulpgc.chess.infrastructure.adapters.events;

import com.google.gson.Gson;
import software.ulpgc.chess.application.model.event.*;
import software.ulpgc.chess.application.ports.events.GameEventListener;
import software.ulpgc.chess.infrastructure.adapters.dto.EventJson;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.infrastructure.adapters.serializer.UciMoves;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

public class DataLakeGameEventListener implements GameEventListener {
    private static final Logger LOG = LoggerFactory.getLogger(DataLakeGameEventListener.class);

    private final File root;
    private final Gson gson = new Gson();

    public DataLakeGameEventListener(File root) {
        this.root = root;
    }

    @Override
    public synchronized void on(GameEvent event) {
        String line = gson.toJson(toJson(event));
        try { append(fileFor(event), line); }
        catch (IOException e) { LOG.error("Cannot write to datalake: {}", line, e); }
    }

    private EventJson toJson(GameEvent event) {
        String id = UUID.randomUUID().toString();
        String at = event.occurredAt().toString();
        String game = event.gameId();
        return switch (event) {
            case GameCreated e -> new EventJson(id, "GameCreated", at, game,
                    e.creatorId(), e.creatorColor().name(), e.roomCode(),
                    null, null, null, null);
            case PlayerJoined e -> new EventJson(id, "PlayerJoined", at, game, e.playerId(), e.color().name(),
                    null, null, null, null, null);
            case MoveMade e     -> new EventJson(id, "MoveMade", at, game, e.playerId(), e.color().name(),
                    null, UciMoves.toText(e.move()), e.status().name(), null, null);
            case GameFinished e -> new EventJson(id, "GameFinished", at, game, null,
                    null, null, null, null, e.result().name(), e.reason().name());
        };
    }

    private File fileFor(GameEvent event) {
        LocalDate day = LocalDate.ofInstant(event.occurredAt(), ZoneOffset.UTC);
        return new File(root, day + ".jsonl");
    }

    private void append(File file, String line) throws IOException {
        Files.createDirectories(root.toPath());
        Files.writeString(file.toPath(), line + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
