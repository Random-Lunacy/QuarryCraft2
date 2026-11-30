package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Energy values: coal 50, redstone 100, redstone block 900, nether star 20,000 (see QuarryFuel). */
class QuarryFuelStoreTest
{
    private ServerMock server;
    private Inventory chest;
    private QuarryFuelStore fuel;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        chest = server.createInventory(null, 27);
        fuel = new QuarryFuelStore();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static boolean isEmptySlot(ItemStack item)
    {
        return item == null || item.getType().isAir() || item.getAmount() == 0;
    }

    @Test
    void startsWithNoStoredEnergy()
    {
        assertEquals(0f, fuel.getStoredEnergy());
    }

    @Test
    void storedEnergyAloneCanCoverTheAmountWithoutOpeningTheChest()
    {
        fuel.setStoredEnergy(10f);
        assertTrue(fuel.hasFuel(() ->
        {
            throw new AssertionError("chest should not be read");
        }, 10f));
    }

    @Test
    void hasFuelAddsUpStacksInTheChest()
    {
        chest.addItem(new ItemStack(Material.COAL, 1), new ItemStack(Material.REDSTONE, 1));
        assertTrue(fuel.hasFuel(() -> chest, 150f));
        assertFalse(fuel.hasFuel(() -> chest, 151f));
    }

    @Test
    void hasFuelCountsTheWholeStack()
    {
        chest.addItem(new ItemStack(Material.REDSTONE_BLOCK, 3));
        assertTrue(fuel.hasFuel(() -> chest, 2700f));
        assertFalse(fuel.hasFuel(() -> chest, 2701f));
    }

    @Test
    void hasFuelAddsStoredEnergyToTheChest()
    {
        fuel.setStoredEnergy(20f);
        chest.addItem(new ItemStack(Material.COAL, 1));
        assertTrue(fuel.hasFuel(() -> chest, 70f));
        assertFalse(fuel.hasFuel(() -> chest, 71f));
    }

    @Test
    void itemsThatAreNotFuelAreIgnored()
    {
        chest.addItem(new ItemStack(Material.DIRT, 64), new ItemStack(Material.DIAMOND, 64));
        assertFalse(fuel.hasFuel(() -> chest, 1f));
    }

    @Test
    void anEmptyChestHasNoFuel()
    {
        assertFalse(fuel.hasFuel(() -> chest, 0.5f));
        assertFalse(fuel.consume(() -> chest, 0.5f));
    }

    @Test
    void consumeUsesStoredEnergyFirstAndLeavesTheChestAlone()
    {
        fuel.setStoredEnergy(10f);
        chest.addItem(new ItemStack(Material.REDSTONE_BLOCK, 2));
        assertTrue(fuel.consume(() -> chest, 4f));
        assertEquals(6f, fuel.getStoredEnergy(), 1e-4);
        assertEquals(2, chest.getItem(0).getAmount());
    }

    @Test
    void consumingPartOfAStackTakesWholeItemsAndStoresTheRemainder()
    {
        chest.addItem(new ItemStack(Material.REDSTONE_BLOCK, 3));
        assertTrue(fuel.consume(() -> chest, 0.7f));
        assertEquals(2, chest.getItem(0).getAmount());
        assertEquals(899.3f, fuel.getStoredEnergy(), 1e-2);
    }

    @Test
    void consumingExactlyAStackUsesItUp()
    {
        chest.addItem(new ItemStack(Material.COAL, 1));
        assertTrue(fuel.consume(() -> chest, 50f));
        assertTrue(isEmptySlot(chest.getItem(0)));
        assertEquals(0f, fuel.getStoredEnergy(), 1e-4);
    }

    @Test
    void consumingMoreThanOneStackUsesThemInSlotOrder()
    {
        chest.setItem(0, new ItemStack(Material.COAL, 1));
        chest.setItem(1, new ItemStack(Material.REDSTONE, 1));
        assertTrue(fuel.consume(() -> chest, 120f));
        assertTrue(isEmptySlot(chest.getItem(0)));
        assertTrue(isEmptySlot(chest.getItem(1)));
        assertEquals(30f, fuel.getStoredEnergy(), 1e-4);
    }

    @Test
    void storedEnergyThatPartlyCoversTheAmountIsUsedFirst()
    {
        fuel.setStoredEnergy(30f);
        chest.addItem(new ItemStack(Material.COAL, 1));
        assertTrue(fuel.consume(() -> chest, 60f));
        assertTrue(isEmptySlot(chest.getItem(0)));
        assertEquals(20f, fuel.getStoredEnergy(), 1e-4);
    }

    @Test
    void aNetherStarProvidesTwentyThousandAndTheRestIsStored()
    {
        chest.addItem(new ItemStack(Material.NETHER_STAR, 1));
        assertTrue(fuel.consume(() -> chest, 100f));
        assertEquals(19900f, fuel.getStoredEnergy(), 1e-2);
    }

    @Test
    void consumingNothingTakesNothing()
    {
        chest.addItem(new ItemStack(Material.REDSTONE_BLOCK, 2));
        assertTrue(fuel.consume(() -> chest, 0f));
        assertEquals(2, chest.getItem(0).getAmount());
        assertEquals(0f, fuel.getStoredEnergy(), 1e-4);
    }

    @Test
    void failingToPayLeavesTheChestAndStoredEnergyUnchanged()
    {
        fuel.setStoredEnergy(5f);
        chest.addItem(new ItemStack(Material.COAL, 1));
        assertFalse(fuel.consume(() -> chest, 100f));
        assertNotNull(chest.getItem(0));
        assertEquals(1, chest.getItem(0).getAmount());
        assertEquals(5f, fuel.getStoredEnergy(), 1e-4);
    }
}
