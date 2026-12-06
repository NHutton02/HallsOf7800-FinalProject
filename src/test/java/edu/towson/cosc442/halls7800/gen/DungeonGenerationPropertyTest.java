package edu.towson.cosc442.halls7800.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.FloorContents;
import edu.towson.cosc442.halls7800.engine.GameRules;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Room;
import edu.towson.cosc442.halls7800.world.RoomType;
import edu.towson.cosc442.halls7800.world.Terrain;
import edu.towson.cosc442.halls7800.world.Trap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.LongRange;

class DungeonGenerationPropertyTest {

    @Property(tries = 10, seed = "7800")
    void sameConfigurationProducesEquivalentFloorLayouts(
            @ForAll @IntRange(min = 1, max = 9) int depth,
            @ForAll @LongRange(min = -1_000_000L, max = 1_000_000L) long seed,
            @ForAll boolean needsExit) {
        Floor first = new DungeonGenerator().generate(depth, seed, needsExit);
        Floor second = new DungeonGenerator().generate(depth, seed, needsExit);

        assertEquals(layoutOf(first), layoutOf(second));
    }

    @Property(tries = 15, seed = "7800")
    void generatedFloorsSatisfyStructuralAndReachabilityRules(
            @ForAll @IntRange(min = 1, max = 9) int depth,
            @ForAll @LongRange(min = -1_000_000L, max = 1_000_000L) long seed) {
        Floor floor = new DungeonGenerator().generate(depth, seed, true);

        assertNotNull(floor.entrance());
        assertNotNull(floor.exit());
        assertEquals(Terrain.STAIRS_UP, floor.terrainAt(floor.entrance()));
        assertEquals(Terrain.STAIRS_DOWN, floor.terrainAt(floor.exit()));
        assertClosedBoundary(floor);
        assertRoomBoundsAndSeparation(floor);

        Set<Position> reachable = reachableFrom(floor, floor.entrance());
        assertTrue(reachable.contains(floor.exit()), "exit must be reachable from the entrance");
        for (Room room : floor.rooms()) {
            if (room.role() == Room.Role.VAULT || room.role() == Room.Role.HIDDEN) {
                continue;
            }
            assertTrue(room.interior().stream().anyMatch(reachable::contains),
                    "room " + room.id() + " (" + room.role() + ") must be reachable");
        }

        double minimumOpenTiles = 0.12 * floor.width() * floor.height();
        assertTrue(floor.passablePositions().size() >= Math.ceil(minimumOpenTiles),
                "generated floor must contain at least 12% passable tiles");
    }

    @Property(tries = 10, seed = "7800")
    void generatedObjectsSatisfyPlacementConstraints(
            @ForAll @LongRange(min = -1_000_000L, max = 1_000_000L) long runSeed,
            @ForAll @IntRange(min = 1, max = 9) int generatedDepth) {
        Set<Integer> depthsToCheck = new LinkedHashSet<>(List.of(
                generatedDepth, 3, 6, GameRules.FINAL_DEPTH - 1));
        for (int depth : depthsToCheck) {
            assertPlacementConstraints(runSeed, depth);
        }
    }

    private static FloorLayout layoutOf(Floor floor) {
        List<Terrain> terrain = new ArrayList<>(floor.width() * floor.height());
        for (int y = 0; y < floor.height(); y++) {
            for (int x = 0; x < floor.width(); x++) {
                terrain.add(floor.terrainAt(new Position(x, y)));
            }
        }
        List<RoomLayout> rooms = floor.rooms().stream()
                .map(room -> new RoomLayout(
                        room.id(), room.left(), room.top(), room.width(), room.height(),
                        room.role(), room.type(), List.copyOf(room.doorways()),
                        Set.copyOf(room.connections()), room.openings()))
                .toList();
        return new FloorLayout(
                floor.width(), floor.height(), floor.depth(), floor.name(),
                floor.entrance(), floor.exit(), terrain, rooms);
    }

    private static void assertClosedBoundary(Floor floor) {
        for (int x = 0; x < floor.width(); x++) {
            assertBoundaryTile(floor, new Position(x, 0));
            assertBoundaryTile(floor, new Position(x, floor.height() - 1));
        }
        for (int y = 1; y < floor.height() - 1; y++) {
            assertBoundaryTile(floor, new Position(0, y));
            assertBoundaryTile(floor, new Position(floor.width() - 1, y));
        }
    }

