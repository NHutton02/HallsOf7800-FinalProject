package edu.towson.cosc442.halls7800.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class InventoryTest {

    @Test
    void matchingPotionsShareOneSlot() {
        Inventory pack = new Inventory(5);

        pack.add(new Potion(Potion.Kind.HEALING, 1));
        pack.add(new Potion(Potion.Kind.HEALING, 2));

        assertEquals(1, pack.size());
        assertEquals(3, pack.get(0).quantity());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 4})
    void invalidRemovalQuantityLeavesPackAndStackUnchanged(int count) {
        Inventory pack = new Inventory(1);
        Potion potion = new Potion(Potion.Kind.HEALING, 3);
        pack.add(potion);

        assertThrows(IllegalArgumentException.class, () -> pack.remove(potion, count));

        assertEquals(1, pack.size());
        assertTrue(pack.contains(potion));
        assertEquals(3, potion.quantity());
    }

    @Test
    void absentItemCannotBeRemovedAndDoesNotChangePack() {
        Inventory pack = new Inventory(1);
        Potion held = new Potion(Potion.Kind.HEALING, 2);
        Potion absent = new Potion(Potion.Kind.POISON, 1);
        pack.add(held);

        assertThrows(IllegalArgumentException.class, () -> pack.remove(absent, 1));

        assertEquals(1, pack.size());
        assertEquals(2, held.quantity());
        assertFalse(pack.contains(absent));
    }

    @Test
    void oneSlotCapacityRejectsNonmatchingItemsButAllowsMatchingStack() {
        Inventory pack = new Inventory(1);
        Potion first = new Potion(Potion.Kind.HEALING, 2);
        Potion matching = new Potion(Potion.Kind.HEALING, 1);
        Potion different = new Potion(Potion.Kind.POISON, 1);

        assertTrue(pack.add(first));
        assertTrue(pack.isFull());
        assertTrue(pack.canAdd(matching));
        assertTrue(pack.add(matching));
        assertFalse(pack.canAdd(different));
        assertFalse(pack.add(different));

        assertEquals(1, pack.size());
        assertEquals(3, first.quantity());
        assertEquals(1, different.quantity());
    }

    @Test
    void maximumCapacityAndSlotLettersIncludeTheLastSupportedSlot() {
        Inventory pack = new Inventory(26);
        for (int i = 0; i < pack.capacity(); i++) {
            assertTrue(pack.add(new Weapon(Weapon.Kind.DAGGER, 0, true)));
        }

        assertTrue(pack.isFull());
        assertEquals(26, pack.size());
        assertEquals('z', Inventory.letterFor(25));
        assertEquals(25, Inventory.indexFor('z'));
        assertEquals('a', Inventory.letterFor(0));
        assertEquals(-1, Inventory.indexFor('['));
        assertNull(pack.get(-1));
        assertNull(pack.get(26));
        assertNotSame(pack.get(0), pack.get(25));
        assertThrows(IllegalArgumentException.class, () -> new Inventory(0));
        assertThrows(IllegalArgumentException.class, () -> new Inventory(27));
    }
}
