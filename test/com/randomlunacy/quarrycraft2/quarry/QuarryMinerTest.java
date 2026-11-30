package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/**
 * A 3 x 3 footprint (x and z -1..1) with the chest at y 100, so mining starts at (-1, 98, -1) and the bottom layer is y 96 (three
 * layers of nine cells). The cursor walks x, then z, then down.
 */
class QuarryMinerTest
{
    private static final int CY = 100;

    private ServerMock server;
    private World world;
    private QuarryBounds bounds;
    private MiningCursor cursor;
    private FluidSealer sealer;
    private QuarryOutput output;
    private QuarryMiner miner;
    private double energy;
    private boolean passable;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        // The mock world has a ground layer near y 4; keep the test area well above it
        bounds = new QuarryBounds(-1, 1, -1, 1);
        cursor = new MiningCursor(() -> bounds, CY, 96);
        sealer = new FluidSealer(() -> bounds, () -> List.of(), plant -> true, block -> true);
        ChunkTickets tickets = new ChunkTickets(chunk -> true, chunk ->
        {
        });
        output = new QuarryOutput(world, new Location(world, 0, CY, 0), () -> bounds, () -> QuarryUpgrades.NONE,
                item -> new ItemStack(Material.AIR), tickets);
        energy = 1000;
        passable = false;
        miner = new QuarryMiner(world, cursor, sealer, output, new QuarryMiner.FuelSource()
        {
            @Override
            public boolean hasFuel(float needed)
            {
                return energy >= needed;
            }

            @Override
            public void consumeFuel(float used)
            {
                energy -= used;
            }
        }, block -> passable);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Block at(int x, int y, int z)
    {
        return world.getBlockAt(x, y, z);
    }

    private QuarryMiner.Result classic()
    {
        return miner.step(true, 1.0f, false);
    }

    private QuarryMiner.Result ender()
    {
        return miner.step(false, 1.0f, false);
    }

    // ---- classic mode: finding and mining ----

    @Test
    void theFirstSolidBlockAtTheCursorIsMinedAndPaidFor()
    {
        at(-1, 98, -1).setType(Material.STONE);
        assertEquals(QuarryMiner.Result.MINED, classic());
        assertEquals(Material.AIR, at(-1, 98, -1).getType());
        assertEquals(1000 - 1.5, energy, 1e-3);
    }

    @Test
    void theCostIsHardnessTimesTheEnergyModifier()
    {
        at(-1, 98, -1).setType(Material.STONE);
        miner.step(true, 0.5f, false);
        assertEquals(1000 - 0.75, energy, 1e-3);
    }

    @Test
    void emptyCellsAreSkippedUntilABlockIsFound()
    {
        at(1, 98, -1).setType(Material.STONE);
        assertEquals(QuarryMiner.Result.MINED, classic());
        assertEquals(Material.AIR, at(1, 98, -1).getType());
        assertEquals(1, cursor.getX(), "the cursor stays on the cell it mined");
        assertEquals(98, cursor.getY());
        assertEquals(-1, cursor.getZ());
    }

    @Test
    void theCursorMovesOnToTheNextRowAndLayerWhenCellsAreEmpty()
    {
        at(0, 97, 0).setType(Material.DIRT);
        assertEquals(QuarryMiner.Result.MINED, classic());
        assertEquals(Material.AIR, at(0, 97, 0).getType());
        assertEquals(97, cursor.getY());
        assertEquals(0, cursor.getX());
        assertEquals(0, cursor.getZ());
        assertEquals(1000 - 0.5, energy, 1e-3, "dirt has hardness 0.5");
    }

