package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The cursor walks x, then z, then down one layer, starting two blocks below the centre chest. */
class MiningCursorTest
{
    private QuarryBounds bounds = new QuarryBounds(-1, 1, -2, 2); // 3 wide (x) and 5 long (z): 15 cells a layer

    private MiningCursor cursor(int centreY, int worldBottom)
    {
        return new MiningCursor(() -> bounds, centreY, worldBottom);
    }

    private static void advance(MiningCursor c, int times)
    {
        for (int i = 0; i < times; i++)
            c.advance();
    }

    @Test
    void itStartsAtTheMinimumCornerTwoBlocksBelowTheChest()
    {
        MiningCursor c = cursor(100, -64);
        assertEquals(-1, c.getX());
        assertEquals(98, c.getY());
        assertEquals(-2, c.getZ());
        assertFalse(c.isFinished());
    }

    @Test
    void itWalksAlongXFirst()
    {
        MiningCursor c = cursor(100, -64);
        c.advance();
        assertEquals(0, c.getX());
        assertEquals(-2, c.getZ());
        c.advance();
        assertEquals(1, c.getX());
        assertEquals(-2, c.getZ());
    }

    @Test
    void atTheEndOfARowItMovesToTheNextZ()
    {
        MiningCursor c = cursor(100, -64);
        advance(c, 3);
        assertEquals(-1, c.getX());
        assertEquals(-1, c.getZ());
        assertEquals(98, c.getY());
    }

    @Test
    void afterTheLastCellOfALayerItGoesDownOneLayerToTheStartCorner()
    {
        MiningCursor c = cursor(100, -64);
        advance(c, 14);
        assertEquals(1, c.getX());
        assertEquals(2, c.getZ());
        assertEquals(98, c.getY());
        c.advance();
        assertEquals(-1, c.getX());
        assertEquals(-2, c.getZ());
        assertEquals(97, c.getY());
    }

    @Test
    void everyCellOfALayerIsVisitedExactlyOnce()
    {
        MiningCursor c = cursor(100, -64);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < 15; i++)
        {
            assertTrue(seen.add(c.getX() + "," + c.getZ()), "cell visited twice: " + c.getX() + "," + c.getZ());
            assertEquals(98, c.getY());
            c.advance();
        }
        assertEquals(15, seen.size());
        assertEquals(97, c.getY());
    }

    @Test
    void itIsOnlyAtTheLastCellOnTheBottomLayerAtTheMaximumCorner()
    {
        MiningCursor c = cursor(5, 0); // layers y 3, 2, 1, 0
        assertFalse(c.isAtLastCell());
        advance(c, 3 * 15 + 14);
        assertEquals(0, c.getY());
        assertEquals(1, c.getX());
        assertEquals(2, c.getZ());
        assertTrue(c.isAtLastCell());
        assertFalse(c.isFinished());
    }

    @Test
    void advancingFromTheLastCellFinishesWithoutMoving()
    {
        MiningCursor c = cursor(5, 0);
        advance(c, 4 * 15 - 1);
        assertTrue(c.isAtLastCell());
        c.advance();
        assertTrue(c.isFinished());
        assertEquals(1, c.getX());
        assertEquals(0, c.getY());
        assertEquals(2, c.getZ());
        c.advance();
        assertTrue(c.isFinished());
        assertEquals(1, c.getX());
        assertEquals(0, c.getY());
        assertEquals(2, c.getZ());
    }

    @Test
    void resetGoesBackToTheStartAndClearsFinished()
    {
        MiningCursor c = cursor(5, 0);
        advance(c, 4 * 15);
        assertTrue(c.isFinished());
        c.reset();
        assertFalse(c.isFinished());
        assertEquals(-1, c.getX());
        assertEquals(3, c.getY());
        assertEquals(-2, c.getZ());
    }

    @Test
    void moveToStartLeavesTheFinishedFlagAlone()
    {
        MiningCursor c = cursor(100, -64);
        c.setFinished(true);
        c.advance();
        c.moveToStart();
        assertEquals(-1, c.getX());
        assertEquals(98, c.getY());
        assertEquals(-2, c.getZ());
        assertTrue(c.isFinished());
    }

    @Test
    void aSingleBlockFootprintOnlyMovesDown()
    {
        bounds = new QuarryBounds(7, 7, 9, 9);
        MiningCursor c = cursor(10, 0);
        assertEquals(7, c.getX());
        assertEquals(8, c.getY());
        c.advance();
        assertEquals(7, c.getX());
        assertEquals(9, c.getZ());
        assertEquals(7, c.getY());
    }

    @Test
    void itFollowsBoundsThatChangeAfterItWasCreated()
    {
        MiningCursor c = cursor(100, -64);
        bounds = new QuarryBounds(-1, 3, -2, 2);
        advance(c, 4);
        assertEquals(3, c.getX());
        c.advance();
        assertEquals(-1, c.getX(), "the row now ends at x = 3");
        assertEquals(-1, c.getZ());
    }

    @Test
    void worksAtNegativeCoordinates()
    {
        bounds = new QuarryBounds(-84, -82, -4, -3);
        MiningCursor c = cursor(100, -64);
        assertEquals(-84, c.getX());
        assertEquals(-4, c.getZ());
        advance(c, 3);
        assertEquals(-84, c.getX());
        assertEquals(-3, c.getZ());
    }

    @Test
    void thePositionCanBeSet()
    {
        MiningCursor c = cursor(100, -64);
        c.setX(0);
        c.setY(50);
        c.setZ(1);
        assertEquals(0, c.getX());
        assertEquals(50, c.getY());
        assertEquals(1, c.getZ());
    }
}
