package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.Weapon;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShopTest {

    @Test
    void fullPackPurchaseFailurePreservesGoldStockInventoryAndIdentification() {
        GameSession game = newGame();
        Shop shop = game.shop();
        Item stockedPotion = shop.stock().get(2);
        game.player().addGold(500);
        fillPack(game);
        int originalGold = game.player().gold();
        List<Item> originalInventory = new ArrayList<>(game.player().inventory().items());
        List<Item> originalStock = new ArrayList<>(shop.stock());

        String result = shop.buy(2, game.player(), game.identification());

        assertAll("failed full-pack purchase is atomic",
                () -> assertTrue(result.contains("pack's full")),
                () -> assertEquals(originalGold, game.player().gold()),
                () -> assertEquals(originalInventory, game.player().inventory().items()),
                () -> assertEquals(originalStock, shop.stock()),
                () -> assertSame(stockedPotion, shop.stock().get(2)),
                () -> assertFalse(game.identification().isKnown(Potion.Kind.SHIELDING)));
    }

    @Test
    void fullPackAcceptsPurchaseIntoMatchingStackAtExactPrice() {
        GameSession game = newGame();
        Shop shop = game.shop();
        Potion existing = new Potion(Potion.Kind.SHIELDING, 2);
        assertTrue(game.player().inventory().add(existing));
        fillPack(game);
        Item stock = shop.stock().get(2);
        int price = Shop.buyPrice(stock);
        game.player().addGold(price + 7);
        int originalSize = game.player().inventory().size();
        int originalStockSize = shop.stock().size();

        String result = shop.buy(2, game.player(), game.identification());

        assertAll("matching-stack purchase succeeds at capacity",
                () -> assertTrue(result.startsWith("You buy")),
                () -> assertEquals(price + 7 - price, game.player().gold()),
                () -> assertEquals(3, existing.quantity()),
                () -> assertEquals(originalSize, game.player().inventory().size()),
                () -> assertEquals(originalStockSize - 1, shop.stock().size()),
                () -> assertTrue(game.identification().isKnown(Potion.Kind.SHIELDING)));
    }

    @Test
    void insufficientFundsAndInvalidSelectionsDoNotMutateShopOrPlayer() {
        GameSession game = newGame();
        Shop shop = game.shop();
        List<Item> originalInventory = new ArrayList<>(game.player().inventory().items());
        List<Item> originalStock = new ArrayList<>(shop.stock());
        Item selected = shop.stock().get(2);
        int originalGold = game.player().gold();
        assertTrue(originalGold < Shop.buyPrice(selected));

        String insufficientFunds = shop.buy(2, game.player(), game.identification());
        String invalidLow = shop.buy(-1, game.player(), game.identification());
        String invalidHigh = shop.buy(originalStock.size(), game.player(), game.identification());

        assertAll("rejected purchases are non-mutating",
                () -> assertTrue(insufficientFunds.contains("Come back")),
                () -> assertTrue(invalidLow.contains("Don't have")),
                () -> assertTrue(invalidHigh.contains("Don't have")),
                () -> assertEquals(originalGold, game.player().gold()),
                () -> assertEquals(originalInventory, game.player().inventory().items()),
                () -> assertEquals(originalStock, shop.stock()),
                () -> assertFalse(game.identification().isKnown(Potion.Kind.SHIELDING)));
    }

    @Test
    void shopRefusesToBuyEquippedEquipment() {
        GameSession game = newGame();
        Shop shop = game.shop();
        Weapon equipped = game.player().weapon();
        int originalGold = game.player().gold();
        int originalStockSize = shop.stock().size();
        List<Item> originalInventory = new ArrayList<>(game.player().inventory().items());

        String result = shop.sell(equipped, game.player(), game.identification());

        assertAll("equipped equipment cannot be sold",
                () -> assertTrue(result.contains("Take it off first")),
                () -> assertEquals(originalGold, game.player().gold()),
                () -> assertEquals(originalStockSize, shop.stock().size()),
                () -> assertEquals(originalInventory, game.player().inventory().items()),
                () -> assertSame(equipped, game.player().weapon()));
    }

    private static GameSession newGame() {
        return new GameSession(12L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"),
                "Tester");
    }

    private static void fillPack(GameSession game) {
        while (!game.player().inventory().isFull()) {
            assertTrue(game.player().inventory().add(new Weapon(Weapon.Kind.DAGGER, 0, true)));
        }
    }
}
