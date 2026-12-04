package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Waterlogged;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/**
 * Footprint x and z -5..5. The cursor cell is at (0, 50, 0) unless a test says otherwise. Water and lava are placed as sources
 * (level 0) or as flowing fluid (level above 0).
 */
class FluidSealerTest
{
    private ServerMock server;
    private World world;
    private QuarryBounds bounds;
    private List<Material> plants;
    private List<Block> harvested;
    private boolean canPay;
    private boolean passable;
    private FluidSealer sealer;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        bounds = new QuarryBounds(-5, 5, -5, 5);
        plants = List.of(Material.SEAGRASS, Material.KELP);
        harvested = new ArrayList<>();
        canPay = true;
        passable = true;
        Predicate<Block> isPassable = block -> passable;
        sealer = new FluidSealer(() -> bounds, () -> plants, plant ->
        {
            harvested.add(plant);
            return canPay;
        }, isPassable);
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

    private void fluid(Material m, int x, int y, int z, int level)
    {
        String name = m == Material.WATER ? "water" : "lava";
        at(x, y, z).setBlockData(Bukkit.createBlockData("minecraft:" + name + "[level=" + level + "]"));
    }

    private void source(Material m, int x, int y, int z)
    {
        fluid(m, x, y, z, 0);
    }

    private Block cursor()
    {
        return at(0, 50, 0);
    }

