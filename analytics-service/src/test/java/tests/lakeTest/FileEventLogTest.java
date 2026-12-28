package tests.lakeTest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.application.model.Color;
import software.ulpgc.chess.application.model.GameResult;
import software.ulpgc.chess.application.model.event.GameCreated;
import software.ulpgc.chess.application.model.event.GameFinished;
import software.ulpgc.chess.application.model.event.LakeEvent;
import software.ulpgc.chess.application.model.event.MoveMade;
import software.ulpgc.chess.application.model.event.PlayerJoined;
import software.ulpgc.chess.infrastructure.adapters.lake.FileEventLog;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class FileEventLogTest {

    @TempDir
    File root;

    private void write(String fileName, String... lines) throws IOException {
        Files.writeString(new File(root, fileName).toPath(), String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
    }

    private static String createdLine(String eventId, String gameId) {
        return "{\"eventId\":\"" + eventId + "\",\"type\":\"GameCreated\",\"occurredAt\":\"2026-12-07T10:00:00Z\","
                + "\"gameId\":\"" + gameId + "\",\"data\":{\"playerId\":\"ana\",\"color\":\"White\",\"roomCode\":\"ABCDEF\"}}";
    }

    private static String moveLine(String eventId, String gameId) {
        return "{\"eventId\":\"" + eventId + "\",\"type\":\"MoveMade\",\"occurredAt\":\"2026-12-07T10:00:01Z\","
                + "\"gameId\":\"" + gameId + "\",\"data\":{\"playerId\":\"ana\",\"color\":\"White\",\"move\":\"e2e4\",\"status\":\"Ongoing\"}}";
    }

    private List<String> eventIds() {
        return new FileEventLog(root).readAll().stream().map(LakeEvent::eventId).toList();
    }

    @Test
    public void readsFilesByDateAndLinesInOrder() throws IOException {
        write("2026-12-08.jsonl", createdLine("e3", "g2"));
        write("2026-12-07.jsonl", createdLine("e1", "g1"), moveLine("e2", "g1"));

        assertThat(eventIds()).containsExactly("e1", "e2", "e3");
    }

    @Test
    public void aMissingFolderIsAnEmptyLake() {
        assertThat(new FileEventLog(new File(root, "does-not-exist")).readAll()).isEmpty();
    }

    @Test
    public void aBrokenLineIsSkippedAndTheRestIsRead() throws IOException {
        write("2026-12-07.jsonl",
                createdLine("e1", "g1"),
                "{\"eventId\":\"e2\",\"type\":\"MoveMa",
                "",
                moveLine("e3", "g1"));

        assertThat(eventIds()).containsExactly("e1", "e3");
    }

    @Test
    public void aMalformedDateIsSkippedAndTheRestIsRead() throws IOException {
        write("2026-12-07.jsonl",
                createdLine("e1", "g1").replace("2026-12-07T10:00:00Z", "yesterday"),
                moveLine("e2", "g1"));

        assertThat(eventIds()).containsExactly("e2");
    }

    @Test
    public void anUnknownEventTypeIsSkipped() throws IOException {
        write("2026-12-07.jsonl",
                createdLine("e1", "g1"),
                "{\"eventId\":\"e2\",\"type\":\"ChatSent\",\"occurredAt\":\"2026-12-07T10:00:00Z\",\"gameId\":\"g1\",\"data\":{}}");

        assertThat(eventIds()).containsExactly("e1");
    }

    @Test
    public void understandsTheLinesWrittenByGameService() throws IOException {
        write("2026-12-07.jsonl",
                "{\"eventId\":\"7e947ee6-b6f3-45b7-ace8-555bfc84aad1\",\"type\":\"GameCreated\",\"occurredAt\":\"2026-12-07T21:39:02.461962188Z\",\"gameId\":\"bcc5787b-4471-446a-a507-7f30f63bd135\",\"data\":{\"playerId\":\"7b9d54dd-45c5-4fad-b54b-3c9a635a617a\",\"color\":\"White\",\"roomCode\":\"B8AXMD\"}}",
                "{\"eventId\":\"a1f0c2d3-0000-4000-8000-000000000001\",\"type\":\"PlayerJoined\",\"occurredAt\":\"2026-12-07T21:39:10Z\",\"gameId\":\"bcc5787b-4471-446a-a507-7f30f63bd135\",\"data\":{\"playerId\":\"90dbf9f9-1840-4c71-8891-f4ea71c07752\",\"color\":\"Black\"}}",
                "{\"eventId\":\"293940cf-3a31-4f34-95ae-ce70e9820d90\",\"type\":\"MoveMade\",\"occurredAt\":\"2026-12-07T21:37:31.603505309Z\",\"gameId\":\"ac3bd0a4-2e66-4e04-b172-57290b614bfd\",\"data\":{\"playerId\":\"90dbf9f9-1840-4c71-8891-f4ea71c07752\",\"color\":\"Black\",\"move\":\"d8h4\",\"status\":\"Checkmate\"}}",
                "{\"eventId\":\"44525559-ecd4-42aa-90d5-6f773dd56f16\",\"type\":\"GameFinished\",\"occurredAt\":\"2026-12-07T21:37:31.603505309Z\",\"gameId\":\"ac3bd0a4-2e66-4e04-b172-57290b614bfd\",\"data\":{\"result\":\"BlackWins\",\"reason\":\"Checkmate\"}}");

        List<LakeEvent> events = new FileEventLog(root).readAll();

        assertThat(events).hasSize(4);
        GameCreated created = (GameCreated) events.get(0);
        assertThat(created.gameId()).isEqualTo("bcc5787b-4471-446a-a507-7f30f63bd135");
        assertThat(created.playerId()).isEqualTo("7b9d54dd-45c5-4fad-b54b-3c9a635a617a");
        assertThat(created.color()).isEqualTo(Color.White);
        assertThat(created.occurredAt()).isEqualTo(Instant.parse("2026-12-07T21:39:02.461962188Z"));
        PlayerJoined joined = (PlayerJoined) events.get(1);
        assertThat(joined.color()).isEqualTo(Color.Black);
        MoveMade move = (MoveMade) events.get(2);
        assertThat(move.move()).isEqualTo("d8h4");
        assertThat(move.status()).isEqualTo("Checkmate");
        GameFinished finished = (GameFinished) events.get(3);
        assertThat(finished.result()).isEqualTo(GameResult.BlackWins);
        assertThat(finished.reason()).isEqualTo("Checkmate");
    }
}
