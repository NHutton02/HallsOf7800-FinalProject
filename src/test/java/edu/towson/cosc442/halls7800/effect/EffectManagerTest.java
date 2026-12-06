package edu.towson.cosc442.halls7800.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import org.junit.jupiter.api.Test;

class EffectManagerTest {

    @Test
    void repeatedPoisonIntensifies() {
        EffectManager effects = new EffectManager();
        effects.apply(EffectType.POISONED, 4, 1);
        effects.apply(EffectType.POISONED, 2, 1);

        assertEquals(2, effects.magnitude(EffectType.POISONED));
        assertEquals(4, effects.remaining(EffectType.POISONED));
    }

    @Test
    void poisonDealsDamageAndExpiresAtItsDurationBoundary() {
        Player player = new Player("Tester", new Position(1, 1));
        player.effects().apply(EffectType.POISONED, 2, 1);

        player.effects().tick(player, Terrain.FLOOR);
        assertEquals(1, player.effects().remaining(EffectType.POISONED));
        assertEquals(Player.STARTING_HP - 1, player.hp());

        player.effects().tick(player, Terrain.FLOOR);
        assertFalse(player.effects().has(EffectType.POISONED));
        assertEquals(Player.STARTING_HP - 2, player.hp());
    }

    @Test
    void wetnessPreventsFireAndExtinguishesExistingBurning() {
        EffectManager wetFirst = new EffectManager();
        wetFirst.apply(EffectType.WET, 4, 0);
        assertEquals(EffectManager.Outcome.RESISTED, wetFirst.apply(EffectType.BURNING, 3, 2));
        assertFalse(wetFirst.has(EffectType.BURNING));

        EffectManager burningFirst = new EffectManager();
        burningFirst.apply(EffectType.BURNING, 3, 2);
        assertTrue(burningFirst.apply(EffectType.WET, 2, 0) == EffectManager.Outcome.APPLIED);
        assertFalse(burningFirst.has(EffectType.BURNING));
        assertTrue(burningFirst.has(EffectType.WET));
    }
}
