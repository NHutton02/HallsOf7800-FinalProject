package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.util.RandomStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class JUnitWelcomeTest {

    private static final String EASTER_EGG = "Welcome, JUnit. May all your assertions pass.";

    @Test
    void exactJUnitNameAddsTheSpecialMessageAndKeepsTheOrdinaryWelcome() {
        GameSession session = newGame("JUnit");

        assertTrue(session.messages().all().stream().anyMatch(entry -> entry.text().equals(EASTER_EGG)));
        assertTrue(session.messages().all().stream()
                .anyMatch(entry -> entry.text().startsWith("You stand in the Atrium")));
        assertEquals(2, session.messages().size());
        assertEquals(0, session.turn());
        assertTrue(session.recording().isEmpty());
    }

    @ParameterizedTest
    @MethodSource("nonMatchingNames")
    void caseAndSpacingVariantsDoNotTriggerTheExactNameEasterEgg(String name) {
        GameSession session = newGame(name);

        assertFalse(session.messages().all().stream().anyMatch(entry -> entry.text().equals(EASTER_EGG)));
        assertEquals(1, session.messages().size());
        assertTrue(session.messages().lastText().startsWith("You stand in the Atrium"));
    }

    @Test
    void easterEggDoesNotChangeRandomnessStatisticsInventoryOrGameplay() {
        GameSession junit = newGame("JUnit");
        GameSession ordinary = newGame("Ada");

        for (RandomStream stream : RandomStream.values()) {
            assertEquals(ordinary.rng(stream).nextInt(100), junit.rng(stream).nextInt(100),
                    "the welcome message must not consume the " + stream + " random stream");
        }

        for (int turn = 0; turn < 3; turn++) {
            assertTrue(junit.submit(new WaitCommand()).performed());
            assertTrue(ordinary.submit(new WaitCommand()).performed());
        }

        assertEquals(ordinary.turn(), junit.turn());
        assertEquals(ordinary.player().position(), junit.player().position());
        assertEquals(ordinary.player().hp(), junit.player().hp());
        assertEquals(ordinary.player().maxHp(), junit.player().maxHp());
        assertEquals(ordinary.player().level(), junit.player().level());
        assertEquals(ordinary.player().experience(), junit.player().experience());
        assertEquals(ordinary.player().gold(), junit.player().gold());
        assertEquals(ordinary.player().satiety(), junit.player().satiety());
        assertEquals(ordinary.player().hunger(), junit.player().hunger());
        assertEquals(ordinary.player().inventory().items().stream()
                        .map(item -> item.name(ordinary.identification()) + ":" + item.quantity())
                        .toList(),
                junit.player().inventory().items().stream()
                        .map(item -> item.name(junit.identification()) + ":" + item.quantity())
                        .toList());
        assertEquals(ordinary.stats().killsByType(), junit.stats().killsByType());
        assertEquals(ordinary.stats().damageDealt(), junit.stats().damageDealt());
        assertEquals(ordinary.stats().damageTaken(), junit.stats().damageTaken());
        assertEquals(ordinary.stats().potionsDrunk(), junit.stats().potionsDrunk());
        assertEquals(ordinary.stats().scrollsRead(), junit.stats().scrollsRead());
        assertEquals(ordinary.stats().goldCollected(), junit.stats().goldCollected());
        assertEquals(ordinary.stats().trapsTriggered(), junit.stats().trapsTriggered());
        assertEquals(ordinary.stats().bossesDefeated(), junit.stats().bossesDefeated());
        assertEquals(ordinary.stats().causeOfDeath(), junit.stats().causeOfDeath());
        assertEquals(ordinary.recording(), junit.recording());
    }

    private static GameSession newGame(String name) {
        FixedFloorSource source = new FixedFloorSource()
                .add("Atrium", "########", "#@....>#", "########");
        return new GameSession(7800L, source, name);
    }

    private static Stream<String> nonMatchingNames() {
        return Stream.of("junit", "JUNIT", " JUnit", "JUnit ", "JUnit 5");
    }
}
