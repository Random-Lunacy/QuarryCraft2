package com.randomlunacy.quarrycraft2.handlers;

import java.util.UUID;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class WorldGuardHandler
{
    private WorldGuardHandler()
    {
        // Static class
    }

    public static WorldGuardPlugin getWorldGuard()
    {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("WorldGuard");
        if (plugin == null || !(plugin instanceof WorldGuardPlugin))
        {
            return null;
        }
        return (WorldGuardPlugin) plugin;
    }

    /**
     * Asks WorldGuard once whether the owner may build anywhere in the box from the world's bottom to {@code topY}, over the area
     * plus a one block border. Works whether or not the owner is online; an online owner with WorldGuard's bypass is always
     * allowed.
     */
    public static boolean doWGProtection(World world, int minX, int maxX, int minZ, int maxZ, int topY, UUID owner)
    {
        WorldGuardPlugin wg = getWorldGuard();
        if (wg == null)
            return true;
        RegionManager regions = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
        if (regions == null)
            return true;

        Player online = Bukkit.getPlayer(owner);
        OfflinePlayer offline = online != null ? online : Bukkit.getOfflinePlayer(owner);
        LocalPlayer player = online != null ? wg.wrapPlayer(online) : wg.wrapOfflinePlayer(offline);
        if (online != null && WorldGuard.getInstance().getPlatform().getSessionManager().hasBypass(player, BukkitAdapter.adapt(world)))
            return true;

        ProtectedCuboidRegion area = new ProtectedCuboidRegion("quarrycraft2-check",
                BlockVector3.at(minX - 1, world.getMinHeight(), minZ - 1), BlockVector3.at(maxX + 1, topY, maxZ + 1));
        return regions.getApplicableRegions(area).testState(player, Flags.BUILD);
    }
}
