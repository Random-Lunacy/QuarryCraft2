package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class QuarryLayoutTest
{
    private ServerMock server;
    private World world;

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
    void completeLayoutIsValid()
    {
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        assertTrue(QuarryLayout.isQuarryLayout(chest));
    }

    /** Offsets of the four diamond blocks and four redstone corners relative to the chest. */
    private static final int[][] LAYOUT_BLOCKS =
    {{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-1, -1}, {-1, 1}, {1, -1}, {1, 1}};

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
    void layoutIsInvalidWhenAnyRequiredBlockIsMissing(int index)
    {
        Chest chest = QuarryFixtures.buildLayout(world, 10, 100, 10, 0, 0, 0, 0);
        int[] o = LAYOUT_BLOCKS[index];
        world.getBlockAt(10 + o[0], 100, 10 + o[1]).setType(Material.AIR);
        assertFalse(QuarryLayout.isQuarryLayout(chest));
    }

    @Test
    void layoutIsInvalidWhenACornerIsTheWrongBlock()
    {
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        world.getBlockAt(1, 100, 1).setType(Material.DIAMOND_BLOCK);
        assertFalse(QuarryLayout.isQuarryLayout(chest));
    }

    @Test
    void radiusIsOneWithoutBars()
    {
        QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        Location c = new Location(world, 0, 100, 0);
        assertEquals(1, QuarryLayout.xRadius(c));
        assertEquals(1, QuarryLayout.zRadius(c));
    }

    @ParameterizedTest
    @CsvSource({"3,0,4", "0,3,4", "2,5,6", "5,2,6", "4,4,5"})
    void xRadiusIsOnePlusBarsOnTheLongerSide(int east, int west, int expected)
    {
        QuarryFixtures.buildLayout(world, 0, 100, 0, east, west, 0, 0);
        assertEquals(expected, QuarryLayout.xRadius(new Location(world, 0, 100, 0)));
    }

    @ParameterizedTest
    @CsvSource({"3,0,4", "0,3,4", "2,5,6", "5,2,6", "4,4,5"})
    void zRadiusIsOnePlusBarsOnTheLongerSide(int south, int north, int expected)
    {
        QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, south, north);
        assertEquals(expected, QuarryLayout.zRadius(new Location(world, 0, 100, 0)));
    }

    @Test
    void axesAreIndependent()
    {
        QuarryFixtures.buildLayout(world, 0, 100, 0, 6, 0, 1, 0);
        Location c = new Location(world, 0, 100, 0);
        assertEquals(7, QuarryLayout.xRadius(c));
        assertEquals(2, QuarryLayout.zRadius(c));
    }

    @Test
    void aGapInTheBarsStopsTheCount()
    {
        QuarryFixtures.buildLayout(world, 0, 100, 0, 2, 0, 0, 0);
        // A third bar after a one-block gap is not counted
        world.getBlockAt(5, 100, 0).setType(Material.IRON_BARS);
        assertEquals(3, QuarryLayout.xRadius(new Location(world, 0, 100, 0)));
    }

    @Test
    void worksAtNegativeCoordinates()
    {
        QuarryFixtures.buildLayout(world, -60, 100, -20, 2, 0, 0, 3);
        Location c = new Location(world, -60, 100, -20);
        assertEquals(3, QuarryLayout.xRadius(c));
        assertEquals(4, QuarryLayout.zRadius(c));
    }

    @ParameterizedTest
    @CsvSource({"50,50,24", "10,10,4", "100,100,49", "49,49,24", "1,1,0", "50,10,10"})
    void cappedRadiusKeepsTheQuarryWithinTheConfiguredArea(int maxWidth, int maxLength, int expectedRadius)
    {
        assertEquals(expectedRadius, QuarryLayout.cappedRadius(maxWidth, maxLength));
    }
}