    private static final BlockFace[] SEALED_FACES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST,
            BlockFace.UP};

    // ---- sources inside the footprint ----

    @ParameterizedTest
    @EnumSource(value = BlockFace.class, names = {"NORTH", "EAST", "SOUTH", "WEST", "UP"})
    void aWaterSourceBesideOrAboveTheCursorCellBecomesTrackedGlass(BlockFace face)
    {
        Block neighbour = cursor().getRelative(face);
        source(Material.WATER, neighbour.getX(), neighbour.getY(), neighbour.getZ());
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.GLASS, neighbour.getType(), face.name());
        assertEquals(1, sealer.trackedGlass());
    }

    @Test
    void aSourceBelowTheCursorCellIsLeftAlone()
    {
        source(Material.WATER, 0, 49, 0);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.WATER, at(0, 49, 0).getType());
        assertEquals(0, sealer.trackedGlass());
    }

    @Test
    void flowingWaterInsideTheFootprintIsLeftAlone()
    {
        fluid(Material.WATER, 1, 50, 0, 3);
        fluid(Material.WATER, 0, 51, 0, 7);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.WATER, at(1, 50, 0).getType());
        assertEquals(Material.WATER, at(0, 51, 0).getType());
        assertEquals(0, sealer.trackedGlass());
    }

    @Test
    void waterSourcesBehindTheCursorAreSealedLikeAnyOther()
    {
        // West is lower x: the cells the cursor has already passed
        source(Material.WATER, -1, 50, 0);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.GLASS, at(-1, 50, 0).getType());
        assertEquals(Material.AIR, cursor().getType(), "the cursor cell itself is not changed");
    }

    @Test
    void otherBlocksNextToTheCursorCellAreLeftAlone()
    {
        for (BlockFace face : SEALED_FACES)
            cursor().getRelative(face).setType(Material.STONE);
        sealer.seal(Material.WATER, cursor());
        for (BlockFace face : SEALED_FACES)
            assertEquals(Material.STONE, cursor().getRelative(face).getType());
        assertEquals(0, sealer.trackedGlass());
    }

    @Test
    void sealingWaterIgnoresLavaAndTheOtherWayRound()
    {
        source(Material.LAVA, 1, 50, 0);
        source(Material.WATER, -1, 50, 0);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.LAVA, at(1, 50, 0).getType());
        assertEquals(Material.GLASS, at(-1, 50, 0).getType());
        sealer.seal(Material.LAVA, cursor());
        assertEquals(Material.GLASS, at(1, 50, 0).getType());
    }

    @Test
    void flowingLavaInsideIsLeftAloneToo()
    {
        fluid(Material.LAVA, 0, 50, 1, 4);
        sealer.seal(Material.LAVA, cursor());
        assertEquals(Material.LAVA, at(0, 50, 1).getType());
    }

    // ---- the footprint edge ----

    @Test
    void aSourceJustOutsideTheFootprintBecomesGlassThatIsNotTracked()
    {
        Block edgeCell = at(5, 50, 0);
        source(Material.WATER, 6, 50, 0);
        sealer.seal(Material.WATER, edgeCell);
        assertEquals(Material.GLASS, at(6, 50, 0).getType());
        assertEquals(0, sealer.trackedGlass(), "the border stays for good");
    }

    @Test
    void flowingWaterJustOutsideTheFootprintIsSealedToo()
    {
        Block edgeCell = at(0, 50, -5);
        fluid(Material.WATER, 0, 50, -6, 5);
        sealer.seal(Material.WATER, edgeCell);
        assertEquals(Material.GLASS, at(0, 50, -6).getType());
        assertEquals(0, sealer.trackedGlass());
    }

    @Test
    void lavaOutsideTheFootprintIsSealedToo()
    {
        Block edgeCell = at(-5, 50, 0);
        fluid(Material.LAVA, -6, 50, 0, 2);
        sealer.seal(Material.LAVA, edgeCell);
        assertEquals(Material.GLASS, at(-6, 50, 0).getType());
    }

    // ---- the cursor cell itself ----

    @Test
    void aSourceAtTheCursorCellBecomesTrackedGlass()
    {
        source(Material.WATER, 0, 50, 0);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.GLASS, cursor().getType());
        assertEquals(1, sealer.trackedGlass());
    }

    @Test
    void flowingWaterAtTheCursorCellIsLeftAlone()
    {
        fluid(Material.WATER, 0, 50, 0, 4);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.WATER, cursor().getType());
        assertEquals(0, sealer.trackedGlass());
    }

    @Test
    void aSourceAtTheCursorCellAndNextToItAreBothSealed()
    {
        source(Material.WATER, 0, 50, 0);
        source(Material.WATER, 1, 50, 0);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.GLASS, cursor().getType());
        assertEquals(Material.GLASS, at(1, 50, 0).getType());
        assertEquals(2, sealer.trackedGlass());
    }

    // ---- plants and waterlogged blocks ----

    @Test
    void anInteriorPlantIsHarvestedThenSealed()
    {
        at(1, 50, 0).setType(Material.SEAGRASS);
        sealer.seal(Material.WATER, cursor());
        assertEquals(List.of(at(1, 50, 0)), harvested);
        assertEquals(Material.GLASS, at(1, 50, 0).getType());
        assertEquals(1, sealer.trackedGlass());
    }

    @Test
    void anInteriorPlantIsLeftAloneWhenTheHarvesterCannotPay()
    {
        canPay = false;
        at(1, 50, 0).setType(Material.KELP);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.KELP, at(1, 50, 0).getType());
        assertEquals(0, sealer.trackedGlass());
    }

    @Test
    void aPlantOutsideTheFootprintIsSealedWithoutBeingHarvested()
    {
        at(6, 50, 0).setType(Material.SEAGRASS);
        sealer.seal(Material.WATER, at(5, 50, 0));
        assertTrue(harvested.isEmpty());
        assertEquals(Material.GLASS, at(6, 50, 0).getType());
        assertEquals(0, sealer.trackedGlass());
    }

    @Test
    void onlyTheConfiguredPlantsCount()
    {
        plants = List.of(Material.SEAGRASS);
        at(1, 50, 0).setType(Material.KELP);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.KELP, at(1, 50, 0).getType());
        plants = List.of(Material.KELP);
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.GLASS, at(1, 50, 0).getType());
    }

    @Test
    void aPassableWaterloggedBlockIsHarvestedAndSealed()
    {
        at(0, 50, 1).setBlockData(Bukkit.createBlockData("minecraft:rail[waterlogged=true]"));
        sealer.seal(Material.WATER, cursor());
        assertEquals(1, harvested.size());
        assertEquals(Material.GLASS, at(0, 50, 1).getType());
    }

    @ParameterizedTest
    @CsvSource({"0,0, 0,1", "0,0, -1,0", "5,0, 6,0", "0,-5, 0,-6"})
    void aSolidWaterloggedBlockIsDrainedAndKept(int cursorX, int cursorZ, int x, int z)
    {
        passable = false;
        // Ahead of the cursor, behind it, and outside the footprint
        Block cell = at(cursorX, 50, cursorZ);
        Block slab = at(x, 50, z);
        slab.setBlockData(Bukkit.createBlockData("minecraft:oak_slab[waterlogged=true]"));
        sealer.seal(Material.WATER, cell);
        assertEquals(Material.OAK_SLAB, slab.getType(), "the block stays");
        assertFalse(((Waterlogged) slab.getBlockData()).isWaterlogged(), "but holds no water");
        assertEquals(0, sealer.trackedGlass(), "and no glass is placed");
        assertTrue(harvested.isEmpty(), "it is mined, and paid for, when the cursor reaches it");
    }

    @Test
    void drainingKeepsTheRestOfTheBlockState()
    {
        passable = false;
        at(0, 50, 1).setBlockData(Bukkit.createBlockData("minecraft:oak_slab[type=top,waterlogged=true]"));
        sealer.seal(Material.WATER, cursor());
        assertEquals(Bukkit.createBlockData("minecraft:oak_slab[type=top,waterlogged=false]"), at(0, 50, 1).getBlockData());
    }

    @Test
    void sealingLavaDoesNotDrainWaterloggedBlocks()
    {
        passable = false;
        at(0, 50, 1).setBlockData(Bukkit.createBlockData("minecraft:oak_slab[waterlogged=true]"));
        sealer.seal(Material.LAVA, cursor());
        assertTrue(((Waterlogged) at(0, 50, 1).getBlockData()).isWaterlogged());
    }

    @Test
    void aBlockThatCouldBeWaterloggedButIsNotIsLeftAlone()
    {
        at(0, 50, 1).setBlockData(Bukkit.createBlockData("minecraft:rail[waterlogged=false]"));
        sealer.seal(Material.WATER, cursor());
        assertEquals(Material.RAIL, at(0, 50, 1).getType());
    }

    // ---- clearing our own glass ----

    @Test
    void trackedGlassIsClearedToAirAndForgotten()
    {
        source(Material.WATER, 1, 50, 0);
        sealer.seal(Material.WATER, cursor());
        assertTrue(sealer.clearPlacedGlass(at(1, 50, 0)));
        assertEquals(Material.AIR, at(1, 50, 0).getType());
        assertEquals(0, sealer.trackedGlass());
        assertFalse(sealer.clearPlacedGlass(at(1, 50, 0)), "already cleared");
    }

    @Test
    void realGlassIsNotCleared()
    {
        at(1, 50, 0).setType(Material.GLASS);
        assertFalse(sealer.clearPlacedGlass(at(1, 50, 0)));
        assertEquals(Material.GLASS, at(1, 50, 0).getType());
    }

    @Test
    void aTrackedPositionThatNowHoldsSomethingElseIsLeftAloneAndForgotten()
    {
        source(Material.WATER, 1, 50, 0);
        sealer.seal(Material.WATER, cursor());
        at(1, 50, 0).setType(Material.STONE);
        assertFalse(sealer.clearPlacedGlass(at(1, 50, 0)));
        assertEquals(Material.STONE, at(1, 50, 0).getType());
        assertEquals(0, sealer.trackedGlass());
    }

    @Test
    void glassNextToTrackedGlassIsStillReal()
    {
        source(Material.WATER, 1, 50, 0);
        sealer.seal(Material.WATER, cursor());
        at(2, 50, 0).setType(Material.GLASS);
        assertFalse(sealer.clearPlacedGlass(at(2, 50, 0)));
        assertEquals(Material.GLASS, at(2, 50, 0).getType());
    }

    @Test
    void sealingTheSameNeighbourTwiceTracksItOnce()
    {
        source(Material.WATER, 1, 50, 0);
        sealer.seal(Material.WATER, cursor());
        sealer.seal(Material.WATER, cursor());
        assertEquals(1, sealer.trackedGlass());
    }
}
