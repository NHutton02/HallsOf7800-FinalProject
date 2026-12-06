package edu.towson.cosc442.halls7800.engine;

import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.item.EquippableItem;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.world.Position;

/**
 * Drops a whole stack from the pack onto the floor. Equipped items are unequipped first, unless
 * they are cursed.
 *
 * @param slot the pack slot index (0 = 'a')
 */
public record DropCommand(int slot) implements Command {

    @Override
    public String encode() {
        return "R:" + slot;
    }

    @Override
    public CommandResult execute(GameSession session) {
        Player player = session.player();
        Item item = player.inventory().get(slot);
        if (item == null) {
            return CommandResult.rejected("You don't have that item.");
        }
        if (player.isEquipped(item)) {
            if (item instanceof EquippableItem e && e.isCursed()) {
                return CommandResult.rejected("The cursed " + session.describe(item).replaceFirst("^an? ", "")
                        + " won't come off!");
            }
            if (item == player.weapon()) {
                player.setWeapon(null);
            } else {
                player.setWornArmor(null);
            }
        }
        String description = session.describe(item);
        player.inventory().remove(item, item.quantity());
        Position position = player.position();
        session.placeItem(position, item);
        String message = "You drop " + description + ".";
        String altarMessage = useAltar(session, position, item);
        if (altarMessage != null) {
            message += " " + altarMessage;
        }
        return CommandResult.acted(player.actionCost(), message);
    }

    private static String useAltar(GameSession session, Position position, Item item) {
        if (!session.hasPoweredAltarAt(position) || session.altarChargesAt(position) == 0) {
            return null;
        }
        if (!session.identification().isIdentified(item)) {
            if (!session.consumeAltarCharges(position, 1)) {
                return null;
            }
            session.identification().identify(item);
            if (item instanceof EquippableItem equipment) {
                return "The altar reveals " + equipment.name(session.identification()) + "; it is "
                        + (equipment.isCursed() ? "cursed." : "not cursed.");
            }
            return "The altar identifies " + session.describe(item) + ".";
        }
        if (item instanceof EquippableItem equipment && equipment.isCursed()
                && session.altarChargesAt(position) >= 2
                && session.consumeAltarCharges(position, 2)) {
            equipment.removeCurse();
            return "The altar lifts the curse from " + equipment.name(session.identification())
                    + " and sets its upgrade to +0.";
        }
        return null;
    }
}
