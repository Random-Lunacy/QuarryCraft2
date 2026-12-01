package com.randomlunacy.quarrycraft2.quarry;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.inventory.ItemStack;

import com.randomlunacy.quarrycraft2.objects.Quarry;

/** Builds quarry layouts in a mock world. East is +x, south is +z. */
final class QuarryFixtures
{
    private QuarryFixtures()
    {
    }

    /** Centre chest, four diamond blocks, four redstone corners and the given number of iron bars in each direction. */
    /** Puts the four ender pearls in an upgrade chest of the quarry built at (0, 100, 0) and lets it read them. */
    static void switchToEnder(World w, Quarry quarry)
    {
        w.getBlockAt(1, 101, 1).setType(Material.CHEST);
        ((Chest) w.getBlockAt(1, 101, 1).getState()).getInventory().addItem(new ItemStack(Material.ENDER_PEARL, 4));
        quarry.calculateUpgrades();
    }

    static Chest buildLayout(World w, int cx, int cy, int cz, int east, int west, int south, int north)
    {
        w.getBlockAt(cx, cy, cz).setType(Material.CHEST);
        w.getBlockAt(cx - 1, cy, cz).setType(Material.DIAMOND_BLOCK);
        w.getBlockAt(cx + 1, cy, cz).setType(Material.DIAMOND_BLOCK);
        w.getBlockAt(cx, cy, cz - 1).setType(Material.DIAMOND_BLOCK);
        w.getBlockAt(cx, cy, cz + 1).setType(Material.DIAMOND_BLOCK);
        for (int dx : new int[] {-1, 1})
            for (int dz : new int[] {-1, 1})
                w.getBlockAt(cx + dx, cy, cz + dz).setType(Material.REDSTONE_BLOCK);
        bars(w, cx, cy, cz, 1, 0, east);
        bars(w, cx, cy, cz, -1, 0, west);
        bars(w, cx, cy, cz, 0, 1, south);
        bars(w, cx, cy, cz, 0, -1, north);
        return (Chest) w.getBlockAt(cx, cy, cz).getState();
    }

    /** Places {@code count} iron bars starting two blocks from the centre in the given direction. */
    static void bars(World w, int cx, int cy, int cz, int dx, int dz, int count)
    {
        for (int i = 0; i < count; i++)
            w.getBlockAt(cx + dx * (2 + i), cy, cz + dz * (2 + i)).setType(Material.IRON_BARS);
    }
}
