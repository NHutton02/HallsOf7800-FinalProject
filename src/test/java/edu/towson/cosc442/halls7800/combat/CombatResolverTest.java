package edu.towson.cosc442.halls7800.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CombatResolverTest {

    private final Player player = new Player("Tester", new Position(1, 1));
    private final Monster goblin = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(2, 1), false);

    @Test
    void hitDealsRolledDamageMinusArmor() {
        // hit roll 10, no crit (50), damage roll index 3 -> 4, armor roll 1
        ScriptedRng rng = new ScriptedRng(10, 50, 3, 1);

        AttackResult result = CombatResolver.resolve(player, goblin, player.meleeAttack(), rng);

        assertTrue(result.hit());
        assertEquals(3, result.damage());
        assertEquals(MonsterType.OFF_BY_ONE_GOBLIN.maxHp() - 3, goblin.hp());
    }

    @Test
    void fullyAbsorbedDamageDoesNotInflictPoison() {
        Player defender = new Player("Defender", new Position(2, 1));
        defender.effects().apply(EffectType.SHIELDED, 5, 4);
        AttackProfile poisonBite = poisonBite(4);
        ScriptedRng rng = new ScriptedRng(0, 99, 0, 0);

        AttackResult result = CombatResolver.resolve(player, defender, poisonBite, rng);

        assertEquals(0, result.damage());
        assertEquals(4, result.absorbed());
        assertFalse(defender.effects().has(EffectType.POISONED));
        assertNull(result.inflicted());
        assertEquals(0, rng.remaining(), "full absorption still consumes the original on-hit chance roll");
    }

    @Test
    void missedAttackDoesNotChangeDefenderOrConsumeFurtherRandomValues() {
        int originalHp = goblin.hp();
        ScriptedRng rng = new ScriptedRng(95);
        AttackProfile inaccurate = new AttackProfile(-100, 4, 4, DamageType.PHYSICAL, 0,
                null, 0, 0, 0, "miss");

        AttackResult result = CombatResolver.resolve(player, goblin, inaccurate, rng);

        assertFalse(result.hit());
        assertEquals(originalHp, goblin.hp());
        assertEquals(0, rng.remaining());
    }

    @Test
    void criticalHitIgnoresPhysicalArmorAndAppliesCriticalMultiplier() {
        AttackProfile profile = new AttackProfile(100, 4, 4, DamageType.PHYSICAL, 100,
                null, 0, 0, 0, "strike");
        ScriptedRng rng = new ScriptedRng(0, 0, 0);

        AttackResult result = CombatResolver.resolve(player, goblin, profile, rng);

        assertTrue(result.hit());
        assertTrue(result.critical());
        assertEquals(6, result.damage());
        assertEquals(MonsterType.OFF_BY_ONE_GOBLIN.maxHp() - 6, goblin.hp());
    }

    @ParameterizedTest
    @CsvSource({"0,4,0,0,true", "2,2,2,0,true", "4,0,4,0,false", "6,0,4,2,false"})
    void shieldAbsorptionControlsDamageDependentPoison(
            int shield, int expectedDamage, int expectedAbsorbed, int expectedShieldLeft, boolean poisoned) {
        Player defender = new Player("Defender", new Position(2, 1));
        if (shield > 0) {
            defender.effects().apply(EffectType.SHIELDED, 5, shield);
        }
        ScriptedRng rng = new ScriptedRng(0, 99, 0, 0);

        AttackResult result = CombatResolver.resolve(player, defender, poisonBite(4), rng);

        assertEquals(expectedDamage, result.damage());
        assertEquals(expectedAbsorbed, result.absorbed());
        assertEquals(poisoned, defender.effects().has(EffectType.POISONED));
        assertEquals(poisoned ? EffectType.POISONED : null, result.inflicted());
        assertEquals(expectedShieldLeft, defender.effects().magnitude(EffectType.SHIELDED));
        assertEquals(0, rng.remaining(), "the on-hit chance roll remains deterministic at shield boundaries");
    }

    @Test
    void zeroDamageAttackDoesNotInflictPoison() {
        Player defender = new Player("Defender", new Position(2, 1));
        ScriptedRng rng = new ScriptedRng(0, 99, 0);
        AttackProfile zeroDamage = poisonBite(0);

        AttackResult result = CombatResolver.resolve(player, defender, zeroDamage, rng);

        assertEquals(0, result.damage());
        assertFalse(defender.effects().has(EffectType.POISONED));
        assertEquals(0, rng.remaining());
    }

    @Test
    void poisonImmuneDefenderDoesNotReceiveDamageOrOnHitEffect() {
        Monster defender = new Monster(MonsterType.MEMORY_LEAK_OOZE, new Position(2, 1), false);
        int originalHp = defender.hp();
        AttackProfile poisonDamage = new AttackProfile(100, 4, 4, DamageType.POISON, 0,
                EffectType.POISONED, 100, 6, 1, "sting");
        ScriptedRng rng = new ScriptedRng(0, 99, 0);

        AttackResult result = CombatResolver.resolve(player, defender, poisonDamage, rng);

        assertTrue(result.immune());
        assertEquals(0, result.damage());
        assertEquals(originalHp, defender.hp());
        assertFalse(defender.effects().has(EffectType.POISONED));
    }

    @Test
    void lethalDamageIsCappedAtRemainingHpAndReportsDeath() {
        Monster defender = new Monster(MonsterType.GIANT_RAT, new Position(2, 1), false);
        AttackProfile lethal = new AttackProfile(100, 10, 10, DamageType.FIRE, 0,
                null, 0, 0, 0, "burn");
        ScriptedRng rng = new ScriptedRng(0, 99, 0);

        AttackResult result = CombatResolver.resolve(player, defender, lethal, rng);

        assertEquals(MonsterType.GIANT_RAT.maxHp(), result.damage());
        assertTrue(result.killed());
        assertFalse(defender.isAlive());
        assertEquals(0, defender.hp());
    }

    private static AttackProfile poisonBite(int damage) {
        return new AttackProfile(100, damage, damage, DamageType.PHYSICAL, 0,
                EffectType.POISONED, 100, 6, 1, "bite");
    }
}
