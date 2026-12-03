package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RunRecordTest {

    @Test
    void roundTripsRecordWithNoActions() {
        RunRecord original = new RunRecord(0L, Difficulty.UNDERGRADUATE, "Ada", List.of());

        assertEquals(original, RunRecord.parse(original.toText()));
    }

    @Test
    void parsesCarriageReturnLineEndingsAndPreservesOrderedActions() {
        RunRecord original = new RunRecord(
                -61L, Difficulty.GRADUATE, "Ada Lovelace", List.of("M:NORTH", "S:D", "BUY:2"));
        String text = original.toText().replace("\n", "\r\n");

        assertEquals(original, RunRecord.parse(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "not a run record\nseed=1\ndifficulty=UNDERGRADUATE\nname=Ada\n",
        "HALLS7800-RUN 2\nseed=1\ndifficulty=UNDERGRADUATE\nname=Ada\n",
        "HALLS7800-RUN 1\nseed=not-a-number\ndifficulty=UNDERGRADUATE\nname=Ada\n",
        "HALLS7800-RUN 1\nseed=1\ndifficulty=UNKNOWN\nname=Ada\n",
        "HALLS7800-RUN 1\nseed=1\nname=Ada\ndifficulty=UNDERGRADUATE\n"
    })
    void rejectsMalformedOrUnsupportedRecordText(String text) {
        assertThrows(IllegalArgumentException.class, () -> RunRecord.parse(text));
    }

    @Test
    void unsupportedActionTokenIsRejectedWhenReplayAppliesIt() {
        RunRecord record = RunRecord.parse(
                "HALLS7800-RUN 1\nseed=1\ndifficulty=UNDERGRADUATE\nname=Ada\nNOT_A_COMMAND\n");

        assertThrows(IllegalArgumentException.class, () -> ReplayRunner.replay(record));
    }
}
