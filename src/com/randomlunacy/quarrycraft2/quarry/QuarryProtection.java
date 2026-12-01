package com.randomlunacy.quarrycraft2.quarry;

import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import com.randomlunacy.quarrycraft2.handlers.GriefPreventionHandler;
import com.randomlunacy.quarrycraft2.handlers.WorldGuardHandler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Asks WorldGuard and GriefPrevention whether the owner may build over a quarry's area. Both checks pass when the plugin is
 * not installed. They work whether or not the owner is online (#77).
 */
public final class QuarryProtection
{
    private QuarryProtection()
    {
    }

    /**
     * @param y the platform layer, one block below the centre chest
     */
    public static boolean worldGuardAllows(World world, QuarryBounds bounds, int y, UUID owner)
    {
        return worldGuardAllows(Bukkit.getPluginManager().getPlugin("WorldGuard") != null,
                () -> WorldGuardHandler.doWGProtection(world, bounds.minX(), bounds.maxX(), bounds.minZ(), bounds.maxZ(), y + 2,
                        owner));
    }

    static boolean worldGuardAllows(boolean installed, BooleanSupplier check)
    {
        return !installed || check.getAsBoolean();
    }

    /**
     * @param y the platform layer, one block below the centre chest
     */
    public static boolean griefPreventionAllows(World world, QuarryBounds bounds, int y, UUID owner)
    {
        return griefPreventionAllows(Bukkit.getPluginManager().getPlugin("GriefPrevention") != null, world, bounds, y,
                l -> GriefPreventionHandler.checkLocation(owner, l));
    }

    static boolean griefPreventionAllows(boolean installed, World world, QuarryBounds bounds, int y, Predicate<Location> allowed)
    {
        if (!installed)
            return true;
        for (int x = bounds.minX() - 1; x <= bounds.maxX() + 1; x++)
        {
            for (int z = bounds.minZ() - 1; z <= bounds.maxZ() + 1; z++)
            {
                if (!allowed.test(new Location(world, x, y, z)))
                    return false;
            }
        }
        return true;
    }
}