    @Test
    void bedrockWaterAndLavaAreSkippedInClassicMode()
    {
        at(-1, 98, -1).setType(Material.BEDROCK);
        at(0, 98, -1).setBlockData(Bukkit.createBlockData("minecraft:water[level=3]"));
        at(1, 98, -1).setBlockData(Bukkit.createBlockData("minecraft:lava[level=2]"));
        at(-1, 98, 0).setType(Material.STONE);
        assertEquals(QuarryMiner.Result.MINED, classic());
        assertEquals(Material.BEDROCK, at(-1, 98, -1).getType());
        assertEquals(Material.AIR, at(-1, 98, 0).getType());
    }

    @Test
    void theStepOnlyMinesOneBlock()
    {
        at(-1, 98, -1).setType(Material.STONE);
        at(0, 98, -1).setType(Material.STONE);
        classic();
        assertEquals(Material.STONE, at(0, 98, -1).getType());
    }

    @Test
    void realGlassIsAnOrdinaryBlockThatIsPaidFor()
    {
        at(-1, 98, -1).setType(Material.GLASS);
        assertEquals(QuarryMiner.Result.MINED, classic());
        assertEquals(1000 - 0.3, energy, 1e-3);
    }

    // ---- classic mode: sealing fluid ----

    @Test
    void aWaterSourceNextToTheCursorCellIsSealedByTheStep()
    {
        at(-1, 98, -1).setType(Material.STONE);
        at(0, 98, -1).setBlockData(Bukkit.createBlockData("minecraft:water[level=0]"));
        classic();
        assertEquals(Material.GLASS, at(0, 98, -1).getType());
        assertEquals(1, sealer.trackedGlass());
    }

    @Test
    void lavaNextToTheCursorCellIsSealedToo()
    {
        at(-1, 98, -1).setType(Material.STONE);
        at(-1, 98, 0).setBlockData(Bukkit.createBlockData("minecraft:lava[level=0]"));
        classic();
        assertEquals(Material.GLASS, at(-1, 98, 0).getType());
    }

    @Test
    void aSourceAtTheCursorCellIsTurnedToGlassAndClearedWithoutPaying()
    {
        at(-1, 98, -1).setBlockData(Bukkit.createBlockData("minecraft:water[level=0]"));
        at(0, 98, -1).setType(Material.STONE);
        assertEquals(QuarryMiner.Result.MINED, classic());
        assertEquals(Material.AIR, at(-1, 98, -1).getType());
        assertEquals(0, sealer.trackedGlass());
        assertEquals(1000 - 1.5, energy, 1e-3, "only the stone is paid for");
    }

    @Test
    void theSealingGlassIsClearedForFreeWhenTheCursorReachesIt()
    {
        at(-1, 98, -1).setType(Material.STONE);
        at(0, 98, -1).setBlockData(Bukkit.createBlockData("minecraft:water[level=0]"));
        at(1, 98, -1).setType(Material.STONE);
        classic(); // mines the first stone and seals the water beside it
        double after = energy;
        assertEquals(QuarryMiner.Result.MINED, classic()); // clears our glass, then mines the second stone
        assertEquals(Material.AIR, at(0, 98, -1).getType());
        assertEquals(after - 1.5, energy, 1e-3, "our glass cost nothing");
    }

    // ---- classic mode: the end, fuel and space ----

    @Test
    void whenNothingIsLeftTheStepIsFinishedAndTheCursorIsOnTheLastCell()
    {
        assertEquals(QuarryMiner.Result.FINISHED, classic());
        assertTrue(cursor.isAtLastCell());
        assertEquals(1000, energy, 1e-6);
    }

    @Test
    void aFinishedStepDoesNotSweepDroppedItems()
    {
        world.dropItem(new Location(world, 1, 96, 1), new ItemStack(Material.DIRT, 1));
        assertEquals(QuarryMiner.Result.FINISHED, classic());
        assertEquals(0, output.queued());
    }

    @Test
    void withoutFuelNothingIsMinedAndTheCursorStays()
    {
        energy = 1;
        at(1, 98, -1).setType(Material.STONE);
        assertEquals(QuarryMiner.Result.NO_FUEL, classic());
        assertEquals(Material.STONE, at(1, 98, -1).getType());
        assertEquals(1, cursor.getX());
        assertEquals(1, energy, 1e-6);
    }

