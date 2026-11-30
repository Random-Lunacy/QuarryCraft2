package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Centre chest at (0, 100, 0), so the platform is the layer at y 99. */
class QuarryPlatformTest
{
    private static final int PLATFORM_Y = 99;

    private ServerMock server;
    private World world;
    private QuarryBounds bounds;
    private QuarryPlatform platform;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        bounds = new QuarryBounds(-5, 5, -5, 5);
        platform = new QuarryPlatform(world, new Location(world, 0, 100, 0), () -> bounds);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Material at(int x, int z)
    {
        return world.getBlockAt(x, PLATFORM_Y, z).getType();
    }

    private void buildAll(boolean classic, boolean paused)
    {
        for (int i = 0; i < 100 && !platform.isBuilt(); i++)
            platform.build(classic, paused);
    }

    private void clearAll()
    {
        for (int i = 0; i < 100 && !platform.isCleared(); i++)
            platform.clear();
    }

    // ---- the colour of each cell ----

    @Test
    void borderCellsAreBlackInClassicModeAndWhiteInEnderMode()
    {
        for (int[] c : new int[][] {{-6, 0}, {6, 0}, {0, -6}, {0, 6}, {-6, -6}, {6, 6}})
        {
            assertEquals(Material.BLACK_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, c[0], c[1], true, false), "classic");
            assertEquals(Material.WHITE_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, c[0], c[1], false, false), "ender");
        }
    }

    @Test
    void theBorderColourDoesNotDependOnPause()
    {
        assertEquals(Material.BLACK_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, -6, 0, true, true));
        assertEquals(Material.WHITE_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, -6, 0, false, true));
    }

    @Test
    void theCrossAroundTheCentreShowsTheRunningState()
    {
        // Within 3 blocks of the centre on either axis, but inside the border
        for (int[] c : new int[][] {{0, 0}, {3, 5}, {-3, -5}, {5, 3}, {4, 0}, {0, -4}})
        {
            assertEquals(Material.GREEN_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, c[0], c[1], true, false));
            assertEquals(Material.RED_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, c[0], c[1], true, true));
            assertEquals(Material.PURPLE_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, c[0], c[1], false, false));
            assertEquals(Material.MAGENTA_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, c[0], c[1], false, true));
        }
    }

    @Test
    void cellsOutsideTheCrossAreCyanInClassicModeAndBlackInEnderMode()
    {
        for (int[] c : new int[][] {{4, 4}, {-4, 5}, {5, -5}, {-5, -4}})
        {
            assertEquals(Material.CYAN_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, c[0], c[1], true, false));
            assertEquals(Material.CYAN_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, c[0], c[1], true, true));
            assertEquals(Material.BLACK_STAINED_GLASS, QuarryPlatform.glassFor(bounds, 0, 0, c[0], c[1], false, false));
        }
    }

    @Test
    void theCrossIsMeasuredFromTheCentreChestNotTheBounds()
    {
        QuarryBounds offset = new QuarryBounds(95, 105, 95, 105);
        assertEquals(Material.GREEN_STAINED_GLASS, QuarryPlatform.glassFor(offset, 100, 100, 100, 104, true, false));
        assertEquals(Material.CYAN_STAINED_GLASS, QuarryPlatform.glassFor(offset, 100, 100, 96, 96, true, false));
    }

    @Test
    void inASmallQuarryEveryInteriorCellIsOnTheCross()
    {
        QuarryBounds small = new QuarryBounds(-2, 2, -2, 2);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                assertEquals(Material.GREEN_STAINED_GLASS, QuarryPlatform.glassFor(small, 0, 0, x, z, true, false));
    }

    @ParameterizedTest
    @EnumSource(value = Material.class, names = {"BLACK_STAINED_GLASS", "GREEN_STAINED_GLASS", "RED_STAINED_GLASS",
            "CYAN_STAINED_GLASS", "PURPLE_STAINED_GLASS", "MAGENTA_STAINED_GLASS", "WHITE_STAINED_GLASS"})
    void platformGlassIsRecognised(Material m)
    {
        assertTrue(QuarryPlatform.isPlatformGlass(m));
    }

    @Test
    void otherBlocksAreNotPlatformGlass()
    {
        assertFalse(QuarryPlatform.isPlatformGlass(Material.GLASS));
        assertFalse(QuarryPlatform.isPlatformGlass(Material.BLUE_STAINED_GLASS));
        assertFalse(QuarryPlatform.isPlatformGlass(Material.STONE));
        assertFalse(QuarryPlatform.isPlatformGlass(Material.AIR));
    }

    // ---- the cursor ----

    @Test
    void theCursorStartsOneBlockOutsideTheMinimumCorner()
    {
        assertEquals(-6, platform.getX());
        assertEquals(-6, platform.getZ());
        assertFalse(platform.isBuilt());
        assertFalse(platform.isCleared());
    }

    @Test
    void theCursorWalksAlongXThenWrapsToTheNextRow()
    {
        bounds = new QuarryBounds(-2, 2, -1, 1);
        platform.resetCursor();
        assertEquals(-3, platform.getX());
        assertEquals(-2, platform.getZ());
        for (int i = 0; i < 6; i++)
            platform.moveCursor();
        assertEquals(3, platform.getX());
        assertEquals(-2, platform.getZ());
        platform.moveCursor();
        assertEquals(-3, platform.getX());
        assertEquals(-1, platform.getZ());
    }

    @Test
    void theCursorIsDoneAfterVisitingEveryCellOfTheFootprintAndItsBorder()
    {
        bounds = new QuarryBounds(-2, 2, -1, 1);
        platform.resetCursor();
        int cells = (5 + 2) * (3 + 2);
        for (int i = 0; i < cells - 1; i++)
        {
            platform.moveCursor();
            assertFalse(platform.isBuilt(), "after move " + (i + 1));
        }
        platform.moveCursor();
        assertTrue(platform.isBuilt());
        assertEquals(3, platform.getX());
        assertEquals(2, platform.getZ());
        platform.moveCursor();
        assertEquals(3, platform.getX(), "no further movement once done");
        assertEquals(2, platform.getZ());
    }

    @Test
    void theBreakerCursorWalksTheSameWayButSetsTheClearedFlag()
    {
        bounds = new QuarryBounds(-2, 2, -1, 1);
        platform.resetCursor();
        for (int i = 0; i < (5 + 2) * (3 + 2) - 1; i++)
            platform.moveBreaker();
        assertFalse(platform.isCleared());
        platform.moveBreaker();
        assertTrue(platform.isCleared());
        assertFalse(platform.isBuilt());
    }

    @Test
    void resetCursorGoesBackToTheStartWithoutChangingTheFlags()
    {
        platform.setBuilt(true);
        platform.moveCursor();
        platform.resetCursor();
        assertEquals(-6, platform.getX());
        assertEquals(-6, platform.getZ());
        assertTrue(platform.isBuilt());
    }

    @Test
    void restartGoesBackToTheStartAndMarksThePlatformAsNotBuilt()
    {
        buildAll(true, false);
        assertTrue(platform.isBuilt());
        platform.restart();
        assertFalse(platform.isBuilt());
        assertEquals(-6, platform.getX());
        assertEquals(-6, platform.getZ());
    }

    // ---- building and clearing in the world ----

    @Test
    void eachBuildCallPlacesOneRowWorthOfCells()
    {
        platform.build(true, false);
        // The footprint is 11 wide, so 11 cells: the whole first border row (x -6 to 4)
        for (int x = -6; x <= 4; x++)
            assertEquals(Material.BLACK_STAINED_GLASS, at(x, -6), "x=" + x);
        assertEquals(Material.AIR, at(5, -6));
        assertEquals(Material.AIR, at(0, -5));
    }

    @Test
    void aClassicPlatformIsBlackBorderedWithAGreenCrossAndCyanCorners()
    {
        buildAll(true, false);
        assertTrue(platform.isBuilt());
        assertEquals(Material.BLACK_STAINED_GLASS, at(-6, 0));
        assertEquals(Material.BLACK_STAINED_GLASS, at(6, 6));
        assertEquals(Material.GREEN_STAINED_GLASS, at(0, 0));
        assertEquals(Material.GREEN_STAINED_GLASS, at(5, 2));
        assertEquals(Material.CYAN_STAINED_GLASS, at(4, 4));
        assertEquals(Material.AIR, at(7, 0), "nothing outside the border");
        assertEquals(Material.AIR, at(0, 7));
    }

    @Test
    void aPausedPlatformHasARedCross()
    {
        buildAll(true, true);
        assertEquals(Material.RED_STAINED_GLASS, at(0, 0));
        assertEquals(Material.CYAN_STAINED_GLASS, at(4, 4));
    }

    @Test
    void anEnderPlatformIsWhiteBorderedWithAPurpleCrossAndBlackCorners()
    {
        buildAll(false, false);
        assertEquals(Material.WHITE_STAINED_GLASS, at(-6, 0));
        assertEquals(Material.PURPLE_STAINED_GLASS, at(0, 0));
        assertEquals(Material.BLACK_STAINED_GLASS, at(4, 4));
    }

    @Test
    void aPausedEnderPlatformHasAMagentaCross()
    {
        buildAll(false, true);
        assertEquals(Material.MAGENTA_STAINED_GLASS, at(0, 0));
    }

    @Test
    void onceBuiltNothingMoreIsPlacedUntilItIsRestarted()
    {
        buildAll(true, false);
        world.getBlockAt(0, PLATFORM_Y, 0).setType(Material.STONE);
        platform.build(true, false);
        assertEquals(Material.STONE, at(0, 0));
    }

    @Test
    void restartingRecoloursThePlatformForTheNewState()
    {
        buildAll(true, false);
        assertEquals(Material.GREEN_STAINED_GLASS, at(0, 0));
        platform.restart();
        buildAll(true, true);
        assertEquals(Material.RED_STAINED_GLASS, at(0, 0));
    }

    @Test
    void clearingTurnsPlatformGlassIntoDirt()
    {
        buildAll(true, false);
        platform.resetCursor();
        clearAll();
        assertTrue(platform.isCleared());
        assertEquals(Material.DIRT, at(-6, 0));
        assertEquals(Material.DIRT, at(0, 0));
        assertEquals(Material.DIRT, at(4, 4));
        assertEquals(Material.DIRT, at(6, 6));
    }

    @Test
    void clearingLeavesOtherBlocksAndAnythingOutsideAlone()
    {
        buildAll(true, false);
        world.getBlockAt(1, PLATFORM_Y, 1).setType(Material.STONE);
        world.getBlockAt(2, PLATFORM_Y, 2).setType(Material.GLASS);
        world.getBlockAt(20, PLATFORM_Y, 0).setType(Material.GREEN_STAINED_GLASS);
        platform.resetCursor();
        clearAll();
        assertEquals(Material.STONE, at(1, 1));
        assertEquals(Material.GLASS, at(2, 2));
        assertEquals(Material.GREEN_STAINED_GLASS, at(20, 0), "outside the footprint and border");
    }
}
