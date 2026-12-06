package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Armor;
import edu.towson.cosc442.halls7800.item.EquippableItem;
import edu.towson.cosc442.halls7800.item.Gold;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.quest.Quest;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ShrineAltarTest {

    private static final Position FIRST_ALTAR = new Position(3, 1);
    private static final Position SECOND_ALTAR = new Position(5, 1);

    @Test
    void dungeonAltarsStartWithThreeChargesWhileAtriumAndSanctumAltarsAreInert() {
        GameSession session = new GameSession(12L, floorsThroughDepthTen(), "Tester");

        assertFalse(session.hasPoweredAltarAt(new Position(2, 1)));
        assertEquals(0, session.altarChargesAt(new Position(2, 1)));

        for (int depth = 1; depth <= 9; depth++) {
            session.changeFloor(depth);
            assertTrue(session.floor().positionsOf(Terrain.ALTAR).size() >= 1);
            for (Position altar : session.floor().positionsOf(Terrain.ALTAR)) {
                assertTrue(session.hasPoweredAltarAt(altar), "floor " + depth + " altar should be powered");
                assertEquals(3, session.altarChargesAt(altar), "floor " + depth + " altar starts full");
            }
        }

        session.changeFloor(10);
        Position sanctumAltar = session.floor().positionsOf(Terrain.ALTAR).get(0);
        assertFalse(session.hasPoweredAltarAt(sanctumAltar));
        assertEquals(0, session.altarChargesAt(sanctumAltar));
    }

    @ParameterizedTest
    @MethodSource("unidentifiedEquipment")
    void altarRevealsEquipmentUpgradeAndExplicitCurseStatus(
            EquippableItem equipment, int expectedUpgrade, boolean expectedCursed) {
        GameSession session = atAltar();
        CommandResult result = drop(session, equipment);

        assertTrue(equipment.isKnown());
        assertEquals(expectedUpgrade, equipment.upgrade());
        assertEquals(2, session.altarChargesAt(FIRST_ALTAR));
        assertTrue(result.message().contains("The altar reveals"));
        assertTrue(result.message().contains(expectedCursed ? "it is cursed." : "it is not cursed."));
    }

    @ParameterizedTest
    @MethodSource("unidentifiedConsumables")
    void altarIdentifiesEntirePotionOrScrollKind(Item item) {
        GameSession session = atAltar();

        CommandResult result = drop(session, item);

        assertTrue(session.identification().isIdentified(item));
        assertEquals(2, session.altarChargesAt(FIRST_ALTAR));
        assertTrue(result.message().contains("The altar identifies"));
        assertTrue(result.message().contains(item.name(session.identification())));
    }

    @Test
    void knownCursedEquipmentUsesTwoChargesAndOneRemainingChargeIsInsufficient() {
        GameSession session = atAltar();
        Armor cursed = new Armor(Armor.Kind.LEATHER, -2, true);

        drop(session, new Potion(Potion.Kind.POISON, 1));
        drop(session, new Scroll(Scroll.Kind.INTROSPECTION, 1));
        assertEquals(1, session.altarChargesAt(FIRST_ALTAR));

        CommandResult result = drop(session, cursed);

        assertEquals(-2, cursed.upgrade());
        assertTrue(cursed.isCursed());
        assertEquals(1, session.altarChargesAt(FIRST_ALTAR));
        assertFalse(result.message().contains("lifts the curse"));

        GameSession fullyPowered = atAltar();
        Weapon knownCurse = new Weapon(Weapon.Kind.MACE, -1, true);
        drop(fullyPowered, new Potion(Potion.Kind.POISON, 1));
        assertEquals(2, fullyPowered.altarChargesAt(FIRST_ALTAR));
        CommandResult cleansed = drop(fullyPowered, knownCurse);

        assertEquals(0, knownCurse.upgrade());
        assertFalse(knownCurse.isCursed());
        assertEquals(0, fullyPowered.altarChargesAt(FIRST_ALTAR));
        assertTrue(cleansed.message().contains("sets its upgrade to +0"));
    }

    @Test
    void unidentifiedCursedEquipmentMustBeDroppedAgainBeforeCleansing() {
        GameSession session = atAltar();
        Weapon cursed = new Weapon(Weapon.Kind.SPEAR, -2, false);

        CommandResult identified = drop(session, cursed);

        assertTrue(cursed.isKnown());
        assertTrue(cursed.isCursed());
        assertEquals(-2, cursed.upgrade());
        assertEquals(2, session.altarChargesAt(FIRST_ALTAR));
        assertTrue(identified.message().contains("it is cursed."));

        assertTrue(session.submit(new PickUpCommand()).performed());
        CommandResult cleansed = drop(session, cursed);

        assertEquals(0, cursed.upgrade());
        assertEquals(0, session.altarChargesAt(FIRST_ALTAR));
        assertTrue(cleansed.message().contains("sets its upgrade to +0"));
    }

    @Test
    void threeChargesAreConsumedIndividuallyAndDormantAltarsDoNotIdentify() {
        GameSession session = atAltar();
        Potion potion = new Potion(Potion.Kind.POISON, 1);
        Scroll scroll = new Scroll(Scroll.Kind.INTROSPECTION, 1);
        Armor armor = new Armor(Armor.Kind.LEATHER, 1, false);

        drop(session, potion);
        assertEquals(2, session.altarChargesAt(FIRST_ALTAR));
        drop(session, scroll);
        assertEquals(1, session.altarChargesAt(FIRST_ALTAR));
        drop(session, armor);

        assertEquals(0, session.altarChargesAt(FIRST_ALTAR));
        assertTrue(armor.isKnown());
        Scroll dormantScroll = new Scroll(Scroll.Kind.DOCUMENTATION, 1);
        CommandResult ordinaryDrop = drop(session, dormantScroll);

        assertFalse(session.identification().isKnown(Scroll.Kind.DOCUMENTATION));
        assertEquals(0, session.altarChargesAt(FIRST_ALTAR));
        assertFalse(ordinaryDrop.message().contains("The altar identifies"));
        assertTrue(session.contents().itemsAt(FIRST_ALTAR).contains(dormantScroll));
    }

    @Test
    void knownOrdinaryItemsGoldQuestItemsAndRejectedDropsDoNotSpendCharges() {
        GameSession session = atAltar();
        session.identification().learn(Potion.Kind.POISON);
        Item[] ordinaryItems = {
            new Weapon(Weapon.Kind.MACE, 0, true),
            new Potion(Potion.Kind.POISON, 1),
            new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 1)
        };

        for (Item item : ordinaryItems) {
            drop(session, item);
            assertEquals(3, session.altarChargesAt(FIRST_ALTAR));
        }
        session.placeItem(FIRST_ALTAR, new Gold(8));
        assertEquals(3, session.altarChargesAt(FIRST_ALTAR));

        int emptySlot = session.player().inventory().capacity() - 1;
        CommandResult rejected = session.submit(new DropCommand(emptySlot));
        assertFalse(rejected.performed());
        assertEquals(3, session.altarChargesAt(FIRST_ALTAR));

        Weapon equippedCurse = new Weapon(Weapon.Kind.RAPIER, -1, true);
        assertTrue(session.player().inventory().add(equippedCurse));
        session.player().setWeapon(equippedCurse);
        CommandResult cursedDrop = session.submit(
                new DropCommand(session.player().inventory().indexOf(equippedCurse)));

        assertFalse(cursedDrop.performed());
        assertEquals(3, session.altarChargesAt(FIRST_ALTAR));
        assertTrue(session.player().inventory().contains(equippedCurse));

        session.changeFloor(0);
        Position atriumAltar = new Position(2, 1);
        session.player().setPosition(atriumAltar);
        Potion inertPotion = new Potion(Potion.Kind.HASTE, 1);
        CommandResult inertDrop = drop(session, inertPotion);
        assertTrue(inertDrop.performed());
        assertFalse(session.identification().isKnown(Potion.Kind.HASTE));
        assertTrue(session.contents().itemsAt(atriumAltar).contains(inertPotion));

        session.changeFloor(10);
        Position sanctumAltar = session.floor().positionsOf(Terrain.ALTAR).get(0);
        session.player().setPosition(sanctumAltar);
        Scroll sanctumScroll = new Scroll(Scroll.Kind.DOCUMENTATION, 1);
        assertTrue(drop(session, sanctumScroll).performed());
        assertFalse(session.identification().isKnown(Scroll.Kind.DOCUMENTATION));
        assertTrue(session.contents().itemsAt(sanctumAltar).contains(sanctumScroll));
    }

    @Test
    void altarChargesAreIndependentAndRemainWhenLeavingAndReturningToTheFloor() {
        GameSession session = atAltar();
        drop(session, new Potion(Potion.Kind.POISON, 1));

        assertEquals(2, session.altarChargesAt(FIRST_ALTAR));
        assertEquals(3, session.altarChargesAt(SECOND_ALTAR));

        session.changeFloor(0);
        session.changeFloor(1);

        assertEquals(2, session.altarChargesAt(FIRST_ALTAR));
        assertEquals(3, session.altarChargesAt(SECOND_ALTAR));
    }

    @Test
    void shrineScrollIdentificationAdvancesLostInTranslation() {
        GameSession session = atAltar();
        session.quests().get(Quest.Id.TRANSLATION).start();

        drop(session, new Scroll(Scroll.Kind.CODE_REVIEW, 1));

        assertEquals(1, session.quests().get(Quest.Id.TRANSLATION).progress());
        assertEquals(Quest.State.ACTIVE, session.quests().get(Quest.Id.TRANSLATION).state());
    }

    @Test
    void lookModeReportsRemainingChargesDormancyAndInertAltars() {
        GameSession session = atAltar();
        session.refreshVisibility();

        assertTrue(Examiner.describe(session, FIRST_ALTAR).contains("3 charges remaining"));

        drop(session, new Potion(Potion.Kind.POISON, 1));
        assertTrue(Examiner.describe(session, FIRST_ALTAR).contains("2 charges remaining"));
        drop(session, new Scroll(Scroll.Kind.INTROSPECTION, 1));
        assertTrue(Examiner.describe(session, FIRST_ALTAR).contains("1 charge remaining"));
        drop(session, new Armor(Armor.Kind.LEATHER, 1, false));
        assertTrue(Examiner.describe(session, FIRST_ALTAR).contains("The altar is dormant."));

        session.changeFloor(0);
        Position atriumAltar = new Position(2, 1);
        session.player().setPosition(atriumAltar);
        session.refreshVisibility();
        assertTrue(Examiner.describe(session, atriumAltar).contains("The altar is inert."));
    }

    private static GameSession atAltar() {
        GameSession session = new GameSession(7800L, floorsThroughDepthTen(), "Tester");
        session.changeFloor(1);
        session.player().setPosition(FIRST_ALTAR);
        session.refreshVisibility();
        return session;
    }

    private static CommandResult drop(GameSession session, Item item) {
        assertTrue(session.player().inventory().add(item), "test item should fit in the pack");
        int slot = session.player().inventory().indexOf(item);
        assertTrue(slot >= 0, "test item should occupy a pack slot");
        return session.submit(new DropCommand(slot));
    }

    private static FixedFloorSource floorsThroughDepthTen() {
        FixedFloorSource source = new FixedFloorSource()
                .add("Atrium", "#########", "#@_...>.#", "#########");
        for (int depth = 1; depth <= 9; depth++) {
            source.add("Floor " + depth, "#########", "#<._._.>#", "#########");
        }
        return source.add("Sanctum", "#########", "#<._...>#", "#########");
    }

    private static Stream<Arguments> unidentifiedEquipment() {
        return Stream.of(
                Arguments.of(new Weapon(Weapon.Kind.LONGSWORD, 2, false), 2, false),
                Arguments.of(new Armor(Armor.Kind.LEATHER, -1, false), -1, true));
    }

    private static Stream<Arguments> unidentifiedConsumables() {
        return Stream.of(
                Arguments.of(new Potion(Potion.Kind.CONFUSION, 1)),
                Arguments.of(new Scroll(Scroll.Kind.REFACTORING, 1)));
    }
}
