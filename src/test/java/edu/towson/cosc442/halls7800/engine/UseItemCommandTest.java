package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Armor;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.Weapon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UseItemCommandTest {

    private GameSession game;

    @BeforeEach
    void setUp() {
        game = new GameSession(7L, new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
    }

    @Test
    void drinkingAnUnknownPotionIdentifiesIt() {
        Potion potion = new Potion(Potion.Kind.HASTE, 1);
        game.player().inventory().add(potion);
        int slot = game.player().inventory().indexOf(potion);
        assertFalse(game.identification().isKnown(Potion.Kind.HASTE));

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertTrue(result.performed());
        assertTrue(game.identification().isKnown(Potion.Kind.HASTE));
    }

    @Test
    void cursedEquippedWeaponCannotBeReplaced() {
        Weapon cursed = new Weapon(Weapon.Kind.MACE, -1, true);
        Weapon replacement = new Weapon(Weapon.Kind.RAPIER, 0, true);
        game.player().inventory().add(cursed);
        game.player().inventory().add(replacement);
        game.player().setWeapon(cursed);
        int replacementSlot = game.player().inventory().indexOf(replacement);

        CommandResult result = game.submit(new UseItemCommand(replacementSlot));

        assertFalse(result.performed());
        assertSame(cursed, game.player().weapon());
        assertTrue(game.player().inventory().contains(replacement));
    }

    @Test
    void cursedEquippedArmorCannotBeRemoved() {
        Armor cursed = new Armor(Armor.Kind.LEATHER, -1, true);
        game.player().inventory().add(cursed);
        game.player().setWornArmor(cursed);
        int armorSlot = game.player().inventory().indexOf(cursed);

        CommandResult result = game.submit(new UseItemCommand(armorSlot));

        assertFalse(result.performed());
        assertSame(cursed, game.player().wornArmor());
        assertTrue(game.player().inventory().contains(cursed));
    }
}
