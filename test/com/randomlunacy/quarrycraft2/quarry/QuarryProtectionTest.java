package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/**
 * WorldGuard and GriefPrevention are not installed in the mock server, so the real calls are covered by the live tests (#72,
 * #77); these check the logic around them with fakes.
 */
class QuarryProtectionTest
{
    private ServerMock server;
    private World world;
    private final QuarryBounds bounds = new QuarryBounds(-2, 2, -2, 2);

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void worldGuardAllowsWhenItIsNotInstalled()
    {
        assertTrue(QuarryProtection.worldGuardAllows(world, bounds, 99, UUID.randomUUID()));
    }

    @Test
    void griefPreventionAllowsWhenItIsNotInstalled()
    {
        assertTrue(QuarryProtection.griefPreventionAllows(world, bounds, 99, UUID.randomUUID()));
    }

    @Test
    void anOwnerWhoIsOfflineIsStillChecked()
    {
        // Nobody is online: the checks must still run and be able to refuse (#77)
        assertTrue(server.getOnlinePlayers().isEmpty());
        AtomicInteger asked = new AtomicInteger();
        assertFalse(QuarryProtection.worldGuardAllows(true, () ->
        {
            asked.incrementAndGet();
            return false;
        }));
        assertEquals(1, asked.get());
        assertFalse(QuarryProtection.griefPreventionAllows(true, world, bounds, 99, l -> false));
    }

    @Test
    void worldGuardAnswerIsPassedThrough()
    {
        assertTrue(QuarryProtection.worldGuardAllows(true, () -> true));
        assertFalse(QuarryProtection.worldGuardAllows(true, () -> false));
        assertTrue(QuarryProtection.worldGuardAllows(false, () -> false));
    }

    @Test
    void griefPreventionChecksTheAreaAndOneBlockBorderAtThePlatformLayer()
    {
        AtomicInteger asked = new AtomicInteger();
        assertTrue(QuarryProtection.griefPreventionAllows(true, world, bounds, 99, l ->
        {
            asked.incrementAndGet();
            assertEquals(99, l.getBlockY());
            assertTrue(Math.abs(l.getBlockX()) <= 3 && Math.abs(l.getBlockZ()) <= 3);
            return true;
        }));
        assertEquals(7 * 7, asked.get());
    }

    @Test
    void griefPreventionRefusesWhenAnyBorderBlockIsDenied()
    {
        Location denied = new Location(world, 3, 99, -3);
        assertFalse(QuarryProtection.griefPreventionAllows(true, world, bounds, 99,
                l -> !(l.getBlockX() == denied.getBlockX() && l.getBlockZ() == denied.getBlockZ())));
        assertTrue(QuarryProtection.griefPreventionAllows(false, world, bounds, 99, l -> false));
    }
}
