package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.objects.Quarry;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The break/interact rules as seen through a Quarry, with real players and permissions (as in the live tests of #72). */
class QuarryPermissionsTest
{
    private ServerMock server;
    private World world;
    private QuarryCraft2 plugin;
    private Quarry quarry;

    private PlayerMock owner;
    private PlayerMock other;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(QuarryCraft2.class);
        world = server.addSimpleWorld("world");
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 2, 2, 2, 2);
        owner = server.addPlayer("NepoKama");
        other = server.addPlayer("Someone");
        quarry = new Quarry(chest, owner.getUniqueId());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void grant(PlayerMock p, String permission, boolean value)
    {
        p.addAttachment(plugin, permission, value);
    }

    private Location at(int x, int y, int z)
    {
        return new Location(world, x, y, z);
    }

    @Test
    void ownerWithUseMayBreakAQuarryBlockButNotThePlatform()
    {
        grant(owner, QuarryCraft2.USE_QUARRIES_PERMISSION, true);
        assertTrue(quarry.canBreak(at(1, 100, 1), owner));
        assertFalse(quarry.canBreak(at(0, 99, 0), owner));
        assertTrue(quarry.canInteractAt(at(1, 100, 1), owner));
    }

    @Test
    void ownershipIsTheStoredUuid()
    {
        assertTrue(quarry.isOwner(owner));
        assertFalse(quarry.isOwner(other));
        assertEquals(owner.getUniqueId(), quarry.getOwner());
    }

    @Test
    void nonOwnerWithUseIsRefusedInsideTheQuarry()
    {
        grant(other, QuarryCraft2.USE_QUARRIES_PERMISSION, true);
        assertFalse(quarry.canBreak(at(1, 100, 1), other));
        assertFalse(quarry.canBreak(at(0, 99, 0), other));
        assertFalse(quarry.canInteractAt(at(1, 100, 1), other));
    }

    @Test
    void nonOwnerWithUseMayBreakBlocksFarFromTheQuarry()
    {
        grant(other, QuarryCraft2.USE_QUARRIES_PERMISSION, true);
        assertTrue(quarry.canBreak(at(20, 100, 20), other));
        assertTrue(quarry.canInteractAt(at(20, 100, 20), other));
    }

    @Test
    void useAllLetsANonOwnerUseTheQuarryButStillNotBreakThePlatform()
    {
        grant(other, QuarryCraft2.USE_ALL_QUARRIES_PERMISSION, true);
        assertTrue(quarry.canBreak(at(1, 100, 1), other));
        assertTrue(quarry.canInteractAt(at(1, 100, 1), other));
        assertFalse(quarry.canBreak(at(0, 99, 0), other));
    }

    @Test
    void ownerWithoutUseIsRefusedLikeAnyoneElse()
    {
        grant(owner, QuarryCraft2.USE_QUARRIES_PERMISSION, false);
        assertFalse(quarry.canBreak(at(1, 100, 1), owner));
        assertFalse(quarry.canInteractAt(at(1, 100, 1), owner));
    }

    @Test
    void ownerNameIsMatchedExactly()
    {
        PlayerMock lowerCase = server.addPlayer("nepokama");
        grant(lowerCase, QuarryCraft2.USE_QUARRIES_PERMISSION, true);
        assertTrue(quarry.isOwner(owner));
        assertFalse(quarry.isOwner(lowerCase));
        assertFalse(quarry.canBreak(at(1, 100, 1), lowerCase));
    }
}
