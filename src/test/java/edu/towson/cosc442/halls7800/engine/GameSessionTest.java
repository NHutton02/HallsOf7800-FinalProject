package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class GameSessionTest {

    private static final class CountingActor extends Actor {
        private final int cost;
        private int actions;

        CountingActor(int cost) {
            this.cost = cost;
        }

        @Override
        protected int act(GameSession session) {
            actions++;
            return cost;
        }
    }

    private GameSession game;

    @BeforeEach
    void setUp() {
        FixedFloorSource source = new FixedFloorSource()
                .add("Hub",
                        "#######",
                        "#@.+.>#",
                        "#######")
                .add("Below",
                        "#####",
                        "#<..#",
                        "#####");
        game = new GameSession(1L, source, "Tester");
    }

    @Test
    void movingIntoOpenFloorTakesATurn() {
        CommandResult result = game.submit(new MoveCommand(Direction.EAST));

        assertTrue(result.performed());
        assertEquals(100, result.timeCost());
        assertEquals(new Position(2, 1), game.player().position());
        assertEquals(1, game.turn());
        assertEquals(100, game.scheduler().now());
    }

    @Test
    void waitingConsumesOneNormalActionAndAdvancesSchedulerTime() {
        CommandResult result = game.submit(new WaitCommand());

        assertTrue(result.performed());
        assertEquals(100, result.timeCost());
        assertEquals(1, game.turn());
        assertEquals(100, game.scheduler().now());
    }

    @Test
    void walkingIntoAClosedDoorOpensIt() {
        game.submit(new MoveCommand(Direction.EAST));
        game.submit(new MoveCommand(Direction.EAST));

        assertEquals(Terrain.DOOR_OPEN, game.floor().terrainAt(new Position(3, 1)));
        assertEquals(new Position(2, 1), game.player().position());
    }

    @Test
    void blockedMovementIsRejectedWithoutChangingGameplayState() {
        assertRejectedWithoutStateChanges(new MoveCommand(Direction.NORTH));
    }

    @Test
    void stairsCommandIsRejectedAwayFromStairsWithoutChangingGameplayState() {
        assertRejectedWithoutStateChanges(StairsCommand.descend());
    }

    @Test
    void emptyPickupIsRejectedWithoutChangingGameplayState() {
        assertRejectedWithoutStateChanges(new PickUpCommand());
    }

    @ParameterizedTest
    @MethodSource("speedEffectCases")
    void hasteAndSlowAdjustActionCostAndActorScheduling(
            EffectType effect, int expectedCost, int expectedActorActions) {
        CountingActor actor = new CountingActor(100);
        game.scheduler().add(actor, 1);
        game.player().applyEffect(effect, 4, 0);

        CommandResult result = game.submit(new WaitCommand());

        assertTrue(result.performed());
        assertEquals(expectedCost, result.timeCost());
        assertEquals(expectedActorActions, actor.actions);
        assertEquals(expectedCost, game.scheduler().now());
        assertEquals(3, game.player().effects().remaining(effect));
    }

    @ParameterizedTest
    @MethodSource("speedEffectExpirationCases")
    void oneTurnSpeedEffectAppliesToItsFinalActionThenExpires(
            EffectType effect, int finalActionCost) {
        game.player().applyEffect(effect, 1, 0);

        CommandResult finalEffectTurn = game.submit(new WaitCommand());

        assertEquals(finalActionCost, finalEffectTurn.timeCost());
        assertFalse(game.player().effects().has(effect));
        assertEquals(finalActionCost, game.scheduler().now());

        CommandResult normalTurn = game.submit(new WaitCommand());

        assertEquals(100, normalTurn.timeCost());
        assertEquals(finalActionCost + 100, game.scheduler().now());
    }

    @Test
    void stunnedSubmissionsSuppressTheRequestedActionWhileTurnsAndEffectsAdvance() {
        CountingActor actor = new CountingActor(100);
        game.scheduler().add(actor, 1);
        int recordingStart = game.recording().size();
        game.player().applyEffect(EffectType.STUNNED, 2, 0);
        Position start = game.player().position();

        CommandResult firstStunnedTurn = game.submit(new MoveCommand(Direction.EAST));

        assertTrue(firstStunnedTurn.performed());
        assertEquals(100, firstStunnedTurn.timeCost());
        assertEquals(start, game.player().position());
        assertEquals(1, game.turn());
        assertEquals(1, game.player().effects().remaining(EffectType.STUNNED));
        assertEquals(1, actor.actions);
        assertEquals(100, game.scheduler().now());

        game.submit(new MoveCommand(Direction.EAST));

        assertEquals(start, game.player().position());
        assertEquals(2, game.turn());
        assertFalse(game.player().effects().has(EffectType.STUNNED));
        assertEquals(2, actor.actions);
        assertEquals(List.of("M:EAST", "M:EAST"),
                game.recording().subList(recordingStart, game.recording().size()));

        CommandResult afterStun = game.submit(new MoveCommand(Direction.EAST));

        assertTrue(afterStun.performed());
        assertEquals(new Position(2, 1), game.player().position());
        assertEquals(3, game.turn());
        assertEquals(List.of("M:EAST", "M:EAST", "M:EAST"),
                game.recording().subList(recordingStart, game.recording().size()));
    }

    @Test
    void stairsTransitionsPreservePlayerAndPreviouslyVisitedFloorState() {
        FixedFloorSource source = new FixedFloorSource()
                .add("Hub", "#####", "#@.>#", "#####")
                .add("Below", "#####", "#<..#", "#####");
        GameSession session = new GameSession(12L, source, "Tester");
        Potion carried = new Potion(Potion.Kind.HEALING, 2);
        Potion onHubFloor = new Potion(Potion.Kind.HASTE, 1);
        session.player().inventory().add(carried);
        List<Item> inventoryBefore = List.copyOf(session.player().inventory().items());
        List<Integer> inventoryQuantitiesBefore = inventoryBefore.stream().map(Item::quantity).toList();
        session.placeItem(new Position(2, 1), onHubFloor);
        session.player().applyEffect(EffectType.HASTED, 10, 0);
        int hp = session.player().hp();

        CommandResult move = session.submit(new MoveCommand(Direction.EAST));
        CommandResult reachStairs = session.submit(new MoveCommand(Direction.EAST));
        CommandResult descend = session.submit(StairsCommand.descend());

        assertEquals(50, move.timeCost());
        assertEquals(50, reachStairs.timeCost());
        assertEquals(50, descend.timeCost());
        assertEquals(1, session.depth());
        assertEquals(new Position(1, 1), session.player().position());
        assertEquals(3, session.turn());

        CommandResult ascend = session.submit(StairsCommand.ascend());

        assertEquals(50, ascend.timeCost());
        assertEquals(0, session.depth());
        assertEquals(new Position(3, 1), session.player().position());
        assertEquals(4, session.turn());
        assertEquals(200, session.scheduler().now());
        assertEquals(hp, session.player().hp());
        assertEquals(inventoryBefore, session.player().inventory().items());
        assertEquals(inventoryQuantitiesBefore,
                session.player().inventory().items().stream().map(Item::quantity).toList());
        assertEquals(6, session.player().effects().remaining(EffectType.HASTED));
        assertSame(onHubFloor, session.itemsAt(new Position(2, 1)).get(0));
    }

    @Test
    void changingFloorsRemovesAndReschedulesThatFloorsMonsters() {
        GameSession session = new GameSession(12L, transitionSource(), "Tester");
        Monster resident = new Monster(MonsterType.TRAINING_DUMMY, new Position(5, 1), true);
        session.addMonster(resident);
        assertTrue(session.scheduler().contains(resident));

        session.changeFloor(1);

        assertFalse(session.scheduler().contains(resident));
        assertTrue(session.contents().monsters().isEmpty());

        session.changeFloor(0);

        assertTrue(session.scheduler().contains(resident));
        assertTrue(session.contents().monsters().contains(resident));
    }

    @Test
    void descendingAwayFromStairsIsRejectedWithoutChangingGameplayState() {
        GameSession session = new GameSession(12L, transitionSource(), "Tester");
        int hp = session.player().hp();
        List<Item> inventory = List.copyOf(session.player().inventory().items());

        CommandResult result = session.submit(StairsCommand.descend());

        assertFalse(result.performed());
        assertEquals(0, result.timeCost());
        assertEquals(0, session.depth());
        assertEquals(0, session.turn());
        assertEquals(0, session.scheduler().now());
        assertEquals(hp, session.player().hp());
        assertEquals(new Position(1, 1), session.player().position());
        assertEquals(inventory, session.player().inventory().items());
    }

    private void assertRejectedWithoutStateChanges(Command command) {
        Position position = game.player().position();
        int hp = game.player().hp();
        int depth = game.depth();
        int turn = game.turn();
        long schedulerTime = game.scheduler().now();
        List<Item> items = List.copyOf(game.player().inventory().items());
        List<Integer> quantities = items.stream().map(Item::quantity).toList();

        CommandResult result = game.submit(command);

        assertFalse(result.performed());
        assertEquals(0, result.timeCost());
        assertEquals(position, game.player().position());
        assertEquals(hp, game.player().hp());
        assertEquals(depth, game.depth());
        assertEquals(turn, game.turn());
        assertEquals(schedulerTime, game.scheduler().now());
        assertEquals(items, game.player().inventory().items());
        assertEquals(quantities, game.player().inventory().items().stream().map(Item::quantity).toList());
    }

    private static Stream<Arguments> speedEffectCases() {
        return Stream.of(
                Arguments.of(EffectType.HASTED, 50, 1),
                Arguments.of(EffectType.SLOWED, 200, 2));
    }

    private static Stream<Arguments> speedEffectExpirationCases() {
        return Stream.of(
                Arguments.of(EffectType.HASTED, 50),
                Arguments.of(EffectType.SLOWED, 200));
    }

    private static FixedFloorSource transitionSource() {
        return new FixedFloorSource()
                .add("Hub", "########", "#@....>#", "########")
                .add("Below", "########", "#<....>#", "########");
    }
}
