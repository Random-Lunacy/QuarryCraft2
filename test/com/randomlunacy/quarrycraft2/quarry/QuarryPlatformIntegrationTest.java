package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.objects.Quarry;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The platform as driven through a Quarry: building, recolouring on pause, and the flags other classes read. */
class QuarryPlatformIntegrationTest
{
    private ServerMock server;
    private World world;
    private PlayerMock owner;
    private Quarry quarry;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        MockBukkit.load(QuarryCraft2.class);
        world = server.addSimpleWorld("world");
        owner = server.addPlayer("Owner");
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 4, 4, 4, 4);
        quarry = new Quarry(chest, owner.getUniqueId());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void buildPlatform()
    {
        for (int i = 0; i < 100 && !quarry.isPlatformDone(); i++)
            quarry.buildPlatform();
    }

    private Material platformAt(int x, int z)
    {
        return world.getBlockAt(x, 99, z).getType();
    }

    @Test
    void aNewQuarryStartsWithAnUnbuiltPlatformAndTheCursorAtTheCorner()
    {
        assertFalse(quarry.isPlatformDone());
        assertFalse(quarry.isClearedPlatform());
        assertEquals(quarry.getMinX() - 1, quarry.getPlatX());
        assertEquals(quarry.getMinZ() - 1, quarry.getPlatZ());
    }

    @Test
    void buildingColoursThePlatformForARunningClassicQuarry()
    {
        buildPlatform();
        assertTrue(quarry.isPlatformDone());
        assertEquals(Material.BLACK_STAINED_GLASS, platformAt(quarry.getMinX() - 1, 0));
        assertEquals(Material.GREEN_STAINED_GLASS, platformAt(0, 0));
    }

    @Test
    void pausingRestartsThePlatformAndItIsRebuiltRed()
    {
        buildPlatform();
        quarry.togglePause(owner);
        assertTrue(quarry.isPaused());
        assertFalse(quarry.isPlatformDone());
        assertEquals(quarry.getMinX() - 1, quarry.getPlatX());
        buildPlatform();
        assertEquals(Material.RED_STAINED_GLASS, platformAt(0, 0));
        quarry.togglePause(owner);
        buildPlatform();
        assertEquals(Material.GREEN_STAINED_GLASS, platformAt(0, 0));
    }

    @Test
    void togglingEnderModeRebuildsThePlatformInEnderColours()
    {
        buildPlatform();
        QuarryFixtures.switchToEnder(world, quarry);
        assertFalse(quarry.isPlatformDone());
        buildPlatform();
        assertEquals(Material.WHITE_STAINED_GLASS, platformAt(quarry.getMinX() - 1, 0));
        assertEquals(Material.PURPLE_STAINED_GLASS, platformAt(0, 0));
    }

    @Test
    void clearingTurnsThePlatformIntoDirtAndSetsTheFlagTheCleanerChecks()
    {
        buildPlatform();
        quarry.resetPlatformCursor();
        for (int i = 0; i < 100 && !quarry.isClearedPlatform(); i++)
            quarry.clearPlatform();
        assertTrue(quarry.isClearedPlatform());
        assertEquals(Material.DIRT, platformAt(0, 0));
        assertEquals(Material.DIRT, platformAt(quarry.getMinX() - 1, quarry.getMinZ() - 1));
    }

    @Test
    void theFlagAccessorsReadAndWriteThePlatformState()
    {
        quarry.setPlatformDone(true);
        quarry.setClearedPlatform(true);
        quarry.setPlatX(7);
        quarry.setPlatZ(-3);
        assertTrue(quarry.isPlatformDone());
        assertTrue(quarry.isClearedPlatform());
        assertEquals(7, quarry.getPlatX());
        assertEquals(-3, quarry.getPlatZ());
    }
}
