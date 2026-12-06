package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Command;
import edu.towson.cosc442.halls7800.engine.CommandCodec;
import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.FloorContents;
import edu.towson.cosc442.halls7800.engine.FloorSource;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.MoveCommand;
import edu.towson.cosc442.halls7800.engine.PickUpCommand;
import edu.towson.cosc442.halls7800.engine.DropCommand;
import edu.towson.cosc442.halls7800.engine.StairsCommand;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.gen.GameFactory;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShrineAltarReplayTest {

    private static final Position FIRST_ALTAR = new Position(3, 1);
    private static final Position SECOND_ALTAR = new Position(5, 1);

    @TempDir
    private Path temporaryDirectory;

    @Test
    void saveAndReplayReconstructsAltarUseAndFloorRoundTripsFromRecordedGameplay() {
        GameSession original = new GameSession(442L, sourceWithStartingScroll(), "Ada", Difficulty.UNDERGRADUATE);
        for (int step = 0; step < 5; step++) {
            submit(original, new MoveCommand(Direction.EAST));
        }
        submit(original, StairsCommand.descend());
        submit(original, new MoveCommand(Direction.EAST));
        submit(original, new PickUpCommand());
        submit(original, new MoveCommand(Direction.EAST));
        int scrollSlot = original.player().inventory().items().stream()
                .filter(Scroll.class::isInstance)
                .findFirst()
                .map(original.player().inventory()::indexOf)
                .orElseThrow();
        submit(original, new DropCommand(scrollSlot));

        assertTrue(original.identification().isKnown(Scroll.Kind.INTROSPECTION));
        assertEquals(2, original.contents().altarChargesAt(FIRST_ALTAR));
        assertEquals(3, original.contents().altarChargesAt(SECOND_ALTAR));
        submit(original, new MoveCommand(Direction.WEST));
        submit(original, new MoveCommand(Direction.WEST));
        submit(original, StairsCommand.ascend());
        submit(original, StairsCommand.descend());

        assertEquals(1, original.depth());
        assertEquals(2, original.contents().altarChargesAt(FIRST_ALTAR));
        assertEquals(3, original.contents().altarChargesAt(SECOND_ALTAR));

        SaveStore store = new SaveStore(temporaryDirectory.resolve("shrine-saves"));
        store.saveRun(RunRecord.of(original));
        RunRecord saved = store.loadRun().orElseThrow();
        GameSession replayed = replay(saved);

        assertEquals(RunRecord.of(original), saved);
        assertEquals(saved.actions(), replayed.recording());
        assertEquals(original.depth(), replayed.depth());
        assertEquals(original.player().position(), replayed.player().position());
        assertEquals(original.player().inventory().items().stream()
                        .map(item -> item.name(original.identification()) + ":" + item.quantity())
                        .toList(),
                replayed.player().inventory().items().stream()
                        .map(item -> item.name(replayed.identification()) + ":" + item.quantity())
                        .toList());
        assertEquals(original.identification().knownScrolls(), replayed.identification().knownScrolls());
        assertEquals(2, replayed.contents().altarChargesAt(FIRST_ALTAR));
        assertEquals(3, replayed.contents().altarChargesAt(SECOND_ALTAR));
        assertEquals(original.contents().piles().keySet(), replayed.contents().piles().keySet());
        assertEquals(floorItemNames(original, FIRST_ALTAR), floorItemNames(replayed, FIRST_ALTAR));
        assertEquals(1L, saved.actions().stream().filter(token -> token.startsWith("R:")).count());
        assertEquals(List.of("S:D", "M:EAST", "G", "M:EAST", "R:" + scrollSlot,
                        "M:WEST", "M:WEST", "S:U", "S:D"),
                saved.actions().subList(5, saved.actions().size()));
    }

    @Test
    void seededRunWithoutShrineDropsKeepsGeneratedAltarsAndReplayUnchanged() {
        long seed = firstSeedWithShrine();
        GameSession original = GameFactory.newGame(seed, "Ada", Difficulty.FRESHMAN);
        List<String> actions = List.of(
                "M:NORTH_EAST", "M:NORTH_EAST", "M:NORTH_EAST", "M:EAST",
                "M:NORTH_EAST", "M:NORTH_EAST", "M:NORTH_EAST", "M:NORTH_EAST",
                "M:EAST", "M:EAST", "M:EAST", "M:EAST", "M:EAST",
                "S:D", "S:U", "S:D");
        for (String token : actions) {
            CommandCodec.apply(original, token);
        }

        List<Position> altars = original.floor().positionsOf(Terrain.ALTAR);
        assertFalse(altars.isEmpty(), "the deterministic seed must include a shrine altar");
        for (Position altar : altars) {
            assertEquals(3, original.contents().altarChargesAt(altar));
        }

        RunRecord saved = RunRecord.parse(RunRecord.of(original).toText());
        GameSession replayed = ReplayRunner.replay(saved);

        assertFalse(saved.actions().stream().anyMatch(token -> token.startsWith("R:")),
                "this regression record must not use a shrine");
        assertEquals(ReplayPropertyTest.stateOf(original), ReplayPropertyTest.stateOf(replayed));
        assertEquals(altars, replayed.floor().positionsOf(Terrain.ALTAR));
        for (Position altar : altars) {
            assertEquals(3, replayed.contents().altarChargesAt(altar));
        }
    }

    private static void submit(GameSession session, Command command) {
        assertTrue(session.submit(command).performed(), "recorded gameplay command should be accepted: " + command);
    }

    private static List<String> floorItemNames(GameSession session, Position position) {
        return session.contents().itemsAt(position).stream()
                .map(item -> item.name(session.identification()) + ":" + item.quantity())
                .toList();
    }

    private static long firstSeedWithShrine() {
        for (long seed = 0; seed < 100; seed++) {
            GameSession session = GameFactory.newGame(seed, "Ada", Difficulty.FRESHMAN);
            session.changeFloor(1);
            if (!session.floor().positionsOf(Terrain.ALTAR).isEmpty()) {
                return seed;
            }
        }
        throw new AssertionError("expected a shrine altar in the first 100 deterministic seeds");
    }

    private static GameSession replay(RunRecord record) {
        GameSession session = new GameSession(
                record.seed(), sourceWithStartingScroll(), record.playerName(), record.difficulty());
        for (String token : record.actions()) {
            CommandCodec.apply(session, token);
        }
        return session;
    }

    private static FloorSource sourceWithStartingScroll() {
        FixedFloorSource layouts = new FixedFloorSource()
                .add("Atrium", "#########", "#@....>.#", "#########")
                .add("Undercroft", "#########", "#<._._.>#", "#########");
        return new FloorSource() {
            @Override
            public Floor createFloor(int depth) {
                return layouts.createFloor(depth);
            }

            @Override
            public int deepestDepth() {
                return layouts.deepestDepth();
            }

            @Override
            public FloorContents populate(Floor floor) {
                FloorContents contents = new FloorContents();
                if (floor.depth() == 1) {
                    contents.addItem(new Position(2, 1), new Scroll(Scroll.Kind.INTROSPECTION, 1));
                }
                return contents;
            }
        };
    }
}
