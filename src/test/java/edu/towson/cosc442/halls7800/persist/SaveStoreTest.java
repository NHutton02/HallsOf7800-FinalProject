package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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

    private static RunRecord record(long seed, String... actions) {
        return new RunRecord(seed, Difficulty.UNDERGRADUATE, "Ada", List.of(actions));
    }
}
