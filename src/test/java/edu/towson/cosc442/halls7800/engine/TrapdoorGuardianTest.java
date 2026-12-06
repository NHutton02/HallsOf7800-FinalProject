package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.gen.TutorialFloorSource;
import edu.towson.cosc442.halls7800.persist.RunRecord;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Trap;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrapdoorGuardianTest {

    private static final Position TRAPDOOR_POSITION = new Position(2, 1);
    private static final Position SNARE_POSITION = new Position(3, 1);

    @Test
    void livingGuardianPreventsTrapdoorDescentAndReplayPreservesTheOutcome() {
        GameSession original = new GameSession(61L, source(), "Tester");
        enterDepthOne(original);
        int hpBefore = original.player().hp();

        assertTrue(original.submit(new MoveCommand(Direction.EAST)).performed());

        assertEquals(1, original.depth(), "the guardian must seal trapdoor descent");
        assertEquals(TRAPDOOR_POSITION, original.player().position());
        assertEquals(hpBefore - 3, original.player().hp(), "the trapdoor still deals three damage");

        RunRecord record = RunRecord.of(original);
        GameSession replayed = replay(record);

        assertEquals(record.actions(), replayed.recording());
        assertEquals(observableState(original), observableState(replayed));
    }

    @Test
    void defeatedGuardianAllowsTrapdoorDescent() {
        GameSession session = new GameSession(61L, source(), "Tester");
        enterDepthOne(session);
        Monster guardian = session.livingBoss();
        assertNotNull(guardian);
        guardian.takeDamage(guardian.hp());
        int hpBefore = session.player().hp();

        assertTrue(session.submit(new MoveCommand(Direction.EAST)).performed());

        assertEquals(2, session.depth());
        assertEquals(session.floor().entrance(), session.player().position());
        assertEquals(hpBefore - 3, session.player().hp());
    }

    @Test
    void lethalTrapdoorDamageDoesNotChangeFloors() {
        GameSession session = new GameSession(61L, source(), "Tester");
        session.changeFloor(1);
        session.player().setPosition(TRAPDOOR_POSITION);
        session.player().takeDamage(session.player().hp() - 3);

        Traps.trigger(session, session.contents().trapAt(TRAPDOOR_POSITION));

        assertEquals(1, session.depth());
        assertEquals(0, session.player().hp());
        assertEquals(GamePhase.DEAD, session.phase());
    }

    @Test
    void deepestFloorTrapdoorRemainsJammed() {
        GameSession session = new GameSession(61L, source(), "Tester");
        session.changeFloor(2);
        session.player().setPosition(TRAPDOOR_POSITION);
        int hpBefore = session.player().hp();

        Traps.trigger(session, session.contents().trapAt(TRAPDOOR_POSITION));

        assertEquals(2, session.depth());
        assertEquals(hpBefore - 3, session.player().hp());
    }

    @Test
    void stairsTutorialAndUnrelatedTrapsKeepTheirExistingRules() {
        GameSession session = new GameSession(61L, source(), "Tester");
        enterDepthOne(session);
        session.player().setPosition(new Position(7, 1));
        assertFalse(session.submit(StairsCommand.descend()).performed());
        assertEquals(1, session.depth());

        session.player().setPosition(SNARE_POSITION);
        Traps.trigger(session, session.contents().trapAt(SNARE_POSITION));
        assertEquals(1, session.depth());
        assertEquals(2, session.player().effects().remaining(EffectType.STUNNED));

        GameSession tutorial = new GameSession(
                TutorialFloorSource.SEED, new TutorialFloorSource(), "Tester", Difficulty.FRESHMAN);
        Traps.trigger(tutorial, new Trap(Trap.Type.TRAPDOOR, true));
        assertEquals(0, tutorial.depth());
    }

    private static void enterDepthOne(GameSession session) {
        for (int step = 0; step < 6; step++) {
            assertTrue(session.submit(new MoveCommand(Direction.EAST)).performed());
        }
        assertEquals(new Position(7, 1), session.player().position());
        assertTrue(session.submit(StairsCommand.descend()).performed());
        assertEquals(1, session.depth());
    }

    private static FloorSource source() {
        FixedFloorSource layouts = new FixedFloorSource()
                .add("Atrium", "#########", "#@.....>#", "#########")
                .add("Undercroft", "#########", "#<.....>#", "#########")
                .add("Floor Two", "#########", "#<.....>#", "#########")
                .add("Floor Three", "#########", "#<.....>#", "#########");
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
                    contents.addTrap(TRAPDOOR_POSITION, new Trap(Trap.Type.TRAPDOOR, true));
                    contents.addTrap(SNARE_POSITION, new Trap(Trap.Type.SNARE, true));
                    contents.addMonster(new Monster(
                            MonsterType.SPAGHETTI_HYDRA, new Position(5, 1), true));
                } else if (floor.depth() == 2) {
                    contents.addTrap(TRAPDOOR_POSITION, new Trap(Trap.Type.TRAPDOOR, true));
                }
                return contents;
            }
        };
    }

    private static GameSession replay(RunRecord record) {
        GameSession session = new GameSession(record.seed(), source(), record.playerName(), record.difficulty());
        for (String token : record.actions()) {
            CommandCodec.apply(session, token);
        }
        return session;
    }

    private static List<Object> observableState(GameSession session) {
        Monster boss = session.livingBoss();
        Trap trap = session.contents().trapAt(TRAPDOOR_POSITION);
        List<Object> state = new ArrayList<>();
        state.add(session.depth());
        state.add(session.player().position());
        state.add(session.player().hp());
        state.add(session.turn());
        state.add(session.scheduler().now());
        state.add(session.player().effects().active());
        state.add(boss == null ? null : List.of(boss.position(), boss.hp(), boss.state()));
        state.add(trap == null ? null : List.of(trap.type(), trap.isHidden()));
        return state;
    }
}