    @Test
    void aMinedBlockThatCannotBeStoredIsStillRemovedAndPaidForButReportsNoSpace()
    {
        output.queue(new ItemStack(Material.COBBLESTONE, 1)); // stuck: there is no chest to take it
        at(-1, 98, -1).setType(Material.STONE);
        assertEquals(QuarryMiner.Result.NO_SPACE, classic());
        assertEquals(Material.AIR, at(-1, 98, -1).getType());
        assertEquals(1000 - 1.5, energy, 1e-3);
    }

    @Test
    void itemsLyingNearTheMinedBlockAreSweptIntoTheQueue()
    {
        at(-1, 98, -1).setType(Material.STONE);
        world.dropItem(new Location(world, -1, 98, -1), new ItemStack(Material.POINTED_DRIPSTONE, 2));
        classic();
        assertEquals(1, output.queued());
    }

    @Test
    void itemsAreAlsoSweptWhenThereIsNoFuel()
    {
        energy = 0;
        at(-1, 98, -1).setType(Material.STONE);
        world.dropItem(new Location(world, -1, 98, -1), new ItemStack(Material.POINTED_DRIPSTONE, 2));
        assertEquals(QuarryMiner.Result.NO_FUEL, classic());
        assertEquals(1, output.queued());
    }

    // ---- ender mode ----

    @ParameterizedTest
    @EnumSource(value = Material.class, names = {"BEDROCK", "AIR", "WATER", "LAVA", "SHORT_GRASS", "GRASS_BLOCK", "DIRT_PATH",
            "STONE", "COBBLESTONE", "DIRT", "COARSE_DIRT"})
    void theIgnoredMaterialsAreRecognised(Material m)
    {
        assertTrue(QuarryMiner.isIgnored(m));
    }

    @Test
    void otherMaterialsAreNotIgnored()
    {
        assertFalse(QuarryMiner.isIgnored(Material.IRON_ORE));
        assertFalse(QuarryMiner.isIgnored(Material.GRAVEL));
        assertFalse(QuarryMiner.isIgnored(Material.GLASS));
        assertFalse(QuarryMiner.isIgnored(Material.DEEPSLATE));
    }

    @Test
    void enderModeSkipsIgnoredBlocksAndMinesTheFirstValuableOne()
    {
        at(-1, 98, -1).setType(Material.STONE);
        at(0, 98, -1).setType(Material.DIRT);
        at(1, 98, -1).setType(Material.COBBLESTONE);
        at(-1, 98, 0).setType(Material.IRON_ORE);
        assertEquals(QuarryMiner.Result.MINED, ender());
        assertEquals(Material.STONE, at(-1, 98, -1).getType(), "ignored blocks are left in place");
        assertEquals(Material.DIRT, at(0, 98, -1).getType());
        assertEquals(Material.AIR, at(-1, 98, 0).getType());
    }

    @Test
    void enderModeCostsFiftyTimesAsMuch()
    {
        at(-1, 98, -1).setType(Material.IRON_ORE);
        ender();
        assertEquals(1000 - 3.0 * 50, energy, 1e-2);
    }

    @Test
    void enderModeLeavesAirBehindUnlessTheNetherStarReplacesWithDirt()
    {
        at(-1, 98, -1).setType(Material.IRON_ORE);
        miner.step(false, 1.0f, false);
        assertEquals(Material.AIR, at(-1, 98, -1).getType());

        at(0, 98, -1).setType(Material.IRON_ORE);
        miner.step(false, 1.0f, true);
        assertEquals(Material.DIRT, at(0, 98, -1).getType(), "a solid block is replaced by dirt");
    }

