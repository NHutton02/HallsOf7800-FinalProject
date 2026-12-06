package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.WaitCommand;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SaveStoreTest {

    @TempDir
    private Path temporaryDirectory;

    @Test
    void missingRunIsEmptyAndDeletingItIsIdempotent() {
        SaveStore store = new SaveStore(temporaryDirectory.resolve("saves"));

        assertFalse(store.hasSavedRun());
        assertTrue(store.loadRun().isEmpty());
        store.deleteRun();
        store.deleteRun();
        assertFalse(store.hasSavedRun());
    }

    @Test
    void savesCurrentAndLastRunsAndReplacesCurrentRun() {
        SaveStore store = new SaveStore(temporaryDirectory.resolve("nested").resolve("saves"));
        RunRecord first = record(61L, "W");
        RunRecord replacement = record(7800L, "M:NORTH", "S:D");

        store.saveRun(first);
        store.saveLastRun(first);
        assertTrue(store.hasSavedRun());
        assertEquals(first, store.loadRun().orElseThrow());
        assertEquals(first, store.loadLastRun().orElseThrow());

        store.saveRun(replacement);
        assertEquals(replacement, store.loadRun().orElseThrow());
        assertEquals(first, store.loadLastRun().orElseThrow());

        store.deleteRun();
        assertFalse(store.hasSavedRun());
        assertTrue(store.loadRun().isEmpty());
    }

    @Test
    void malformedSavedRunIsReportedRatherThanTreatedAsMissing() throws Exception {
        SaveStore store = new SaveStore(temporaryDirectory.resolve("saves"));
        Files.createDirectories(store.directory());
        Files.writeString(store.directory().resolve(SaveStore.CURRENT_RUN), "");

        assertThrows(IllegalArgumentException.class, store::loadRun);
    }

    @Test
    void writeFailureIsReportedAsUncheckedIoException() throws Exception {
        Path notDirectory = temporaryDirectory.resolve("not-a-directory");
        Files.writeString(notDirectory, "file");
        SaveStore store = new SaveStore(notDirectory);

        assertThrows(UncheckedIOException.class, () -> store.saveRun(record(1L, "W")));
    }

    @Test
    void lifetimeStatsAggregateAndPersistMultipleFinishedRuns() {
        SaveStore store = new SaveStore(temporaryDirectory.resolve("saves"));
        FixedFloorSource floors = new FixedFloorSource().add("Room", "#####", "#@..#", "#####");
        GameSession first = new GameSession(11L, floors, "Ada");
        first.submit(new WaitCommand());
        first.stats().recordKill(MonsterType.GIANT_RAT);
        first.stats().addGoldCollected(5);
        first.playerKilled("the first test cause");

        LifetimeStats totals = new LifetimeStats();
        totals.record(first, 100);
        store.saveLifetimeStats(totals);

        GameSession second = new GameSession(12L, floors, "Lin", Difficulty.FRESHMAN);
        second.submit(new WaitCommand());
        second.submit(new WaitCommand());
        second.stats().recordKill(MonsterType.GIANT_RAT);
        second.stats().addGoldCollected(7);
        second.playerKilled("the second test cause");

        totals = store.loadLifetimeStats();
        totals.record(second, 250);
        store.saveLifetimeStats(totals);
        LifetimeStats restored = store.loadLifetimeStats();

        assertEquals(2, restored.runs());
        assertEquals(2, restored.deaths());
        assertEquals(3, restored.totalTurns());
        assertEquals(2, restored.totalKills());
        assertEquals(12, restored.goldCollected());
        assertEquals(250, restored.bestScore());
        assertEquals(Map.of("the first test cause", 1, "the second test cause", 1),
                restored.causesOfDeath());
        assertEquals(Map.of(Difficulty.UNDERGRADUATE, 1, Difficulty.FRESHMAN, 1),
                restored.runsByDifficulty());
    }

    private static RunRecord record(long seed, String... actions) {
        return new RunRecord(seed, Difficulty.UNDERGRADUATE, "Ada", List.of(actions));
    }
}
