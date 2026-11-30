package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;

import org.bukkit.Chunk;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** A plugin gets one ticket per chunk, so the registry counts how many quarries hold each chunk. */
class ChunkTicketsTest
{
    private ServerMock server;
    private World world;
    private AtomicInteger added;
    private AtomicInteger removed;
    private ChunkTickets tickets;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        added = new AtomicInteger();
        removed = new AtomicInteger();
        tickets = new ChunkTickets(c ->
        {
            added.incrementAndGet();
            return true;
        }, c -> removed.incrementAndGet());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Chunk chunk(int x, int z)
    {
        return world.getChunkAt(x, z);
    }

    @Test
    void theFirstHolderAddsTheTicket()
    {
        tickets.acquire(chunk(0, 0));
        assertEquals(1, added.get());
        assertEquals(1, tickets.holders(chunk(0, 0)));
    }

    @Test
    void furtherHoldersOfTheSameChunkDoNotAddAnother()
    {
        tickets.acquire(chunk(0, 0));
        tickets.acquire(chunk(0, 0));
        assertEquals(1, added.get());
        assertEquals(2, tickets.holders(chunk(0, 0)));
    }

    @Test
    void theTicketIsRemovedOnlyWhenTheLastHolderReleases()
    {
        tickets.acquire(chunk(0, 0));
        tickets.acquire(chunk(0, 0));
        tickets.release(chunk(0, 0));
        assertEquals(0, removed.get());
        assertEquals(1, tickets.holders(chunk(0, 0)));
        tickets.release(chunk(0, 0));
        assertEquals(1, removed.get());
        assertEquals(0, tickets.holders(chunk(0, 0)));
    }

    @Test
    void chunksAreCountedSeparately()
    {
        tickets.acquire(chunk(0, 0));
        tickets.acquire(chunk(1, 0));
        assertEquals(2, added.get());
        tickets.release(chunk(0, 0));
        assertEquals(1, removed.get());
        assertEquals(1, tickets.holders(chunk(1, 0)));
    }

    @Test
    void releasingAChunkNobodyHoldsDoesNothing()
    {
        tickets.release(chunk(5, 5));
        assertEquals(0, removed.get());
        assertEquals(0, tickets.holders(chunk(5, 5)));
    }

    @Test
    void aChunkCanBeAcquiredAgainAfterItWasReleased()
    {
        tickets.acquire(chunk(0, 0));
        tickets.release(chunk(0, 0));
        tickets.acquire(chunk(0, 0));
        assertEquals(2, added.get());
    }
}
