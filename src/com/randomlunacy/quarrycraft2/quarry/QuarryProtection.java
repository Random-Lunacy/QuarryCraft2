package com.randomlunacy.quarrycraft2.quarry;

import com.randomlunacy.quarrycraft2.handlers.GriefPreventionHandler;
import com.randomlunacy.quarrycraft2.handlers.WorldGuardHandler;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Asks WorldGuard and GriefPrevention whether the owner may build over a quarry's area. Both checks pass when the plugin is
 * not installed, and when the owner is offline (see #77).
 */
public final class QuarryProtection
{
    private QuarryProtection()
    {
    }

    public static boolean worldGuardAllows(World world, QuarryBounds bounds, UUID owner)
    {
        if (Bukkit.getPluginManager().getPlugin("WorldGuard") == null)
            return true;
        if (Bukkit.getPlayer(owner) == null)
            return true;

        return WorldGuardHandler.doWGProtection(world, bounds.minX(), bounds.maxX(), bounds.minZ(), bounds.maxZ(), owner);
    }

    /**
     * @param y the platform layer, one block below the centre chest
     */
    public static boolean griefPreventionAllows(World world, QuarryBounds bounds, int y, UUID owner)
    {
        if (Bukkit.getPluginManager().getPlugin("GriefPrevention") == null)
            return true;
        Player p = Bukkit.getPlayer(owner);
        if (p == null)
            return true;

        for (int x = bounds.minX() - 1; x <= bounds.maxX() + 1; x++)
        {
            for (int z = bounds.minZ() - 1; z <= bounds.maxZ() + 1; z++)
            {
                if (!GriefPreventionHandler.checkLocation(p, new Location(world, x, y, z)))
                    return false;
            }
        }
        return true;
    }
}
