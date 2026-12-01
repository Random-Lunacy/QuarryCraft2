package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class QuarryUpgradesTest
{
    private ServerMock server;
    private World world;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static ItemStack stack(Material m, int amount)
    {
        return new ItemStack(m, amount);
    }

    /** {@code total} items as stacks of at most 64 (none for zero). */
    private static List<ItemStack> stacksOf(Material m, int total)
    {
        List<ItemStack> list = new java.util.ArrayList<>();
        for (int left = total; left > 0; left -= 64)
            list.add(stack(m, Math.min(left, 64)));
        return list;
    }

    private static ItemStack book(Enchantment e, int level)
    {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta) book.getItemMeta();
        meta.addStoredEnchant(e, level, true);
        book.setItemMeta(meta);
        return book;
    }

    private static QuarryUpgrades of(ItemStack... items)
    {
        return QuarryUpgrades.fromItems(List.of(items));
    }

    @Test
    void noUpgradesGivesTheDefaults()
    {
        QuarryUpgrades u = of();
        assertEquals(20, u.miningDelay());
        assertEquals(1, u.blocksPerTick());
        assertEquals(1.0f, u.energyMod());
        assertEquals(0.0f, u.efficiency());
        assertFalse(u.silkTouch());
        assertEquals(0, u.fortune());
        assertFalse(u.netherStar());
        assertFalse(u.craftingTable());
        assertEquals(QuarryUpgrades.NONE, u);
    }

    @ParameterizedTest
    @CsvSource({"0,20,4", "3,20,1", "4,19,4", "7,19,1", "8,18,4", "75,2,1", "76,1,0", "80,1,0", "200,1,0"})
    void emeraldBlocksSpeedUpMiningAndAreCappedAt76(int emeralds, int delay, int toNext)
    {
        QuarryUpgrades u = QuarryUpgrades.fromItems(stacksOf(Material.EMERALD_BLOCK, emeralds));
        assertEquals(delay, u.miningDelay());
        assertEquals(toNext, u.emeraldsToNext());
        assertEquals(Math.min(emeralds, 76), u.emeraldBlocks());
    }

    @ParameterizedTest
    @CsvSource({"0,1,4", "3,1,1", "4,2,4", "7,2,1", "35,9,1", "36,10,0", "40,10,0"})
    void diamondBlocksRaiseBlocksPerCycleAndAreCappedAt36(int diamonds, int perTick, int toNext)
    {
        QuarryUpgrades u = QuarryUpgrades.fromItems(stacksOf(Material.DIAMOND_BLOCK, diamonds));
        assertEquals(perTick, u.blocksPerTick());
        assertEquals(toNext, u.diamondsToNext());
        assertEquals(Math.min(diamonds, 36), u.diamondBlocks());
    }

    @Test
    void goldBlocksReduceEnergyUse()
    {
        QuarryUpgrades u = of(stack(Material.GOLD_BLOCK, 50));
        assertEquals(51f / 101f, u.energyMod(), 1e-6);
        assertEquals(100f * 50 / 101f, u.efficiency(), 1e-4);
    }

    @Test
    void goldIsCappedAt100()
    {
        QuarryUpgrades u = of(stack(Material.GOLD_BLOCK, 64), stack(Material.GOLD_BLOCK, 64));
        assertEquals(100, u.goldBlocks());
        assertEquals(1f / 101f, u.energyMod(), 1e-6);
    }

    @Test
    void stacksOfTheSameItemAreAdded()
    {
        QuarryUpgrades u = of(stack(Material.EMERALD_BLOCK, 10), stack(Material.EMERALD_BLOCK, 6));
        assertEquals(16, u.emeraldBlocks());
        assertEquals(16, u.miningDelay());
    }

    @Test
    void netherStarAndCraftingTableAreFlags()
    {
        QuarryUpgrades u = of(stack(Material.NETHER_STAR, 1), stack(Material.CRAFTING_TABLE, 1));
        assertTrue(u.netherStar());
        assertTrue(u.craftingTable());
    }

    @Test
    void fourEnderPearlsSwitchOnEnderMining()
    {
        assertTrue(of(stack(Material.ENDER_PEARL, 4)).ender());
        assertFalse(of(stack(Material.ENDER_PEARL, 3)).ender());
        assertFalse(of().ender());
    }

    @Test
    void enderPearlsInSeveralStacksAreAdded()
    {
        assertTrue(of(stack(Material.ENDER_PEARL, 2), stack(Material.ENDER_PEARL, 2)).ender());
    }

    @Test
    void silkTouchBookEnablesSilkTouch()
    {
        assertTrue(of(book(Enchantment.SILK_TOUCH, 1)).silkTouch());
    }

    @Test
    void fortuneTakesTheHighestLevel()
    {
        assertEquals(3, of(book(Enchantment.FORTUNE, 2), book(Enchantment.FORTUNE, 3), book(Enchantment.FORTUNE, 1)).fortune());
    }

    @Test
    void booksWithOtherEnchantmentsAndNonBooksAreIgnored()
    {
        QuarryUpgrades u = of(book(Enchantment.UNBREAKING, 3), stack(Material.DIRT, 64), stack(Material.DIAMOND, 64));
        assertEquals(QuarryUpgrades.NONE, u);
    }

    @Test
    void nullSlotsAreSkipped()
    {
        assertEquals(QuarryUpgrades.NONE, QuarryUpgrades.fromItems(java.util.Arrays.asList(null, null)));
    }

    // scan(World, centre): the four chests at (cx +- 1, cy + 1, cz +- 1)

    private void fillChest(int x, int y, int z, Material block, ItemStack... items)
    {
        world.getBlockAt(x, y, z).setType(block);
        ((Chest) world.getBlockAt(x, y, z).getState()).getInventory().addItem(items);
    }

    @Test
    void scanReadsAllFourUpgradeChests()
    {
        Location centre = new Location(world, 0, 100, 0);
        fillChest(-1, 101, -1, Material.CHEST, stack(Material.EMERALD_BLOCK, 4));
        fillChest(-1, 101, 1, Material.CHEST, stack(Material.DIAMOND_BLOCK, 4));
        fillChest(1, 101, -1, Material.CHEST, stack(Material.GOLD_BLOCK, 10));
        fillChest(1, 101, 1, Material.TRAPPED_CHEST, stack(Material.NETHER_STAR, 1));
        QuarryUpgrades u = QuarryUpgrades.scan(world, centre);
        assertEquals(4, u.emeraldBlocks());
        assertEquals(4, u.diamondBlocks());
        assertEquals(10, u.goldBlocks());
        assertTrue(u.netherStar());
    }

    @Test
    void scanAddsTheSameItemInTwoChests()
    {
        Location centre = new Location(world, 0, 100, 0);
        fillChest(-1, 101, -1, Material.CHEST, stack(Material.EMERALD_BLOCK, 5));
        fillChest(1, 101, 1, Material.CHEST, stack(Material.EMERALD_BLOCK, 7));
        assertEquals(12, QuarryUpgrades.scan(world, centre).emeraldBlocks());
    }

    @Test
    void scanIgnoresChestsAtOtherPositions()
    {
        Location centre = new Location(world, 0, 100, 0);
        fillChest(-1, 100, -1, Material.CHEST, stack(Material.EMERALD_BLOCK, 8)); // wrong height
        fillChest(2, 101, 2, Material.CHEST, stack(Material.EMERALD_BLOCK, 8)); // wrong place
        fillChest(0, 101, 0, Material.CHEST, stack(Material.EMERALD_BLOCK, 8)); // above the centre chest
        assertEquals(QuarryUpgrades.NONE, QuarryUpgrades.scan(world, centre));
    }

    @Test
    void scanIgnoresBlocksThatAreNotChests()
    {
        Location centre = new Location(world, 0, 100, 0);
        world.getBlockAt(-1, 101, -1).setType(Material.BARREL);
        world.getBlockAt(1, 101, 1).setType(Material.SHULKER_BOX);
        assertEquals(QuarryUpgrades.NONE, QuarryUpgrades.scan(world, centre));
    }
}
