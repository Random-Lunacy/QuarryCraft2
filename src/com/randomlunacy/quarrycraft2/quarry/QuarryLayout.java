package com.randomlunacy.quarrycraft2.quarry;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;

/**
 * Reads a quarry's layout from the blocks around its centre chest: a diamond block on each side, a redstone block at each
 * corner, and iron bars running outwards that set the size.
 */
public final class QuarryLayout
{
    private QuarryLayout()
    {
    }

    /**
     * @param centreChest the chest at the centre of the quarry
     * @return true if the diamond and redstone blocks around it are all in place
     */
    public static boolean isQuarryLayout(Chest centreChest)
    {
        Location centreLoc = centreChest.getLocation();
        int cx = centreLoc.getBlockX();
        int cy = centreLoc.getBlockY();
        int cz = centreLoc.getBlockZ();
        World w = centreLoc.getWorld();

        return w.getBlockAt(cx - 1, cy, cz).getType().equals(Material.DIAMOND_BLOCK)
                && w.getBlockAt(cx + 1, cy, cz).getType().equals(Material.DIAMOND_BLOCK)
                && w.getBlockAt(cx, cy, cz - 1).getType().equals(Material.DIAMOND_BLOCK)
                && w.getBlockAt(cx, cy, cz + 1).getType().equals(Material.DIAMOND_BLOCK)
                && w.getBlockAt(cx - 1, cy, cz - 1).getType().equals(Material.REDSTONE_BLOCK)
                && w.getBlockAt(cx - 1, cy, cz + 1).getType().equals(Material.REDSTONE_BLOCK)
                && w.getBlockAt(cx + 1, cy, cz - 1).getType().equals(Material.REDSTONE_BLOCK)
                && w.getBlockAt(cx + 1, cy, cz + 1).getType().equals(Material.REDSTONE_BLOCK);
    }

    /** Radius along x: one plus the number of iron bars on the longer side. */
    public static int xRadius(Location centre)
    {
        return 1 + Math.max(countBars(centre, 1, 0), countBars(centre, -1, 0));
    }

    /** Radius along z: one plus the number of iron bars on the longer side. */
    public static int zRadius(Location centre)
    {
        return 1 + Math.max(countBars(centre, 0, 1), countBars(centre, 0, -1));
    }

    /**
     * The radius used when a layout asks for more than the configured area: a square no larger than
     * {@code maxWidth * maxLength} blocks, always an odd number of blocks wide (2 * radius + 1).
     */
    public static int cappedRadius(int maxWidth, int maxLength)
    {
        return (int) ((Math.sqrt(maxWidth * (double) maxLength) - 1) / 2);
    }

    /** Counts contiguous iron bars starting two blocks from the centre. */
    private static int countBars(Location centre, int dx, int dz)
    {
        World world = centre.getWorld();
        int count = 0;
        Location pos = centre.clone().add(2 * dx, 0, 2 * dz);
        while (world.getBlockAt(pos).getType().equals(Material.IRON_BARS))
        {
            count++;
            pos = pos.add(dx, 0, dz);
        }
        return count;
    }
}
