package com.randomlunacy.quarrycraft2.listeners;

import com.randomlunacy.quarrycraft2.QuarryCraft2;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;

/** Loads a world's quarries when the world loads after startup (for example a Multiverse world), and saves them when it unloads. */
public class WorldListener implements Listener
{
    @EventHandler
    public void onWorldLoad(WorldLoadEvent e)
    {
        QuarryCraft2 plugin = QuarryCraft2.getInstance();
        // The world is still initialising when the event fires; read its quarries on the next tick
        plugin.getServer().getScheduler().runTask(plugin, () -> plugin.getQuarryList().loadWorld(e.getWorld()));
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent e)
    {
        if (!e.isCancelled())
            QuarryCraft2.getInstance().getQuarryList().unloadWorld(e.getWorld());
    }
}
