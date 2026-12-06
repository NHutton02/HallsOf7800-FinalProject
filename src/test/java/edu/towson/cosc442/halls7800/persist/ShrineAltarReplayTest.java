package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Command;
import edu.towson.cosc442.halls7800.engine.CommandCodec;
import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.DropCommand;
import edu.towson.cosc442.halls7800.engine.FloorContents;
import edu.towson.cosc442.halls7800.engine.FloorSource;
import edu.towson.cosc442.halls7800.engine.GamePhase;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.MoveCommand;
import edu.towson.cosc442.halls7800.engine.PickUpCommand;
import edu.towson.cosc442.halls7800.engine.StairsCommand;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.gen.GameFactory;
import edu.towson.cosc442.halls7800.item.Armor;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

    @Test
    void proceduralShrineUseSavesAndReconstructsThroughProductionReplayRunner() {
        Scenario scenario = playProceduralShrineUse();
        GameSession original = scenario.session();
        Item identifiedItem = scenario.item();
        Position altar = scenario.altar();

        assertEquals(1, original.depth());
        assertEquals(altar, original.player().position());
        assertTrue(original.identification().isIdentified(identifiedItem));
        assertEquals(2, original.contents().altarChargesAt(altar));
        assertTrue(original.contents().itemsAt(altar).contains(identifiedItem));

        SaveStore store = new SaveStore(temporaryDirectory.resolve("procedural-shrine-saves"));
        store.saveRun(RunRecord.of(original));
        RunRecord saved = store.loadRun().orElseThrow();
        GameSession replayed = ReplayRunner.replay(saved);

        assertEquals(original.recording(), saved.actions());
        assertEquals(1L, saved.actions().stream().filter(token -> token.startsWith("R:")).count());
        assertEquals(ReplayPropertyTest.stateOf(original), ReplayPropertyTest.stateOf(replayed));
        assertEquals(altar, replayed.player().position());
        assertEquals(original.contents().altarChargesAt(altar), replayed.contents().altarChargesAt(altar));
        assertEquals(floorItemNames(original, altar), floorItemNames(replayed, altar));
        assertTrue(replayed.identification().isIdentified(
                replayed.contents().itemsAt(altar).get(0)));
    }

    private static Scenario playProceduralShrineUse() {
        for (long seed = 0; seed < 100; seed++) {
            GameSession session = GameFactory.newGame(seed, "Ada", Difficulty.FRESHMAN);
            if (!navigateTo(session, session.floor().exit())
                    || !session.submit(StairsCommand.descend()).performed()
                    || session.depth() != 1) {
                continue;
            }
            List<Position> altars = session.floor().positionsOf(Terrain.ALTAR);
            if (altars.isEmpty()) {
                continue;
            }
            Position altar = altars.get(0);
            List<ItemLocation> candidates = new ArrayList<>();
            for (Map.Entry<Position, List<Item>> pile : session.contents().piles().entrySet()) {
                for (Item item : pile.getValue()) {
                    if (isIdentifiable(item)
                            && !session.identification().isIdentified(item)
                            && session.player().inventory().items().stream()
                                    .noneMatch(carried -> sameKind(carried, item))) {
                        candidates.add(new ItemLocation(pile.getKey(), item));
                    }
                }
            }
            candidates.sort(Comparator.comparingInt(
                    candidate -> candidate.position().distanceTo(altar)));

            for (ItemLocation candidate : candidates) {
                if (!navigateTo(session, candidate.position())
                        || !session.submit(new PickUpCommand()).performed()
                        || !session.player().inventory().contains(candidate.item())
                        || !navigateTo(session, altar)) {
                    break;
                }
                int slot = session.player().inventory().indexOf(candidate.item());
                if (slot < 0 || !session.submit(new DropCommand(slot)).performed()) {
                    break;
                }
                if (session.identification().isIdentified(candidate.item())
                        && session.contents().altarChargesAt(altar) == 2
                        && session.contents().itemsAt(altar).contains(candidate.item())) {
                    return new Scenario(session, altar, candidate.item());
                }
                break;
            }
        }
        throw new AssertionError("no bounded procedural run completed a recorded shrine identification");
    }

    private static boolean navigateTo(GameSession session, Position target) {
        for (int step = 0; step < 200; step++) {
            if (session.phase() != GamePhase.PLAYING) {
                return false;
            }
            if (session.player().position().equals(target)) {
                return true;
            }
            Direction direction = firstSafeStep(session, target);
            if (direction == null) {
                return false;
            }
            session.submit(new MoveCommand(direction));
        }
        return false;
    }

    private static Direction firstSafeStep(GameSession session, Position target) {
        Position start = session.player().position();
        ArrayDeque<Position> queue = new ArrayDeque<>();
        Map<Position, Direction> firstDirections = new HashMap<>();
        Set<Position> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            Position current = queue.removeFirst();
            if (current.equals(target)) {
                break;
            }
            for (Direction direction : Direction.values()) {
                Position next = current.step(direction);
                if (!session.floor().canStep(current, direction, true)
                        || !visited.add(next)
                        || session.contents().trapAt(next) != null
                        || (!next.equals(target)
                                && (session.monsterAt(next) != null || session.npcAt(next) != null))) {
                    continue;
                }
                firstDirections.put(next, current.equals(start) ? direction : firstDirections.get(current));
                queue.addLast(next);
            }
        }
        return visited.contains(target) ? firstDirections.get(target) : null;
    }

    private static boolean isIdentifiable(Item item) {
        return item instanceof Weapon || item instanceof Armor
                || item instanceof Potion || item instanceof Scroll;
    }

    private static boolean sameKind(Item first, Item second) {
        if (first instanceof Weapon weapon && second instanceof Weapon other) {
            return weapon.kind() == other.kind();
        }
        if (first instanceof Armor armor && second instanceof Armor other) {
            return armor.kind() == other.kind();
        }
        if (first instanceof Potion potion && second instanceof Potion other) {
            return potion.kind() == other.kind();
        }
        if (first instanceof Scroll scroll && second instanceof Scroll other) {
            return scroll.kind() == other.kind();
        }
        return false;
    }

    private record ItemLocation(Position position, Item item) {
    }

    private record Scenario(GameSession session, Position altar, Item item) {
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
