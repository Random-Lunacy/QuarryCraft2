package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.objects.Quarry;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/**
 * Sealing and clearing glass as driven through a Quarry. A 3 x 3 quarry with its chest at (0, 100, 0): mining starts at
 * (-1, 98, -1). That cell is stone with a water source to its east, so one mining step seals the water (leaving tracked glass at
 * (0, 98, -1)) and mines the stone, leaving the cursor where it is.
 */
class QuarryFluidIntegrationTest
{
    private ServerMock server;
    private World world;
    private Quarry quarry;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        MockBukkit.load(QuarryCraft2.class);
        world = server.addSimpleWorld("world");
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        chest.getInventory().addItem(new ItemStack(Material.REDSTONE_BLOCK, 1));
        quarry = new Quarry(chest, java.util.UUID.randomUUID());
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        world.getBlockAt(0, 98, -1).setBlockData(Bukkit.createBlockData("minecraft:water[level=0]"));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Material at(int x, int y, int z)
    {
        return world.getBlockAt(x, y, z).getType();
    }

    @Test
    void aClassicStepSealsTheWaterNextToTheCellAndMinesIt()
    {
        quarry.mineNextBlock();
        assertEquals(Material.GLASS, at(0, 98, -1), "the water source beside the cursor cell was sealed");
        assertEquals(Material.AIR, at(-1, 98, -1), "the stone was mined");
        assertEquals(900f - 1.5f, quarry.getStoredEnergy(), 1e-3, "only the stone was paid for");
    }

    @Test
    void theNextClassicStepClearsTheSealingGlassForFree()
    {
        quarry.mineNextBlock();
        // The cursor skips the empty cell, clears our glass, and stops at the next block, which is the only thing paid for
        world.getBlockAt(1, 98, -1).setType(Material.STONE);
        float before = quarry.getStoredEnergy();
        quarry.mineNextBlock();
        assertEquals(Material.AIR, at(0, 98, -1), "our glass is gone");
        assertEquals(Material.AIR, at(1, 98, -1), "the stone after it was mined");
        assertEquals(before - 1.5f, quarry.getStoredEnergy(), 1e-3, "clearing our own glass costs nothing, the stone costs 1.5");
    }

    @Test
    void realGlassInTheQuarryIsMinedAndPaidForInClassicMode()
    {
        quarry.mineNextBlock();
        quarry.mineNextBlock(); // clears our glass; the rest of the area is air, so the cursor runs to the end
        quarry.resetMiningCursor();
        world.getBlockAt(1, 98, -1).setType(Material.GLASS);
        float before = quarry.getStoredEnergy();
        quarry.mineNextBlock();
        assertEquals(Material.AIR, at(1, 98, -1));
        assertEquals(before - 0.3f, quarry.getStoredEnergy(), 1e-3, "real glass is an ordinary block (hardness 0.3)");
    }

    @Test
    void togglingToEnderModeKeepsTheTrackedGlassAndClearsItForFree()
    {
        quarry.mineNextBlock();
        assertEquals(Material.GLASS, at(0, 98, -1));
        // Ender mode skips air, stone and the like, so iron ore right after the glass is the first thing it mines
        world.getBlockAt(1, 98, -1).setType(Material.IRON_ORE);
        float before = quarry.getStoredEnergy();

        QuarryFixtures.switchToEnder(world, quarry);
        quarry.mineNextBlock();

        assertEquals(Material.AIR, at(0, 98, -1), "the glass we placed is gone");
        assertEquals(Material.AIR, at(1, 98, -1), "the iron ore was mined");
        assertEquals(before - 3.0f * 50f, quarry.getStoredEnergy(), 1e-2,
                "ender mode paid for the ore (3.0 x 50) and nothing for our glass");
    }

    @Test
    void realGlassIsStillMinedInEnderMode()
    {
        QuarryFixtures.switchToEnder(world, quarry);
        world.getBlockAt(0, 98, 0).setType(Material.GLASS);
        quarry.setStoredEnergy(100f);
        float before = quarry.getStoredEnergy();
        quarry.mineNextBlock();
        assertEquals(Material.AIR, at(0, 98, 0));
        assertEquals(before - 0.3f * 50f, quarry.getStoredEnergy(), 1e-2, "real glass costs hardness x 50 in ender mode");
    }
}
