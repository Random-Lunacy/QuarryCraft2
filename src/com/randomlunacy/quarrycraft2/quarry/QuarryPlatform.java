package com.randomlunacy.quarrycraft2.quarry;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * The stained-glass platform one block below the quarry's centre chest. It covers the footprint and a one-block border, and its
 * colours show the quarry's state: green or red (running or paused) on a cross around the centre in classic mode, purple or
 * magenta in ender mode. It is built, and later cleared, a row at a time by walking a cursor over the cells.
 */
public final class QuarryPlatform
{
    private static final Set<Material> PLATFORM_GLASS = EnumSet.of(Material.BLACK_STAINED_GLASS, Material.GREEN_STAINED_GLASS,
            Material.RED_STAINED_GLASS, Material.CYAN_STAINED_GLASS, Material.PURPLE_STAINED_GLASS,
            Material.MAGENTA_STAINED_GLASS, Material.WHITE_STAINED_GLASS);

    /** The cross around the centre reaches this many blocks out on each axis. */
    private static final int CROSS_REACH = 3;

    private final World world;
    private final Location centre;
    private final Supplier<QuarryBounds> bounds;

    private int x;
    private int z;
    private boolean built;
    private boolean cleared;

    /** @param bounds asked for each time, as the footprint can change */
    public QuarryPlatform(World world, Location centre, Supplier<QuarryBounds> bounds)
    {
        this.world = world;
        this.centre = centre;
        this.bounds = bounds;
        resetCursor();
    }

    public int getX()
    {
        return x;
    }

    public void setX(int x)
    {
        this.x = x;
    }

    public int getZ()
    {
        return z;
    }

    public void setZ(int z)
    {
        this.z = z;
    }

    /** True once every cell of the platform has been placed. */
    public boolean isBuilt()
    {
        return built;
    }

    public void setBuilt(boolean built)
    {
        this.built = built;
    }

    /** True once the platform has been turned back into dirt. */
    public boolean isCleared()
    {
        return cleared;
    }

    public void setCleared(boolean cleared)
    {
        this.cleared = cleared;
    }

    /** Puts the cursor back one block outside the minimum corner. */
    public void resetCursor()
    {
        QuarryBounds b = bounds.get();
        x = b.minX() - 1;
        z = b.minZ() - 1;
    }

    /** Starts the platform again from the beginning, for example to recolour it. */
    public void restart()
    {
        resetCursor();
        built = false;
    }

    public static boolean isPlatformGlass(Material m)
    {
        return PLATFORM_GLASS.contains(m);
    }

    private static boolean isBorder(QuarryBounds b, int x, int z)
    {
        return z == b.minZ() - 1 || z == b.maxZ() + 1 || x == b.minX() - 1 || x == b.maxX() + 1;
    }

    private static boolean isOnCross(int centreX, int centreZ, int x, int z)
    {
        return (z >= centreZ - CROSS_REACH && z <= centreZ + CROSS_REACH) || (x >= centreX - CROSS_REACH && x <= centreX + CROSS_REACH);
    }

    /** The glass for a cell: the border, the cross around the centre (shows pause state), or the rest. */
    public static Material glassFor(QuarryBounds b, int centreX, int centreZ, int x, int z, boolean classicMode, boolean paused)
    {
        if (isBorder(b, x, z))
            return classicMode ? Material.BLACK_STAINED_GLASS : Material.WHITE_STAINED_GLASS;
        if (isOnCross(centreX, centreZ, x, z))
        {
            if (classicMode)
                return paused ? Material.RED_STAINED_GLASS : Material.GREEN_STAINED_GLASS;
            return paused ? Material.MAGENTA_STAINED_GLASS : Material.PURPLE_STAINED_GLASS;
        }
        return classicMode ? Material.CYAN_STAINED_GLASS : Material.BLACK_STAINED_GLASS;
    }

    /** Moves the cursor to the next cell, row by row; marks the platform built after the last one. */
    public void moveCursor()
    {
        if (built)
            return;
        if (advance())
            built = true;
    }

    /** Moves the cursor like {@link #moveCursor()}, but marks the platform cleared after the last cell. */
    public void moveBreaker()
    {
        if (cleared)
            return;
        if (advance())
            cleared = true;
    }

    /** @return true if the cursor was already on the last cell */
    private boolean advance()
    {
        QuarryBounds b = bounds.get();
        x++;
        if (x > b.maxX() + 1)
        {
            if (z < b.maxZ() + 1)
            {
                x = b.minX() - 1;
                z++;
            }
            else
            {
                x = b.maxX() + 1;
                return true;
            }
        }
        return false;
    }

    /** Places one row's worth of cells (the footprint's width) from the cursor on. */
    public void build(boolean classicMode, boolean paused)
    {
        if (built)
            return;
        QuarryBounds b = bounds.get();
        int cx = centre.getBlockX();
        int cz = centre.getBlockZ();
        int y = centre.getBlockY() - 1;
        for (int i = 0; i < b.width(); i++)
        {
            Block currentBlock = world.getBlockAt(x, y, z);
            currentBlock.setType(glassFor(b, cx, cz, x, z, classicMode, paused));
            if (!classicMode && !isBorder(b, x, z) && isOnCross(cx, cz, x, z))
                world.spawnParticle(Particle.DRAGON_BREATH, currentBlock.getLocation(), 1, 1.0f);

            if (classicMode)
                world.playSound(currentBlock.getLocation(), Sound.BLOCK_GLASS_PLACE, 1f, 1f);
            else
                world.playSound(currentBlock.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
            moveCursor();
        }
    }

    /** Turns one row's worth of platform glass (the footprint's width) into dirt from the cursor on. */
    public void clear()
    {
        QuarryBounds b = bounds.get();
        int y = centre.getBlockY() - 1;
        for (int i = 0; i < b.width(); i++)
        {
            Block currentBlock = world.getBlockAt(x, y, z);
            if (isPlatformGlass(currentBlock.getType()))
            {
                world.playSound(currentBlock.getLocation(), Sound.BLOCK_GLASS_BREAK, 1f, 1f);
                currentBlock.setType(Material.DIRT);
            }
            moveBreaker();
        }
    }
}
