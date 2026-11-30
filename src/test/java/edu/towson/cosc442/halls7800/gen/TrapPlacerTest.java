package edu.towson.cosc442.halls7800.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.FloorContents;
import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Trap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TrapPlacerTest {

    @ParameterizedTest
    @CsvSource({"4, 3", "3, 6"})
    void reportedBossFloorSeedsDoNotPlaceTrapdoors(long runSeed, int depth) {
        FloorContents contents = populate(runSeed, depth);
        List<Position> trapdoorPositions = trapdoorPositions(contents);

        assertTrue(trapdoorPositions.isEmpty(),
                "trapdoors must not appear on boss floor depth " + depth
                        + " for run seed " + runSeed + ": " + trapdoorPositions);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 5, 6, 8, 9})
    void trapdoorWeightsPreserveBossAndSanctumRestrictions(int depth) {
        assertEquals(0, TrapPlacer.tableFor(depth).weightOf(Trap.Type.TRAPDOOR),
                "trapdoor weight must be zero at restricted depth " + depth);
    }

    @ParameterizedTest
    @CsvSource({"2, 1, 52, 22", "13, 4, 13, 11", "4, 7, 48, 16"})
    void eligibleNonBossFloorCanStillGenerateTrapdoors(
            long runSeed, int depth, int trapdoorX, int trapdoorY) {
        FloorContents contents = populate(runSeed, depth);

        assertTrue(TrapPlacer.tableFor(depth).weightOf(Trap.Type.TRAPDOOR) > 0);
        assertTrue(trapdoorPositions(contents).contains(new Position(trapdoorX, trapdoorY)),
                "eligible floor should retain its seeded trapdoor placement");
    }

    private static FloorContents populate(long runSeed, int depth) {
        ProceduralFloorSource source = new ProceduralFloorSource(runSeed, Difficulty.UNDERGRADUATE);
        Floor floor = source.createFloor(depth);
        return source.populate(floor);
    }

    private static List<Position> trapdoorPositions(FloorContents contents) {
        return contents.traps().entrySet().stream()
                .filter(entry -> entry.getValue().type() == Trap.Type.TRAPDOOR)
                .map(Map.Entry::getKey)
                .toList();
    }
}
