package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.StatusEffect;
import edu.towson.cosc442.halls7800.engine.Command;
import edu.towson.cosc442.halls7800.engine.CommandCodec;
import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GamePhase;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.RunStats;
import edu.towson.cosc442.halls7800.entity.Creature;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.gen.GameFactory;
import edu.towson.cosc442.halls7800.item.Identification;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.progression.Perk;
import edu.towson.cosc442.halls7800.quest.Quest;
import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Room;
import edu.towson.cosc442.halls7800.world.RoomType;
import edu.towson.cosc442.halls7800.world.Terrain;
import edu.towson.cosc442.halls7800.world.Trap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Example;
import net.jqwik.api.ForAll;
import net.jqwik.api.Provide;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.LongRange;

class ReplayPropertyTest {

    private static final Comparator<Position> POSITION_ORDER = Comparator
            .comparingInt(Position::y)
            .thenComparingInt(Position::x);

    @Property(tries = 100, seed = "7800")
    void runRecordSerializationAndParsingPreserveValidInformation(
            @ForAll("validRecords") RunRecord original) {
        RunRecord parsed = RunRecord.parse(original.toText());

        assertEquals(original.seed(), parsed.seed());
        assertEquals(original.difficulty(), parsed.difficulty());
        assertEquals(original.playerName(), parsed.playerName());
        assertEquals(original.actions(), parsed.actions());
    }

    @Property(tries = 15, seed = "7800")
    void fullRecordedGameplayReplaysToEquivalentState(
            @ForAll @LongRange(min = -1_000_000L, max = 1_000_000L) long seed,
            @ForAll Difficulty difficulty,
            @ForAll("playerNames") String playerName,
            @ForAll("shortActionSequences") List<RecordedAction> actions) {
        GameSession original = newGame(seed, playerName, difficulty);
        runRecordedActions(original, actions);
        RunRecord saved = RunRecord.parse(RunRecord.of(original).toText());
        assertEquals(actionTokens(actions), saved.actions(),
                "safe generated commands must be present in the run record");

        GameSession replayed = ReplayRunner.replay(saved);

        assertEquals(stateOf(original), stateOf(replayed));
    }

    @Property(tries = 15, seed = "7800")
    void replayingAnActionPrefixReproducesItsIntermediateState(
            @ForAll("prefixCases") PrefixCase testCase) {
        GameSession original = newGame(testCase.seed(), testCase.playerName(), testCase.difficulty());
        List<StateSnapshot> snapshots = runAndCaptureRecordedActions(original, testCase.actions());
        RunRecord record = RunRecord.of(original);
        List<String> expectedActions = actionTokens(testCase.actions());

        assertEquals(expectedActions, record.actions(),
                "safe generated commands must correspond to the actions recorded by the session");
        assertEquals(record.actions().size() + 1, snapshots.size(),
                "snapshots must be indexed by recorded actions, with index zero as the initial state");

        Set<Integer> prefixesToCheck = new TreeSet<>(List.of(
                0, testCase.prefixLength(), record.actions().size()));
        for (int prefixLength : prefixesToCheck) {
            GameSession replayedPrefix = ReplayRunner.replay(record, prefixLength);

            assertEquals(record.actions().subList(0, prefixLength), replayedPrefix.recording(),
                    "replay must record exactly the requested action prefix");
            assertEquals(snapshots.get(prefixLength), stateOf(replayedPrefix),
                    "replayed state must match the original after " + prefixLength + " recorded actions");
        }
    }

    @Example
    void seededFloorTransitionsReplayAtEachRecordedPrefix() {
        List<String> actions = List.of(
                "M:NORTH_EAST", "M:NORTH_EAST", "M:NORTH_EAST", "M:EAST",
                "M:NORTH_EAST", "M:NORTH_EAST", "M:NORTH_EAST", "M:NORTH_EAST",
                "M:EAST", "M:EAST", "M:EAST", "M:EAST", "M:EAST",
                "S:D", "S:U", "S:D");
        GameSession original = newGame(61L, "Ada", Difficulty.GRADUATE);
        List<StateSnapshot> snapshots = new ArrayList<>();
        snapshots.add(stateOf(original));

        for (String token : actions) {
            Command command = CommandCodec.decode(token);
            assertNotNull(command, "floor-transition token must decode as a timed command");
            assertTrue(original.submit(command).performed(), "fixed-seed action must be accepted: " + token);
            snapshots.add(stateOf(original));
        }

        RunRecord record = RunRecord.of(original);
        assertEquals(actions, record.actions());
        assertEquals(1, original.depth());
        assertEquals(Set.of(0, 1), original.visitedDepths());

        for (int prefixLength : List.of(0, 13, 14, 15, 16)) {
            GameSession replayedPrefix = ReplayRunner.replay(record, prefixLength);

            assertEquals(record.actions().subList(0, prefixLength), replayedPrefix.recording());
            assertEquals(snapshots.get(prefixLength), stateOf(replayedPrefix),
                    "floor-transition replay must match after prefix " + prefixLength);
        }
    }

