package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/**
 * WorldGuard and GriefPrevention are not installed in the mock server, so these check the cases where the checks do not
 * apply. The real checks are covered by the live tests (#72).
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
        var owner = server.addPlayer("Owner");
        assertTrue(QuarryProtection.worldGuardAllows(world, bounds, owner.getUniqueId()));
    }

    @Test
    void griefPreventionAllowsWhenItIsNotInstalled()
    {
        var owner = server.addPlayer("Owner");
        assertTrue(QuarryProtection.griefPreventionAllows(world, bounds, 99, owner.getUniqueId()));
    }

    @Test
    void checksAreSkippedWhenTheOwnerIsOffline()
    {
        // Known limitation, see #77: with the owner offline nothing is checked
        assertTrue(QuarryProtection.worldGuardAllows(world, bounds, java.util.UUID.randomUUID()));
        assertTrue(QuarryProtection.griefPreventionAllows(world, bounds, 99, java.util.UUID.randomUUID()));
    }
}
