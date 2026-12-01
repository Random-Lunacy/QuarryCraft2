package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.objects.Quarry;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** On its very first tick a quarry must already apply the upgrades in its upgrade chests (#104). */
class QuarryFirstTickTest
{
    private ServerMock server;
    private World world;
    private Chest chest;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        MockBukkit.load(QuarryCraft2.class);
        world = server.addSimpleWorld("world");
        chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        chest.getInventory().addItem(new ItemStack(Material.REDSTONE_BLOCK, 1));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void upgradeChest(Material m, int amount)
    {
        world.getBlockAt(1, 101, 1).setType(Material.CHEST);
        ((Chest) world.getBlockAt(1, 101, 1).getState()).getInventory().addItem(new ItemStack(m, amount));
    }

    private int minedCells(int fromY, int toY)
    {
        int air = 0;
        for (int y = fromY; y >= toY; y--)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++)
                    if (world.getBlockAt(x, y, z).getType().equals(Material.AIR))
                        air++;
        return air;
    }

    @Test
    void theGoldDiscountAppliesToTheFirstBlockMined()
    {
        upgradeChest(Material.GOLD_BLOCK, 64);
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        Quarry quarry = new Quarry(chest, java.util.UUID.randomUUID());
        quarry.run();
        assertEquals(Material.AIR, world.getBlockAt(-1, 98, -1).getType());
        float discounted = 1.5f * (101f - 64f) / 101f;
        assertEquals(900f - discounted, quarry.getStoredEnergy(), 1e-3, "the first block already got the 64 gold block discount");
    }

    @Test
    void withoutGoldTheFirstBlockCostsItsFullHardness()
    {
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        Quarry quarry = new Quarry(chest, java.util.UUID.randomUUID());
        quarry.run();
        assertEquals(900f - 1.5f, quarry.getStoredEnergy(), 1e-3);
    }

    @Test
    void theDiamondUpgradeMinesTenBlocksOnTheFirstCycle()
    {
        upgradeChest(Material.DIAMOND_BLOCK, 36);
        for (int y = 98; y >= 97; y--)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++)
                    world.getBlockAt(x, y, z).setType(Material.STONE);
        Quarry quarry = new Quarry(chest, java.util.UUID.randomUUID());
        quarry.run();
        assertEquals(10, minedCells(98, 97), "36 diamond blocks give 10 blocks per cycle, from the first cycle");
    }

    @Test
    void withoutDiamondsOnlyOneBlockIsMinedPerCycle()
    {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++)
                world.getBlockAt(x, 98, z).setType(Material.STONE);
        Quarry quarry = new Quarry(chest, java.util.UUID.randomUUID());
        quarry.run();
        assertEquals(1, minedCells(98, 98));
    }

    @Test
    void upgradesAddedLaterAreReadWithinTenTicksAndUsedOnTheNextCycle()
    {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++)
                for (int y = 98; y >= 96; y--)
                    world.getBlockAt(x, y, z).setType(Material.STONE);
        Quarry quarry = new Quarry(chest, java.util.UUID.randomUUID());
        quarry.run(); // tick 0 mines one block; the next cycle is at tick 20 (delay 20)
        upgradeChest(Material.DIAMOND_BLOCK, 36);
        for (int tick = 1; tick < 20; tick++)
            quarry.run(); // the diamonds are read at tick 10
        int before = minedCells(98, 96);
        quarry.run(); // tick 20
        assertEquals(before + 10, minedCells(98, 96), "ten blocks in one cycle once the diamonds are read");
    }
}
