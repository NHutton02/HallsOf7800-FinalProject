package edu.towson.cosc442.halls7800.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Provide;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class InventoryPropertyTest {

    @Property(tries = 100, seed = "7800")
    void stackingConservesQuantity(
            @ForAll("stackableKinds") StackableKind kind,
            @ForAll @IntRange(min = 1, max = 1_000) int firstQuantity,
            @ForAll @IntRange(min = 1, max = 1_000) int addedQuantity) {
        Inventory inventory = new Inventory(2);
        Item first = kind.create(firstQuantity);
        Item added = kind.create(addedQuantity);

        assertTrue(inventory.add(first));
        int occupiedSlotsBeforeMerge = inventory.size();
        assertTrue(inventory.add(added));

        assertEquals(occupiedSlotsBeforeMerge, inventory.size());
        assertEquals(1, inventory.size());
        assertEquals(firstQuantity + addedQuantity, inventory.get(0).quantity());
        assertTrue(kind.matches(inventory.get(0)));
    }

    @Property(tries = 100, seed = "7800")
    void matchingStackCanBeAddedAtFullCapacity(
            @ForAll("stackableKinds") StackableKind kind,
            @ForAll @IntRange(min = 1, max = 26) int capacity,
            @ForAll @IntRange(min = 1, max = 1_000) int firstQuantity,
            @ForAll @IntRange(min = 1, max = 1_000) int addedQuantity) {
        Inventory inventory = new Inventory(capacity);
        Item first = kind.create(firstQuantity);
        Item added = kind.create(addedQuantity);
        List<Item> unrelated = new ArrayList<>();

        assertTrue(inventory.add(first));
        for (int slot = 1; slot < capacity; slot++) {
            Item filler = new Weapon(Weapon.Kind.DAGGER, 0, false);
            assertTrue(inventory.add(filler));
            unrelated.add(filler);
        }

        assertTrue(inventory.isFull());
        assertTrue(inventory.canAdd(added));
        assertTrue(inventory.add(added));

        assertEquals(capacity, inventory.capacity());
        assertEquals(capacity, inventory.size());
        assertEquals(firstQuantity + addedQuantity, stackQuantity(inventory, kind));
        for (int i = 0; i < unrelated.size(); i++) {
            assertSame(unrelated.get(i), inventory.get(i + 1));
        }
    }

    @Property(tries = 100, seed = "7800")
    void unsuccessfulInsertionPreservesInventoryState(
            @ForAll @IntRange(min = 1, max = 26) int capacity,
            @ForAll @IntRange(min = 1, max = 1_000) int candidateQuantity) {
        Inventory inventory = new Inventory(capacity);
        for (int slot = 0; slot < capacity; slot++) {
            assertTrue(inventory.add(new Weapon(Weapon.Kind.DAGGER, 0, false)));
        }

        List<Item> originalItems = new ArrayList<>(inventory.items());
        List<Integer> originalQuantities = originalItems.stream().map(Item::quantity).toList();
        Item candidate = new Potion(Potion.Kind.HEALING, candidateQuantity);

        assertTrue(inventory.isFull());
        assertFalse(inventory.canAdd(candidate));
        assertFalse(inventory.add(candidate));

        assertEquals(capacity, inventory.size());
        assertEquals(capacity, inventory.capacity());
        assertEquals(originalItems, inventory.items());
        for (int i = 0; i < originalItems.size(); i++) {
            assertSame(originalItems.get(i), inventory.get(i));
            assertEquals(originalQuantities.get(i).intValue(), inventory.get(i).quantity());
        }
        assertEquals(candidateQuantity, candidate.quantity());
    }

    @Property(tries = 100, seed = "7800")
    void removalAndSplittingConserveQuantity(
            @ForAll("stackableKinds") StackableKind kind,
            @ForAll("validRemovalCases") RemovalCase removal) {
        Inventory inventory = new Inventory(2);
        Item original = kind.create(removal.totalQuantity());
        Item unrelated = new Weapon(Weapon.Kind.DAGGER, 0, false);
        assertTrue(inventory.add(original));
        assertTrue(inventory.add(unrelated));

        Item removed = inventory.remove(original, removal.removeQuantity());
        int remainingQuantity = inventory.contains(original) ? original.quantity() : 0;

        assertEquals(removal.totalQuantity(), removed.quantity() + remainingQuantity);
        assertEquals(removal.removeQuantity(), removed.quantity());
        assertTrue(kind.matches(removed));
        if (removal.removeQuantity() == removal.totalQuantity()) {
            assertFalse(inventory.contains(original));
            assertEquals(1, inventory.size());
            assertSame(unrelated, inventory.get(0));
        } else {
            assertTrue(inventory.contains(original));
            assertEquals(removal.totalQuantity() - removal.removeQuantity(), original.quantity());
            assertTrue(kind.matches(original));
            assertEquals(2, inventory.size());
            assertSame(unrelated, inventory.get(1));
        }
    }

    @Provide
    Arbitrary<StackableKind> stackableKinds() {
        return Arbitraries.of(StackableKind.values());
    }

    @Provide
    Arbitrary<RemovalCase> validRemovalCases() {
        return Arbitraries.integers().between(1, 1_000)
                .flatMap(total -> Arbitraries.integers().between(1, total)
                        .map(remove -> new RemovalCase(total, remove)));
    }

    private static int stackQuantity(Inventory inventory, StackableKind kind) {
        return inventory.items().stream()
                .filter(kind::matches)
                .mapToInt(Item::quantity)
                .sum();
    }

    private record RemovalCase(int totalQuantity, int removeQuantity) {
    }

    private enum StackableKind {
        HEALING_POTION {
            @Override
            Item create(int quantity) {
                return new Potion(Potion.Kind.HEALING, quantity);
            }

            @Override
            boolean matches(Item item) {
                return item instanceof Potion potion && potion.kind() == Potion.Kind.HEALING;
            }
        },
        ENERGY_BAR {
            @Override
            Item create(int quantity) {
                return new Food(Food.Kind.ENERGY_BAR, quantity);
            }

            @Override
            boolean matches(Item item) {
                return item instanceof Food food && food.kind() == Food.Kind.ENERGY_BAR;
            }
        },
        REFACTORING_SCROLL {
            @Override
            Item create(int quantity) {
                return new Scroll(Scroll.Kind.REFACTORING, quantity);
            }

            @Override
            boolean matches(Item item) {
                return item instanceof Scroll scroll && scroll.kind() == Scroll.Kind.REFACTORING;
            }
        },
        DARTS {
            @Override
            Item create(int quantity) {
                return new ThrownWeapon(ThrownWeapon.Kind.DART, quantity);
            }

            @Override
            boolean matches(Item item) {
                return item instanceof ThrownWeapon thrown && thrown.kind() == ThrownWeapon.Kind.DART;
            }
        },
        REQUIREMENTS_PAGES {
            @Override
            Item create(int quantity) {
                return new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, quantity);
            }

            @Override
            boolean matches(Item item) {
                return item instanceof QuestItem questItem
                        && questItem.kind() == QuestItem.Kind.REQUIREMENTS_PAGE;
            }
        };

        abstract Item create(int quantity);

        abstract boolean matches(Item item);
    }
}