    @Provide
    Arbitrary<RunRecord> validRecords() {
        return Arbitraries.longs().between(-1_000_000L, 1_000_000L)
                .flatMap(seed -> Arbitraries.of(Difficulty.values())
                        .flatMap(difficulty -> playerNames()
                                .flatMap(name -> canonicalActionTokens().list().ofMaxSize(20)
                                        .map(actions -> new RunRecord(seed, difficulty, name, actions)))));
    }

    @Provide
    Arbitrary<String> playerNames() {
        return Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(20);
    }

    @Provide
    Arbitrary<List<RecordedAction>> shortActionSequences() {
        return Arbitraries.of(RecordedAction.values()).list().ofMinSize(1).ofMaxSize(8);
    }

    @Provide
    Arbitrary<PrefixCase> prefixCases() {
        return Arbitraries.longs().between(-1_000_000L, 1_000_000L)
                .flatMap(seed -> Arbitraries.of(Difficulty.values())
                        .flatMap(difficulty -> playerNames()
                                .flatMap(name -> shortActionSequences()
                                        .flatMap(actions -> Arbitraries.integers()
                                                .between(0, actions.size())
                                                .map(prefix -> new PrefixCase(
                                                        seed, difficulty, name, actions, prefix))))));
    }

    private static Arbitrary<String> canonicalActionTokens() {
        return Arbitraries.of("W", "F", "M:WEST", "M:NORTH", "M:SOUTH");
    }

    private static GameSession newGame(long seed, String playerName, Difficulty difficulty) {
        return GameFactory.newGame(seed, playerName, difficulty);
    }

    private static List<StateSnapshot> runAndCaptureRecordedActions(
            GameSession session, List<RecordedAction> actions) {
        List<StateSnapshot> snapshots = new ArrayList<>();
        snapshots.add(stateOf(session));
        for (RecordedAction action : actions) {
            int before = session.recording().size();
            submitRecordedAction(session, action);
            for (int index = before; index < session.recording().size(); index++) {
                snapshots.add(stateOf(session));
            }
        }
        return snapshots;
    }

    private static void runRecordedActions(GameSession session, List<RecordedAction> actions) {
        actions.forEach(action -> submitRecordedAction(session, action));
    }

    private static void submitRecordedAction(GameSession session, RecordedAction action) {
        Command command = CommandCodec.decode(action.token());
        assertNotNull(command, "generated action must decode as a timed command");
        assertTrue(session.submit(command).performed(),
                "generated Atrium action must be a successful turn");
    }

    private static List<String> actionTokens(List<RecordedAction> actions) {
        return actions.stream().map(RecordedAction::token).toList();
    }

    static StateSnapshot stateOf(GameSession session) {
        Player player = session.player();
        Identification identification = session.identification();
        RunStats stats = session.stats();
        return new StateSnapshot(
                session.turn(),
                session.scheduler().now(),
                session.depth(),
                session.phase(),
                player.position(),
                player.hp(),
                player.maxHp(),
                player.satiety(),
                player.hunger(),
                player.gold(),
                player.level(),
                player.experience(),
                player.kills(),
                Set.copyOf(player.perks()),
                player.inventory().capacity(),
                itemStates(player.inventory().items(), identification),
                itemState(player.weapon(), identification),
                itemState(player.wornArmor(), identification),
                effectStates(player),
                floorState(session.floor()),
                monsterStates(session.contents().monsters()),
                npcStates(session.contents().npcs()),
                itemPileStates(session.contents().piles(), identification),
                trapStates(session.contents().traps()),
                session.contents().fires().entrySet().stream()
                        .sorted(Map.Entry.comparingByKey(POSITION_ORDER))
                        .map(entry -> new FireState(entry.getKey(), entry.getValue()))
                        .toList(),
                questStates(session),
                Set.copyOf(session.visitedDepths()),
                new RunStatistics(
                        Map.copyOf(stats.killsByType()),
                        stats.damageDealt(),
                        stats.damageTaken(),
                        stats.potionsDrunk(),
                        stats.scrollsRead(),
                        stats.goldCollected(),
                        stats.trapsTriggered(),
                        stats.bossesDefeated(),
                        stats.causeOfDeath()),
                List.copyOf(session.recording()),
                session.render());
    }

    private static List<ItemState> itemStates(List<Item> items, Identification identification) {
        return items.stream().map(item -> itemState(item, identification)).toList();
    }

    private static ItemState itemState(Item item, Identification identification) {
        if (item == null) {
            return null;
        }
        return new ItemState(
                item.getClass().getName(), item.name(identification), item.quantity(), item.describe(identification));
    }

    private static List<EffectState> effectStates(Creature creature) {
        return creature.effects().active().stream()
                .map(ReplayPropertyTest::effectState)
                .toList();
    }

    private static EffectState effectState(StatusEffect effect) {
        return new EffectState(effect.type(), effect.remaining(), effect.magnitude());
    }

