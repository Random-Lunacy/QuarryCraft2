package com.randomlunacy.quarrycraft2.quarry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The upgrades a quarry gets from the items in its four upgrade chests, and the settings derived from them.
 *
 * @param emeraldBlocks speed up mining; 4 blocks take one tick off the mining delay (capped at 76)
 * @param diamondBlocks mine more blocks per cycle; 4 blocks add one (capped at 36)
 * @param goldBlocks reduce the energy used per block (capped at 100)
 * @param netherStar makes ender mode replace mined blocks with dirt
 * @param fortune highest Fortune level on any enchanted book
 * @param silkTouch true if any enchanted book carries Silk Touch
 * @param craftingTable makes the quarry craft its output into storage blocks
 * @param enderPearls total ender pearls; {@link #ENDER_PEARLS_REQUIRED} of them switch the quarry to ender mining
 */
public record QuarryUpgrades(int emeraldBlocks, int diamondBlocks, int goldBlocks, boolean netherStar, int fortune,
        boolean silkTouch, boolean craftingTable, int enderPearls)
{
    public static final int MAX_EMERALD_BLOCKS = 76;
    public static final int MAX_DIAMOND_BLOCKS = 36;
    public static final int MAX_GOLD_BLOCKS = 100;
    public static final int ENDER_PEARLS_REQUIRED = 4;

    public static final QuarryUpgrades NONE = new QuarryUpgrades(0, 0, 0, false, 0, false, false, 0);

    /** Ticks between mining cycles. */
    public int miningDelay()
    {
        return 20 - (int) Math.floor(emeraldBlocks / 4.0);
    }

    public int blocksPerTick()
    {
        return 1 + (int) Math.floor(diamondBlocks / 4.0);
    }

    /** Multiplier on the energy each block costs. */
    public float energyMod()
    {
        return (101.0f - goldBlocks) / 101.0f;
    }

    /** Percentage saved on energy, for display. */
    public float efficiency()
    {
        return 100.0f * goldBlocks / 101.0f;
    }

    public int emeraldsToNext()
    {
        return emeraldBlocks == MAX_EMERALD_BLOCKS ? 0 : 4 - emeraldBlocks % 4;
    }

    public int diamondsToNext()
    {
        return diamondBlocks == MAX_DIAMOND_BLOCKS ? 0 : 4 - diamondBlocks % 4;
    }

    /** Reads the upgrade chests at (x +- 1, y + 1, z +- 1) around the centre chest; plain and trapped chests only. */
    public static QuarryUpgrades scan(World world, Location centre)
    {
        int cx = centre.getBlockX();
        int cy = centre.getBlockY();
        int cz = centre.getBlockZ();

        List<ItemStack> items = new ArrayList<>();
        for (int dx : new int[] {-1, 1})
        {
            for (int dz : new int[] {-1, 1})
            {
                Block block = world.getBlockAt(cx + dx, cy + 1, cz + dz);
                if (block.getType().equals(Material.CHEST) || block.getType().equals(Material.TRAPPED_CHEST))
                    items.addAll(java.util.Arrays.asList(((Chest) block.getState()).getInventory().getContents()));
            }
        }
        return fromItems(items);
    }

    /** True when there are enough ender pearls for the quarry to mine in ender mode. */
    public boolean ender()
    {
        return enderPearls >= ENDER_PEARLS_REQUIRED;
    }

    /** Totals up the upgrades in the given items (null entries are skipped) and applies the caps. */
    public static QuarryUpgrades fromItems(Iterable<ItemStack> items)
    {
        int emerald = 0;
        int diamond = 0;
        int gold = 0;
        boolean netherStar = false;
        int fortune = 0;
        boolean silk = false;
        boolean crafting = false;
        int pearls = 0;

        for (ItemStack item : items)
        {
            if (item == null)
                continue;
            Material type = item.getType();
            if (type.equals(Material.EMERALD_BLOCK))
                emerald += item.getAmount();
            if (type.equals(Material.DIAMOND_BLOCK))
                diamond += item.getAmount();
            if (type.equals(Material.GOLD_BLOCK))
                gold += item.getAmount();
            if (type.equals(Material.NETHER_STAR))
                netherStar = true;
            if (type.equals(Material.ENDER_PEARL))
                pearls += item.getAmount();
            if (type.equals(Material.CRAFTING_TABLE))
                crafting = true;
            if (type.equals(Material.ENCHANTED_BOOK))
            {
                ItemMeta meta = item.getItemMeta();
                if (meta instanceof EnchantmentStorageMeta enchants)
                {
                    Map<Enchantment, Integer> stored = enchants.getStoredEnchants();
                    if (stored.containsKey(Enchantment.SILK_TOUCH))
                        silk = true;
                    if (stored.containsKey(Enchantment.FORTUNE))
                        fortune = Math.max(fortune, stored.get(Enchantment.FORTUNE));
                }
            }
        }

        return new QuarryUpgrades(Math.min(emerald, MAX_EMERALD_BLOCKS), Math.min(diamond, MAX_DIAMOND_BLOCKS),
                Math.min(gold, MAX_GOLD_BLOCKS), netherStar, fortune, silk, crafting, pearls);
    }
}
