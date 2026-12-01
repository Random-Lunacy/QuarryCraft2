package com.randomlunacy.quarrycraft2.handlers;

import java.util.UUID;

import org.bukkit.Location;

import me.ryanhamshire.GriefPrevention.Claim;
import me.ryanhamshire.GriefPrevention.ClaimPermission;
import me.ryanhamshire.GriefPrevention.GriefPrevention;

public class GriefPreventionHandler
{
    private GriefPreventionHandler()
    {
        // Static class
    }

    /** Whether the owner may build at the location. Works whether or not the owner is online. */
    public static boolean checkLocation(UUID owner, Location l)
    {
        Claim claim = GriefPrevention.instance.dataStore.getClaimAt(l, true, null);
        return claim == null || claim.checkPermission(owner, ClaimPermission.Build, null) == null;
    }
}