    private static FloorState floorState(Floor floor) {
        List<Terrain> terrain = new ArrayList<>(floor.width() * floor.height());
        List<Boolean> visible = new ArrayList<>(floor.width() * floor.height());
        List<Boolean> explored = new ArrayList<>(floor.width() * floor.height());
        for (int y = 0; y < floor.height(); y++) {
            for (int x = 0; x < floor.width(); x++) {
                Position position = new Position(x, y);
                terrain.add(floor.terrainAt(position));
                visible.add(floor.isVisible(position));
                explored.add(floor.isExplored(position));
            }
        }
        List<RoomState> rooms = floor.rooms().stream()
                .map(room -> new RoomState(
                        room.id(), room.left(), room.top(), room.width(), room.height(),
                        room.role(), room.type(), List.copyOf(room.doorways()),
                        Set.copyOf(room.connections()), room.openings()))
                .toList();
        return new FloorState(
                floor.name(), floor.depth(), floor.width(), floor.height(),
                floor.entrance(), floor.exit(), terrain, visible, explored, rooms);
    }

    private static List<MonsterState> monsterStates(List<Monster> monsters) {
        return monsters.stream()
                .map(monster -> new MonsterState(
                        monster.type(), monster.position(), monster.hp(), monster.maxHp(),
                        monster.state(), effectStates(monster)))
                .sorted(Comparator.comparing((MonsterState state) -> state.type().name())
                        .thenComparing(MonsterState::position, POSITION_ORDER))
                .toList();
    }

    private static List<NpcState> npcStates(List<Npc> npcs) {
        return npcs.stream()
                .map(npc -> new NpcState(npc.role(), npc.position()))
                .sorted(Comparator.comparing((NpcState state) -> state.role().name())
                        .thenComparing(NpcState::position, POSITION_ORDER))
                .toList();
    }

    private static List<ItemPileState> itemPileStates(
            Map<Position, List<Item>> piles, Identification identification) {
        return piles.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(POSITION_ORDER))
                .map(entry -> new ItemPileState(entry.getKey(), itemStates(entry.getValue(), identification)))
                .toList();
    }

    private static List<TrapState> trapStates(Map<Position, Trap> traps) {
        return traps.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(POSITION_ORDER))
                .map(entry -> new TrapState(entry.getKey(), entry.getValue().type(), entry.getValue().isHidden()))
                .toList();
    }

    private static List<QuestState> questStates(GameSession session) {
        return java.util.Arrays.stream(Quest.Id.values())
                .map(id -> new QuestState(id, session.quests().state(id), session.quests().get(id).progress()))
                .toList();
    }

    private enum RecordedAction {
        WAIT("W"),
        SEARCH("F"),
        MOVE_WEST("M:WEST");

        private final String token;

        RecordedAction(String token) {
            this.token = token;
        }

        String token() {
            return token;
        }
    }

    private record PrefixCase(
            long seed,
            Difficulty difficulty,
            String playerName,
            List<RecordedAction> actions,
            int prefixLength) {
    }

    record StateSnapshot(
            int turn,
            long schedulerTime,
            int depth,
            GamePhase phase,
            Position playerPosition,
            int playerHp,
            int playerMaxHp,
            int satiety,
            Player.Hunger hunger,
            int gold,
            int level,
            int experience,
            int kills,
            Set<Perk> perks,
            int inventoryCapacity,
            List<ItemState> inventory,
            ItemState weapon,
            ItemState wornArmor,
            List<EffectState> playerEffects,
            FloorState floor,
            List<MonsterState> monsters,
            List<NpcState> npcs,
            List<ItemPileState> itemPiles,
            List<TrapState> traps,
            List<FireState> fires,
            List<QuestState> quests,
            Set<Integer> visitedDepths,
            RunStatistics statistics,
            List<String> recording,
            String renderedFloor) {
    }

    private record ItemState(String itemClass, String name, int quantity, String description) {
    }

    private record EffectState(
            edu.towson.cosc442.halls7800.effect.EffectType type, int remaining, int magnitude) {
    }

    private record FloorState(
            String name,
            int depth,
            int width,
            int height,
            Position entrance,
            Position exit,
            List<Terrain> terrain,
            List<Boolean> visible,
            List<Boolean> explored,
            List<RoomState> rooms) {
    }

    private record RoomState(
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

    private record MonsterState(
            MonsterType type,
            Position position,
            int hp,
            int maxHp,
            Monster.State state,
            List<EffectState> effects) {
    }

    private record NpcState(Npc.Role role, Position position) {
    }

    private record ItemPileState(Position position, List<ItemState> items) {
    }

    private record TrapState(Position position, Trap.Type type, boolean hidden) {
    }

    private record FireState(Position position, int turns) {
    }

    private record QuestState(Quest.Id id, Quest.State state, int progress) {
    }

    private record RunStatistics(
            Map<MonsterType, Integer> killsByType,
            int damageDealt,
            int damageTaken,
            int potionsDrunk,
            int scrollsRead,
            int goldCollected,
            int trapsTriggered,
            int bossesDefeated,
            String causeOfDeath) {
    }
}
