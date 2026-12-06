package edu.towson.cosc442.halls7800.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.util.SplitMixRng;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProgressionTest {

    @ParameterizedTest
    @CsvSource({"8,2", "20,3", "976,15"})
    void experienceThresholdsAdvanceAtDocumentedBoundaries(int threshold, int expectedLevel) {
        assertEquals(expectedLevel - 1, Experience.levelFor(threshold - 1));
        assertEquals(expectedLevel, Experience.levelFor(threshold));
    }

    @Test
    void experienceThresholdRejectsLevelsOutsideTheSupportedRange() {
        assertThrows(IllegalArgumentException.class, () -> Experience.thresholdFor(0));
        assertThrows(IllegalArgumentException.class, () -> Experience.thresholdFor(16));
    }

    @Test
    void levelingOffersAndGrantsOneOfTheDocumentedPerks() {
        Player player = new Player("Tester", new edu.towson.cosc442.halls7800.world.Position(1, 1));
        SplitMixRng rng = new SplitMixRng(7800L);
        int originalMaxHp = player.maxHp();

        List<String> levelMessages = player.gainExperience(Experience.thresholdFor(3), rng);

        assertEquals(3, player.level());
        assertEquals(originalMaxHp + 2 * Experience.HP_PER_LEVEL, player.maxHp());
        assertEquals(3, player.perkChoices().size());
        assertTrue(levelMessages.stream().anyMatch(message -> message.contains("level 3")));
        Perk selected = player.perkChoices().get(0);
        assertTrue(player.choosePerk(selected, rng));
        assertTrue(player.hasPerk(selected));
        assertFalse(player.choosePerk(selected, rng));
    }

    @Test
    void scoringIncludesExperienceGoldAndDifficultyMultiplier() {
        GameSession game = new GameSession(32L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"),
                "Tester");
        game.player().addExperience(10);
        game.stats().addGoldCollected(12);

        assertEquals((10 * ScoreCalculator.XP_POINTS + 12)
                        * game.difficulty().scorePercent() / 100,
                ScoreCalculator.score(game));
    }

    @Test
    void achievementCheckUnlocksKillAchievementOnlyOnce() {
        GameSession game = new GameSession(33L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"),
                "Tester");
        game.stats().recordKill(MonsterType.GIANT_RAT);

        game.achievements().check(game);
        game.achievements().check(game);

        assertTrue(game.achievements().earned().contains(Achievement.HELLO_WORLD));
        assertEquals(1, game.achievements().earned().stream()
                .filter(achievement -> achievement == Achievement.HELLO_WORLD)
                .count());
    }
}
