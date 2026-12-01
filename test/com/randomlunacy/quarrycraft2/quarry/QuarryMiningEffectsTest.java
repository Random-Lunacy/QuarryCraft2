package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.objects.Messages;
import com.randomlunacy.quarrycraft2.objects.Quarry;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * What a Quarry does with the result of a mining step: pausing, telling its owner (once, until something changes) and
 * recolouring the platform. A 3 x 3 quarry with its chest at (0, 100, 0); mining starts at (-1, 98, -1).
 */
class QuarryMiningEffectsTest
{
    private ServerMock server;
    private World world;
    private PlayerMock owner;
    private Chest chest;
    private Quarry quarry;
    private Location centre;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        MockBukkit.load(QuarryCraft2.class);
        world = server.addSimpleWorld("world");
        owner = server.addPlayer("Owner");
        drain();
        chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        centre = chest.getLocation();
        quarry = new Quarry(chest, owner.getUniqueId());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static String plain(String message)
    {
        return message == null ? null : message.replaceAll("§.", "");
    }

    private void drain()
    {
        while (owner.nextMessage() != null)
        {
            // skip
        }
    }

    private void addFuel()
    {
        chest.getInventory().addItem(new ItemStack(Material.REDSTONE_BLOCK, 1));
    }

    @Test
    void withoutFuelTheQuarryPausesAndTellsTheOwnerOnce()
    {
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        quarry.mineNextBlock();
        assertTrue(quarry.isPaused());
        assertEquals(Material.STONE, world.getBlockAt(-1, 98, -1).getType());
        assertEquals(plain(Messages.getNoFuel(centre)), plain(owner.nextMessage()));
        quarry.mineNextBlock();
        assertNull(owner.nextMessage(), "the owner is only told once");
    }

    @Test
    void outOfFuelRestartsThePlatformSoItShowsThePausedColour()
    {
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        for (int i = 0; i < 100 && !quarry.isPlatformDone(); i++)
            quarry.buildPlatform();
        assertTrue(quarry.isPlatformDone());
        quarry.mineNextBlock();
        assertFalse(quarry.isPlatformDone(), "the platform is rebuilt");
    }

    @Test
    void minedBlocksDoNotPauseOrAnnounceAnything()
    {
        addFuel();
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        quarry.mineNextBlock();
        assertFalse(quarry.isPaused());
        assertEquals(Material.AIR, world.getBlockAt(-1, 98, -1).getType());
        assertNull(owner.nextMessage());
    }

    @Test
    void miningAfterAnAlertTellsTheOwnerItIsRunningAgain()
    {
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        quarry.mineNextBlock(); // no fuel: paused and alerted
        drain();
        addFuel();
        quarry.setPaused(false);
        quarry.mineNextBlock();
        assertEquals(Material.AIR, world.getBlockAt(-1, 98, -1).getType());
        assertEquals(plain(Messages.getQuarryRestarted(centre)), plain(owner.nextMessage()));
        world.getBlockAt(0, 98, -1).setType(Material.STONE);
        quarry.mineNextBlock();
        assertNull(owner.nextMessage(), "and only once");
    }

    private void setPearls(int amount)
    {
        world.getBlockAt(1, 101, 1).setType(Material.CHEST);
        Chest upgrades = (Chest) world.getBlockAt(1, 101, 1).getState();
        upgrades.getInventory().clear();
        if (amount > 0)
            upgrades.getInventory().addItem(new ItemStack(Material.ENDER_PEARL, amount));
    }

    @Test
    void enderPearlsSwitchTheQuarryToEnderModeAndBack()
    {
        assertTrue(quarry.isClassicMode());
        setPearls(3);
        quarry.calculateUpgrades();
        assertTrue(quarry.isClassicMode(), "three pearls are not enough");
        setPearls(4);
        quarry.calculateUpgrades();
        assertFalse(quarry.isClassicMode());
        setPearls(0);
        quarry.calculateUpgrades();
        assertTrue(quarry.isClassicMode());
    }

    @Test
    void aQuarryLoadedInEnderModeKeepsItWhileThePearlsAreThere()
    {
        setPearls(4);
        Quarry ender = new Quarry(chest, -1, 1, -1, 1, false, owner.getUniqueId());
        ender.calculateUpgrades();
        assertFalse(ender.isClassicMode());
    }

    @Test
    void resettingTheCursorLetsTheOwnerHearAboutTheFinishAgain()
    {
        for (int y = world.getMinHeight(); y <= 97; y++)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++)
                    world.getBlockAt(x, y, z).setType(Material.AIR);
        quarry.mineNextBlock();
        assertEquals(plain(Messages.getFinished(centre)), plain(owner.nextMessage()));
        quarry.resetMiningCursor();
        quarry.mineNextBlock();
        assertEquals(plain(Messages.getFinished(centre)), plain(owner.nextMessage()));
    }

    @Test
    void whenNothingIsLeftTheOwnerIsToldItIsFinishedOnce()
    {
        // The mock world has a ground layer; clear the shaft below the quarry so there is really nothing to mine
        for (int y = world.getMinHeight(); y <= 97; y++)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++)
                    world.getBlockAt(x, y, z).setType(Material.AIR);
        quarry.mineNextBlock();
        assertTrue(quarry.isFinished());
        assertEquals(plain(Messages.getFinished(centre)), plain(owner.nextMessage()));
        quarry.mineNextBlock();
        assertNull(owner.nextMessage());
    }

    @Test
    void aDeletedQuarryDoesNotMine()
    {
        addFuel();
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        quarry.setMarkedForDeletion(true);
        quarry.mineNextBlock();
        assertEquals(Material.STONE, world.getBlockAt(-1, 98, -1).getType());
        assertNull(owner.nextMessage());
    }

    @Test
    void enderModeWithoutFuelPausesAndAlertsToo()
    {
        QuarryFixtures.switchToEnder(world, quarry);
        drain();
        world.getBlockAt(-1, 98, -1).setType(Material.IRON_ORE);
        quarry.mineNextBlock();
        assertTrue(quarry.isPaused());
        assertEquals(plain(Messages.getNoFuel(centre)), plain(owner.nextMessage()));
    }

    @Test
    void enderModeMinesValuableBlocksAndSkipsStone()
    {
        addFuel();
        QuarryFixtures.switchToEnder(world, quarry);
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        world.getBlockAt(0, 98, -1).setType(Material.IRON_ORE);
        quarry.mineNextBlock();
        assertEquals(Material.STONE, world.getBlockAt(-1, 98, -1).getType());
        assertEquals(Material.AIR, world.getBlockAt(0, 98, -1).getType());
        assertEquals(900f - 3.0f * 50f, quarry.getStoredEnergy(), 1e-2);
    }

    @Test
    void findNextBlockFollowsTheCurrentMode()
    {
        world.getBlockAt(0, 98, -1).setType(Material.IRON_ORE);
        assertEquals(world.getBlockAt(-1, 98, -1), quarry.findNextBlock(), "classic mode is just the cursor cell, even if empty");
        QuarryFixtures.switchToEnder(world, quarry);
        assertEquals(world.getBlockAt(0, 98, -1), quarry.findNextBlock(), "ender mode skips ahead to the ore");
    }
}
