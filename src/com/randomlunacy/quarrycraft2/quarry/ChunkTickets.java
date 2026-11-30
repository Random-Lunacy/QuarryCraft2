package com.randomlunacy.quarrycraft2.quarry;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.Chunk;
import org.bukkit.plugin.Plugin;

/**
 * Keeps chunks loaded while quarries need them. A plugin can hold only one ticket per chunk, so this counts how many quarries
 * hold each chunk and gives the ticket back when the last one lets go.
 */
public final class ChunkTickets
{
    private final Function<Chunk, Boolean> add;
    private final Consumer<Chunk> remove;
    private final Map<Chunk, Integer> holders = new HashMap<>();

    public ChunkTickets(Function<Chunk, Boolean> add, Consumer<Chunk> remove)
    {
        this.add = add;
        this.remove = remove;
    }

    /** Tickets for the given plugin. */
    public static ChunkTickets forPlugin(Plugin plugin)
    {
        return new ChunkTickets(chunk -> chunk.addPluginChunkTicket(plugin), chunk -> chunk.removePluginChunkTicket(plugin));
    }

    /** Adds a holder for the chunk; the first holder adds the ticket. */
    public void acquire(Chunk chunk)
    {
        if (holders.merge(chunk, 1, Integer::sum) == 1)
            add.apply(chunk);
    }

    /** Removes a holder; the last one to let go removes the ticket. Does nothing for a chunk nobody holds. */
    public void release(Chunk chunk)
    {
        Integer count = holders.get(chunk);
        if (count == null)
            return;
        if (count <= 1)
        {
            holders.remove(chunk);
            remove.accept(chunk);
        }
        else
        {
            holders.put(chunk, count - 1);
        }
    }

    /** How many holders the chunk has. */
    public int holders(Chunk chunk)
    {
        return holders.getOrDefault(chunk, 0);
    }
}
