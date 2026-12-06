package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.engine.Command;
import edu.towson.cosc442.halls7800.engine.CommandCodec;
import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.MoveCommand;
import edu.towson.cosc442.halls7800.engine.SearchCommand;
import edu.towson.cosc442.halls7800.engine.WaitCommand;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.gen.GameFactory;
import edu.towson.cosc442.halls7800.quest.Shop;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Pathfinder;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Trap;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReplayRunnerTest {

    @TempDir
    private Path temporaryDirectory;

    @Test
    void savedRecordReplaysToTheSameState() {
        GameSession original = GameFactory.newGame(2024L, "Ada", Difficulty.GRADUATE);
        for (int i = 0; i < 5; i++) {
            original.submit(new MoveCommand(Direction.EAST));
            original.submit(new SearchCommand());
            original.submit(new WaitCommand());
        }

        RunRecord saved = RunRecord.parse(RunRecord.of(original).toText());
        GameSession restored = ReplayRunner.replay(saved);

        assertEquals(original.turn(), restored.turn());
        assertEquals(original.player().position(), restored.player().position());
        assertEquals(original.render(), restored.render());
    }

    @Test
    void temporarySaveReplaysARecordedFloorRoundTrip() {
        GameSession original = GameFactory.newGame(61L, "Ada", Difficulty.GRADUATE);
        for (String token : floorRoundTripActions()) {
            Command command = CommandCodec.decode(token);
            assertNotNull(command);
            assertTrue(original.submit(command).performed(), "fixed-seed action must be accepted: " + token);
        }

        SaveStore store = new SaveStore(temporaryDirectory.resolve("saves"));
        store.saveRun(RunRecord.of(original));
        RunRecord saved = store.loadRun().orElseThrow();
        GameSession restored = ReplayRunner.replay(saved);

        assertEquals(RunRecord.of(original), saved);
        assertEquals(ReplayPropertyTest.stateOf(original), ReplayPropertyTest.stateOf(restored));
    }

    @Test
    void recordedShopSaleReplaysItsInventoryAndGoldChanges() {
        GameSession original = GameFactory.newGame(61L, "Ada", Difficulty.GRADUATE);
        walkIntoTinkerer(original);
        int turnAtShop = original.turn();
        List<String> stockBeforeSale = shopStockOf(original);
        String sale = original.sell(2);
        assertTrue(sale.startsWith("You sell"));
        RunRecord record = RunRecord.of(original);
        assertEquals(1, Collections.frequency(record.actions(), "SELL:2"));
        assertEquals("SELL:2", record.actions().get(record.actions().size() - 1));

        GameSession restored = ReplayRunner.replay(record);

        ReplayPropertyTest.StateSnapshot expected = ReplayPropertyTest.stateOf(original);
        ReplayPropertyTest.StateSnapshot actual = ReplayPropertyTest.stateOf(restored);
        assertAll("shop sale replay",
                () -> assertEquals(expected.gold(), actual.gold(), "gold must match after replay"),
                () -> assertEquals(expected.inventory(), actual.inventory(), "inventory must match after replay"),
                () -> assertEquals(turnAtShop, original.turn(), "shop transactions must not advance turns"),
                () -> assertEquals(stockBeforeSale.size() + 1, original.shop().stock().size()),
                () -> assertEquals(shopStockOf(original), shopStockOf(restored)),
                () -> assertEquals(original.isShopOpen(), restored.isShopOpen()),
                () -> assertEquals(record.actions(), restored.recording(),
                        "the recorded sale must be replayed exactly once"));
    }

    @Test
    void recordedShopPurchaseReplaysStockInventoryAndGoldChanges() {
        GameSession original = GameFactory.newGame(61L, "Ada", Difficulty.GRADUATE);
        walkIntoTinkerer(original);
        int turnAtShop = original.turn();

        assertTrue(original.sell(2).startsWith("You sell"));
        assertTrue(original.sell(2).startsWith("You sell"));
        assertTrue(original.sell(2).startsWith("You sell"));
        int goldBeforePurchase = original.player().gold();
        int purchaseIndex = 5;
        int purchasePrice = Shop.buyPrice(original.shop().stock().get(purchaseIndex));
        assertTrue(goldBeforePurchase >= purchasePrice, "selling starting consumables funds this purchase");

        String purchase = original.buy(purchaseIndex);
        assertTrue(purchase.startsWith("You buy"));
        RunRecord record = RunRecord.of(original);
        assertEquals(3, Collections.frequency(record.actions(), "SELL:2"));
        assertEquals(1, Collections.frequency(record.actions(), "BUY:" + purchaseIndex));

        GameSession restored = ReplayRunner.replay(record);
        ReplayPropertyTest.StateSnapshot expected = ReplayPropertyTest.stateOf(original);
        ReplayPropertyTest.StateSnapshot actual = ReplayPropertyTest.stateOf(restored);
        assertAll("shop purchase replay",
                () -> assertEquals(expected.gold(), actual.gold(), "gold must match after replay"),
                () -> assertEquals(expected.inventory(), actual.inventory(), "inventory must match after replay"),
                () -> assertEquals(turnAtShop, original.turn(), "shop transactions must not advance turns"),
                () -> assertEquals(shopStockOf(original), shopStockOf(restored)),
                () -> assertEquals(original.isShopOpen(), restored.isShopOpen()),
                () -> assertEquals(record.actions(), restored.recording(),
                        "each transaction must be recorded exactly once"));
    }

    @Test
    void shopTransactionsRemainRestrictedUntilTinkererInteraction() {
        GameSession session = GameFactory.newGame(61L, "Ada", Difficulty.GRADUATE);
        ReplayPropertyTest.StateSnapshot before = ReplayPropertyTest.stateOf(session);

        assertEquals("The shop is closed.", session.buy(0));
        assertEquals("The shop is closed.", session.sell(2));

        assertAll("closed shop",
                () -> assertFalse(session.isShopOpen()),
                () -> assertEquals(before, ReplayPropertyTest.stateOf(session)),
                () -> assertTrue(session.recording().isEmpty()));
    }

    @Test
    void stunnedMovementAndTurnAdvancementReplayFromTheSeededSnare() {
        GameSession original = GameFactory.newGame(61L, "Ada", Difficulty.GRADUATE);
        List<String> setupActions = new ArrayList<>(floorRoundTripActions().subList(0, 13));
        setupActions.add("S:D");
        for (String token : setupActions) {
            Command command = CommandCodec.decode(token);
            assertNotNull(command);
            assertTrue(original.submit(command).performed(), "setup action must succeed: " + token);
        }

        Position snarePosition = new Position(36, 16);
        Trap snare = original.contents().trapAt(snarePosition);
        assertNotNull(snare);
        assertEquals(Trap.Type.SNARE, snare.type());
        int snareApproachTurns = 0;
        while (!original.player().position().equals(snarePosition) && snareApproachTurns < 100) {
            List<Position> path = Pathfinder.findPath(
                    original.floor(),
                    original.player().position(),
                    snarePosition,
                    true,
                    position -> original.monsterAt(position) != null
                            || (original.contents().trapAt(position) != null
                                    && !position.equals(snarePosition)));
            assertFalse(path.isEmpty(), "seed 61's snare must remain reachable");
            Position next = path.get(0);
            Direction direction = Direction.toward(original.player().position(), next).orElseThrow();
            assertTrue(original.submit(new MoveCommand(direction)).performed());
            snareApproachTurns++;
        }

        assertTrue(snareApproachTurns < 100, "the deterministic route must reach the seeded snare");
        assertEquals(20, snareApproachTurns, "seed 61's confirmed route uses 20 movement commands");
        assertEquals(34, original.turn());
        assertEquals(snarePosition, original.player().position());
        assertTrue(original.player().effects().has(EffectType.STUNNED));
        assertEquals(1, effectRemaining(original, EffectType.STUNNED));
        SaveStore store = new SaveStore(temporaryDirectory.resolve("stunned-save"));
        store.saveRun(RunRecord.of(original));
        GameSession resumedWhileStunned = ReplayRunner.replay(store.loadRun().orElseThrow());
        assertEquals(ReplayPropertyTest.stateOf(original), ReplayPropertyTest.stateOf(resumedWhileStunned),
                "a save taken while stunned must restore the remaining effect duration");

        Position beforeStunnedSubmission = original.player().position();
        Direction requestedDirection = java.util.Arrays.stream(Direction.values())
                .filter(direction -> {
                    Position target = beforeStunnedSubmission.step(direction);
                    return original.floor().canStep(beforeStunnedSubmission, direction, false)
                            && !original.isOccupied(target)
                            && original.contents().trapAt(target) == null;
                })
                .findFirst()
                .orElseThrow();
        int recordedActionsBeforeStun = original.recording().size();
        String requestedToken = new MoveCommand(requestedDirection).encode();

        assertTrue(original.submit(new MoveCommand(requestedDirection)).performed());
        assertEquals(beforeStunnedSubmission, original.player().position(),
                "the requested move is suppressed while stunned");
        assertFalse(original.player().effects().has(EffectType.STUNNED),
                "the stunned effect expires after the consumed turn");

        RunRecord record = RunRecord.of(original);
        store.saveRun(record);
        GameSession restored = ReplayRunner.replay(store.loadRun().orElseThrow());
        List<String> recordedStunnedActions =
                record.actions().subList(recordedActionsBeforeStun, record.actions().size());

        assertAll("stunned turn replay",
                () -> assertEquals(List.of(requestedToken), recordedStunnedActions,
                        "the suppressed submission must be represented exactly once"),
                () -> assertEquals(original.turn(), restored.turn()),
                () -> assertEquals(original.player().effects().active(), restored.player().effects().active()),
                () -> assertEquals(ReplayPropertyTest.stateOf(original), ReplayPropertyTest.stateOf(restored),
                        "replay must reproduce the consumed turn and effect expiration"));
    }

    private static List<String> floorRoundTripActions() {
        return List.of(
                "M:NORTH_EAST", "M:NORTH_EAST", "M:NORTH_EAST", "M:EAST",
                "M:NORTH_EAST", "M:NORTH_EAST", "M:NORTH_EAST", "M:NORTH_EAST",
                "M:EAST", "M:EAST", "M:EAST", "M:EAST", "M:EAST",
                "S:D", "S:U", "S:D");
    }

    private static void walkIntoTinkerer(GameSession session) {
        Npc tinkerer = session.contents().npcs().stream()
                .filter(npc -> npc.role() == Npc.Role.TINKERER)
                .findFirst()
                .orElseThrow();
        List<Position> path = Pathfinder.findPath(
                session.floor(), session.player().position(), tinkerer.position(), true, session::isOccupied);
        assertFalse(path.isEmpty(), "the Tinkerer must be reachable in the seeded Atrium");
        int movementCommands = 0;
        for (int step = 0; step < path.size() - 1; step++) {
            Position next = path.get(step);
            while (!session.player().position().equals(next) && movementCommands < 100) {
                Direction direction = Direction.toward(session.player().position(), next).orElseThrow();
                assertTrue(session.submit(new MoveCommand(direction)).performed());
                movementCommands++;
                assertTrue(session.player().position().equals(next)
                        || session.floor().terrainAt(next) == edu.towson.cosc442.halls7800.world.Terrain.DOOR_OPEN,
                        "the deterministic route can only pause to open a closed door");
            }
            assertTrue(movementCommands < 100, "the route to the Tinkerer must remain bounded");
            assertEquals(next, session.player().position());
        }

        Direction talkDirection = Direction.toward(session.player().position(), tinkerer.position()).orElseThrow();
        assertTrue(session.submit(new MoveCommand(talkDirection)).performed());
        assertTrue(session.isShopOpen(), "walking into the Tinkerer opens the shop");
    }

    private static List<String> shopStockOf(GameSession session) {
        return session.shop().stock().stream()
                .map(item -> item.getClass().getName() + ":" + item.name(session.identification())
                        + ":" + item.quantity() + ":" + item.value())
                .toList();
    }

    private static int effectRemaining(GameSession session, EffectType type) {
        return session.player().effects().active().stream()
                .filter(effect -> effect.type() == type)
                .mapToInt(effect -> effect.remaining())
                .findFirst()
                .orElse(0);
    }
}