    private static void assertBoundaryTile(Floor floor, Position position) {
        Terrain terrain = floor.terrainAt(position);
        assertFalse(terrain.isPassable() || terrain.isDoor(),
                "outer boundary must not be passable or door-like at " + position);
    }

    private static void assertRoomBoundsAndSeparation(Floor floor) {
        List<Room> rooms = floor.rooms();
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            assertTrue(room.left() >= 2 && room.top() >= 2
                            && room.right() < floor.width() - 2
                            && room.bottom() < floor.height() - 2,
                    "room wall ring must remain inside the outer boundary: " + room.id());
            for (Position wall : room.wallPositions()) {
                assertTrue(floor.isInterior(wall),
                        "room wall must remain inside the outer boundary: " + wall);
            }
            for (int j = i + 1; j < rooms.size(); j++) {
                assertFalse(room.intersects(rooms.get(j), RoomPlacer.ROOM_MARGIN),
                        "room wall rings must preserve the configured separation");
            }
        }
    }

    private static void assertShrineConstraints(Floor floor) {
        List<Room> shrines = floor.rooms().stream()
                .filter(room -> room.type() == RoomType.SHRINE)
                .toList();
        assertTrue(shrines.size() <= 1, "a generated floor contains at most one shrine");
        for (Room shrine : shrines) {
            assertFalse(shrine.role() == Room.Role.ENTRANCE || shrine.role() == Room.Role.EXIT);
            assertTrue(shrine.width() >= 5 && shrine.height() >= 4,
                    "a shrine must fit its altar and corner pillars");
            assertEquals(Terrain.ALTAR, floor.terrainAt(shrine.center()));
        }
        assertEquals(
                shrines.stream().map(Room::center).collect(java.util.stream.Collectors.toSet()),
                Set.copyOf(floor.positionsOf(Terrain.ALTAR)),
                "every generated altar must be the center of a shrine room");
    }

    private static Set<Position> reachableFrom(Floor floor, Position origin) {
        Set<Position> reached = new HashSet<>();
        ArrayDeque<Position> queue = new ArrayDeque<>();
        reached.add(origin);
        queue.add(origin);

        while (!queue.isEmpty()) {
            Position current = queue.removeFirst();
            for (Direction direction : Direction.values()) {
                Position next = current.step(direction);
                if (canTraverse(floor, current, next, direction) && reached.add(next)) {
                    queue.addLast(next);
                }
            }
        }
        return reached;
    }

    private static boolean canTraverse(Floor floor, Position from, Position to, Direction direction) {
        if (!floor.isInBounds(to) || !floor.terrainAt(to).isTraversable(true)) {
            return false;
        }
        if (!direction.isDiagonal()) {
            return true;
        }
        Terrain fromTerrain = floor.terrainAt(from);
        Terrain toTerrain = floor.terrainAt(to);
        if (fromTerrain.isDoor() || toTerrain.isDoor()) {
            return false;
        }
        Position horizontalSide = from.offset(direction.dx(), 0);
        Position verticalSide = from.offset(0, direction.dy());
        return !floor.terrainAt(horizontalSide).isSolid()
                && !floor.terrainAt(verticalSide).isSolid();
    }

    private static void assertPlacementConstraints(long runSeed, int depth) {
        ProceduralFloorSource source = new ProceduralFloorSource(runSeed, Difficulty.UNDERGRADUATE);
        Floor floor = source.createFloor(depth);
        FloorContents contents = source.populate(floor);

        Set<Position> monsterPositions = new HashSet<>();
        List<Monster> bosses = new ArrayList<>();
        for (Monster monster : contents.monsters()) {
            Position position = monster.position();
            assertTrue(floor.isPassable(position),
                    "monster must occupy passable terrain at depth " + depth + ": " + monster);
            assertTrue(monsterPositions.add(position),
                    "monsters must occupy distinct tiles at depth " + depth + ": " + position);
            if (monster.isBoss()) {
                bosses.add(monster);
                Room room = floor.roomAt(position);
                assertNotNull(room, "zone boss must be in the exit room");
                assertEquals(Room.Role.EXIT, room.role(), "zone boss must be in the exit room");
            } else {
                Room room = floor.roomAt(position);
                assertNotNull(room, "ordinary monster must be placed in a room");
                assertTrue(room.role() == Room.Role.ORDINARY || room.role() == Room.Role.EXIT,
                        "ordinary monster must be in an ordinary or exit room");
                assertTrue(position.distanceTo(floor.entrance()) > MonsterPopulator.SAFE_RADIUS,
                        "ordinary monster must be outside the entrance safe radius");
                assertFalse(floor.terrainAt(position) == Terrain.STAIRS_UP
                                || floor.terrainAt(position) == Terrain.STAIRS_DOWN,
                        "ordinary monster must not occupy stairs");
            }
        }

        Monster expectedBoss = ResidentPlacer.bossFor(depth) == null
                ? null
                : bosses.stream()
                        .filter(monster -> monster.type() == ResidentPlacer.bossFor(depth))
                        .findFirst()
                        .orElse(null);
        if (ResidentPlacer.bossFor(depth) == null) {
            assertTrue(bosses.isEmpty(), "non-boss floor must not contain a zone boss");
        } else {
            assertNotNull(expectedBoss, "boss floor must contain its designated zone boss");
            assertEquals(1, bosses.size(), "boss floor must contain exactly one boss");
        }

        assertEquals(depth == ResidentPlacer.WARDEN_DEPTH ? 1 : 0, contents.npcs().size(),
                "only the Warden floor should contain a generated NPC");
        for (Npc npc : contents.npcs()) {
            assertEquals(Npc.Role.WARDEN, npc.role());
            assertTrue(floor.isPassable(npc.position()), "Warden must occupy passable terrain");
            assertTrue(monsterPositions.add(npc.position()),
                    "Warden must not overlap a monster");
            assertTrue(floor.roomAt(npc.position()) != null
                            && floor.roomAt(npc.position()).role() == Room.Role.ENTRANCE,
                    "Warden must be in the entrance room");
            assertFalse(npc.position().equals(floor.entrance()),
                    "Warden must not occupy the entrance staircase");
        }

        for (var pile : contents.piles().entrySet()) {
            assertTrue(floor.isPassable(pile.getKey()),
                    "item piles must occupy passable terrain at depth " + depth + ": " + pile.getKey());
        }

        for (var trapEntry : contents.traps().entrySet()) {
            Position position = trapEntry.getKey();
            Room room = floor.roomAt(position);
            assertTrue(floor.isInterior(position), "traps must be inside the floor boundary");
            assertEquals(Terrain.FLOOR, floor.terrainAt(position),
                    "traps must be placed on plain floor");
            assertTrue(position.distanceTo(floor.entrance()) > TrapPlacer.SAFE_RADIUS,
                    "traps must be outside the entrance safe radius");
            assertTrue(room == null || room.role() == Room.Role.ORDINARY || room.role() == Room.Role.EXIT,
                    "traps must be in corridors or ordinary/exit rooms");
        }

        assertShrineConstraints(floor);

        boolean trapdoorsForbidden = ResidentPlacer.bossFor(depth) != null
                || depth == GameRules.FINAL_DEPTH - 1;
        if (trapdoorsForbidden) {
            List<Position> trapdoorPositions = contents.traps().entrySet().stream()
                    .filter(entry -> entry.getValue().type() == Trap.Type.TRAPDOOR)
                    .map(java.util.Map.Entry::getKey)
                    .toList();
            assertTrue(trapdoorPositions.isEmpty(),
                    "trapdoors are forbidden on boss floors and the floor above the Sanctum; depth="
                            + depth + ", runSeed=" + runSeed + ", positions=" + trapdoorPositions);
        }
    }

    private record FloorLayout(
            int width,
            int height,
            int depth,
            String name,
            Position entrance,
            Position exit,
            List<Terrain> terrain,
            List<RoomLayout> rooms) {
    }

    private record RoomLayout(
            int id,
            int left,
            int top,
            int width,
            int height,
            Room.Role role,
            RoomType type,
            List<Position> doorways,
            Set<Integer> connections,
            int openings) {
    }
}
