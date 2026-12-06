package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.DropCommand;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.PickUpCommand;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.quest.Quest.Id;
import edu.towson.cosc442.halls7800.quest.Quest.State;
import edu.towson.cosc442.halls7800.world.Position;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class QuestLogTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 5})
    void questItemCountIncludesEveryQuantityInAStack(int quantity) {
        Inventory inventory = new Inventory(2);
        if (quantity > 0) {
            inventory.add(new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, quantity));
        }

        assertEquals(quantity, QuestLog.countQuestItems(inventory, QuestItem.Kind.REQUIREMENTS_PAGE));
    }

    @Test
    void questItemCountsExcludeOtherKindsAndTrackPickupSplitAndDrop() {
        GameSession game = newGame();
        Quest quest = game.quests().get(Id.LOST_REQUIREMENTS);
        quest.start();
        game.placeItem(game.player().position(), new QuestItem(QuestItem.Kind.DIPLOMA, 1));
        game.placeItem(game.player().position(), new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 3));
        game.player().inventory().add(new QuestItem(QuestItem.Kind.DIPLOMA, 1));

        assertTrue(game.submit(new PickUpCommand()).performed());

        Item carried = game.player().inventory().ofType(QuestItem.class).stream()
                .filter(item -> item.kind() == QuestItem.Kind.REQUIREMENTS_PAGE)
                .findFirst()
                .orElseThrow();
        assertEquals(3, quest.progress());
        assertEquals(State.READY, quest.state());
        assertEquals(1, QuestLog.countQuestItems(game.player().inventory(), QuestItem.Kind.DIPLOMA));

        Item split = game.player().inventory().remove(carried, 1);
        game.quests().update(game);
        assertEquals(2, quest.progress());
        assertEquals(State.ACTIVE, quest.state());
        assertTrue(game.player().inventory().add(split));
        game.quests().update(game);
        assertEquals(3, quest.progress());
        assertEquals(State.READY, quest.state());

        int slot = game.player().inventory().indexOf(carried);
        assertTrue(game.submit(new DropCommand(slot)).performed());
        assertEquals(0, quest.progress());
        assertEquals(State.ACTIVE, quest.state());
    }

    @Test
    void archivistCompletesRequirementsQuestAndGrantsDocumentedReward() {
        GameSession game = newGame();
        game.player().inventory().add(new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 3));
        Npc archivist = new Npc(Npc.Role.ARCHIVIST, new Position(1, 1));
        int startingGold = game.player().gold();

        Conversations.talk(game, archivist);
        String reward = Conversations.talk(game, archivist);

        assertEquals(State.COMPLETED, game.quests().state(Id.LOST_REQUIREMENTS));
        assertEquals(startingGold + Conversations.REQUIREMENTS_GOLD, game.player().gold());
        assertEquals(0, QuestLog.countQuestItems(
                game.player().inventory(), QuestItem.Kind.REQUIREMENTS_PAGE));
        assertTrue(game.identification().isKnown(Scroll.Kind.REFACTORING));
        assertTrue(game.player().inventory().ofType(Scroll.class).stream()
                .anyMatch(scroll -> scroll.kind() == Scroll.Kind.REFACTORING));
        assertTrue(reward.contains("100 gold"));
    }

    @Test
    void translationQuestTracksFiveDistinctScrollKindsAndRewardsCompletion() {
        GameSession game = newGame();
        Npc scribe = new Npc(Npc.Role.SCRIBE, new Position(1, 1));
        Quest quest = game.quests().get(Id.TRANSLATION);
        Conversations.talk(game, scribe);
        int startingGold = game.player().gold();
        var kinds = Arrays.stream(Scroll.Kind.values())
                .filter(kind -> kind != Scroll.Kind.INTROSPECTION)
                .limit(5)
                .toList();
        assertEquals(5, kinds.size());

        assertEquals(0, quest.progress());
        assertEquals(State.ACTIVE, quest.state());
        for (int index = 0; index < kinds.size(); index++) {
            Scroll.Kind kind = kinds.get(index);
            assertTrue(game.identification().learn(kind));
            game.quests().update(game);

            assertEquals(index + 1, quest.progress());
            assertEquals(index == 4 ? State.READY : State.ACTIVE, quest.state());
            assertFalse(game.identification().learn(kind), "identifying a known kind is idempotent");
            game.quests().update(game);
            assertEquals(index + 1, quest.progress());
        }

        String reward = Conversations.talk(game, scribe);

        assertEquals(State.COMPLETED, quest.state());
        assertEquals(startingGold + Conversations.TRANSLATION_GOLD, game.player().gold());
        assertTrue(game.identification().isKnown(Scroll.Kind.INTROSPECTION));
        assertEquals(2, game.player().inventory().ofType(Scroll.class).stream()
                .filter(scroll -> scroll.kind() == Scroll.Kind.INTROSPECTION)
                .mapToInt(Scroll::quantity)
                .sum());
        assertTrue(reward.contains("Five scripts"));

        Conversations.talk(game, scribe);
        assertEquals(startingGold + Conversations.TRANSLATION_GOLD, game.player().gold(),
                "completed translation rewards are not granted again");
    }

    private static GameSession newGame() {
        return new GameSession(52L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"),
                "Tester");
    }
}
