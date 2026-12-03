package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TurnSchedulerTest {

    /** An actor that counts its actions and always spends the same amount of time. */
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

    private static final class OneShotActor extends Actor {
        private final String name;
        private final List<String> order;
        private boolean acted;

        OneShotActor(String name, List<String> order) {
            this.name = name;
            this.order = order;
        }

        @Override
        protected int act(GameSession session) {
            order.add(name);
            acted = true;
            return 1;
        }

        @Override
        public boolean isActive() {
            return !acted;
        }
    }

    @Test
    void fasterActorActsMoreOften() {
        GameSession game = new GameSession(1L, new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        CountingActor fast = new CountingActor(50);
        CountingActor normal = new CountingActor(100);
        game.scheduler().add(fast, 1);
        game.scheduler().add(normal, 1);

        for (int i = 0; i < 4; i++) {
            game.submit(new WaitCommand());
        }

        assertEquals(8, fast.actions);
        assertEquals(4, normal.actions);
    }

    @Test
    void earliestActorsActFirstAndEqualTicksUseInsertionOrder() {
        GameSession game = newGame();
        TurnScheduler scheduler = game.scheduler();
        Actor player = game.player();
        List<String> order = new ArrayList<>();
        OneShotActor firstTie = new OneShotActor("first-tie", order);
        OneShotActor earliest = new OneShotActor("earliest", order);
        OneShotActor secondTie = new OneShotActor("second-tie", order);

        scheduler.add(firstTie, 5);
        scheduler.add(earliest, 1);
        scheduler.add(secondTie, 5);
        scheduler.reschedule(player, 20);

        assertSame(earliest, scheduler.peekNext());
        scheduler.runUntil(player, game);

        assertEquals(List.of("earliest", "first-tie", "second-tie"), order);
        assertSame(player, scheduler.peekNext());
    }

    @Test
    void addingAndRemovingActorsHonorsMembershipAndDelayContracts() {
        TurnScheduler scheduler = newGame().scheduler();
        CountingActor actor = new CountingActor(10);

        scheduler.add(actor, 0);

        assertTrue(scheduler.contains(actor));
        assertEquals(0, actor.nextTurn());
        assertThrows(IllegalStateException.class, () -> scheduler.add(actor, 0));
        assertThrows(IllegalArgumentException.class, () -> scheduler.add(new CountingActor(10), -1));
        assertTrue(scheduler.remove(actor));
        assertFalse(scheduler.contains(actor));
        assertFalse(scheduler.remove(actor));
    }

    @Test
    void delayAndSpendAdvanceAnActorsScheduledTimeAndRejectInvalidAmounts() {
        TurnScheduler scheduler = newGame().scheduler();
        CountingActor actor = new CountingActor(10);
        scheduler.add(actor, 4);

        scheduler.delay(actor, 0);
        assertEquals(4, actor.nextTurn());
        scheduler.delay(actor, 3);
        assertEquals(7, actor.nextTurn());
        scheduler.spend(actor, 5);
        assertEquals(12, actor.nextTurn());

        assertThrows(IllegalArgumentException.class, () -> scheduler.delay(actor, -1));
        assertThrows(IllegalArgumentException.class, () -> scheduler.spend(actor, 0));
        assertThrows(IllegalArgumentException.class, () -> scheduler.spend(actor, -1));
    }

    @Test
    void rescheduleUsesCurrentClockAndClearExceptKeepsOnlyTheRequestedActor() {
        GameSession game = newGame();
        TurnScheduler scheduler = game.scheduler();
        Actor player = game.player();
        CountingActor retained = new CountingActor(10);
        CountingActor removed = new CountingActor(10);

        scheduler.spend(player, 12);
        scheduler.runUntil(player, game);
        assertEquals(12, scheduler.now());

        scheduler.add(retained, 4);
        scheduler.add(removed, 8);
        scheduler.reschedule(retained, 3);
        assertEquals(15, retained.nextTurn());
        scheduler.clearExcept(retained);

        assertTrue(scheduler.contains(retained));
        assertFalse(scheduler.contains(player));
        assertFalse(scheduler.contains(removed));
        assertThrows(IllegalStateException.class, () -> scheduler.reschedule(removed, 1));

        scheduler.clearExcept(null);
        assertTrue(scheduler.actors().isEmpty());
    }

    private static GameSession newGame() {
        return new GameSession(1L, new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
    }
}