    @Test
    void aPassableBlockIsNotReplacedByDirt()
    {
        passable = true;
        at(-1, 98, -1).setType(Material.GRAVEL);
        miner.step(false, 1.0f, true);
        assertEquals(Material.AIR, at(-1, 98, -1).getType());
    }

    @Test
    void enderModeDoesNotSealFluid()
    {
        at(-1, 98, -1).setType(Material.IRON_ORE);
        at(0, 98, -1).setBlockData(Bukkit.createBlockData("minecraft:water[level=0]"));
        ender();
        assertEquals(Material.WATER, at(0, 98, -1).getType());
        assertEquals(0, sealer.trackedGlass());
    }

    @Test
    void enderModeClearsGlassTheQuarryPlacedWithoutPayingForIt()
    {
        at(-1, 98, -1).setType(Material.STONE);
        at(0, 98, -1).setBlockData(Bukkit.createBlockData("minecraft:water[level=0]"));
        classic(); // leaves sealing glass at (0, 98, -1)
        at(1, 98, -1).setType(Material.IRON_ORE);
        double after = energy;
        cursor.reset();
        assertEquals(QuarryMiner.Result.MINED, ender());
        assertEquals(Material.AIR, at(0, 98, -1).getType());
        assertEquals(after - 3.0 * 50, energy, 1e-2, "ender mode paid for the ore only");
    }

    @Test
    void enderModeFinishesWhenEverythingLeftIsIgnored()
    {
        at(0, 98, 0).setType(Material.STONE);
        at(0, 97, 0).setType(Material.DIRT);
        assertEquals(QuarryMiner.Result.FINISHED, ender());
        assertTrue(cursor.isAtLastCell());
    }

    @Test
    void enderModeMinesAnIgnoredBlockOnTheVeryLastCellBecauseItStopsThere()
    {
        // Existing behaviour: the search stops on the last cell whatever it is, and that cell is then mined
        at(1, 96, 1).setType(Material.STONE);
        assertEquals(QuarryMiner.Result.MINED, ender());
        assertEquals(Material.AIR, at(1, 96, 1).getType());
        assertEquals(1000 - 1.5 * 50, energy, 1e-2);
    }

    @Test
    void enderModeWithoutFuelMinesNothing()
    {
        energy = 10;
        at(-1, 98, -1).setType(Material.IRON_ORE);
        assertEquals(QuarryMiner.Result.NO_FUEL, ender());
        assertEquals(Material.IRON_ORE, at(-1, 98, -1).getType());
    }

    @Test
    void enderModeWithNoSpaceStillRemovesTheBlock()
    {
        output.queue(new ItemStack(Material.COBBLESTONE, 1));
        at(-1, 98, -1).setType(Material.IRON_ORE);
        assertEquals(QuarryMiner.Result.NO_SPACE, ender());
        assertEquals(Material.AIR, at(-1, 98, -1).getType());
    }

    // ---- findNextBlock ----

    @Test
    void findNextBlockInClassicModeIsTheCursorCell()
    {
        at(-1, 98, -1).setType(Material.STONE);
        assertEquals(at(-1, 98, -1), miner.findNextBlock(true));
        assertEquals(-1, cursor.getX());
    }

    @Test
    void findNextBlockInClassicModeDoesNotSkipEmptyCellsOrSealFluid()
    {
        at(0, 98, -1).setBlockData(Bukkit.createBlockData("minecraft:water[level=0]"));
        assertEquals(at(-1, 98, -1), miner.findNextBlock(true), "an empty cell is returned as it is");
        assertEquals(-1, cursor.getX());
        assertEquals(Material.WATER, at(0, 98, -1).getType(), "nothing was sealed");
    }

    @Test
    void findNextBlockInEnderModeSkipsIgnoredBlocks()
    {
        at(-1, 98, 0).setType(Material.IRON_ORE);
        assertEquals(at(-1, 98, 0), miner.findNextBlock(false));
        assertEquals(0, cursor.getZ());
    }
}
