package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class QuarryBoundsTest
{
    // A 5 x 7 quarry: x -2..2, z -3..3
    private final QuarryBounds b = new QuarryBounds(-2, 2, -3, 3);

    @Test
    void widthLengthAndAreaCountBlocks()
    {
        assertEquals(5, b.width());
        assertEquals(7, b.length());
        assertEquals(35, b.area());
    }

    @Test
    void singleBlockQuarryHasAreaOne()
    {
        assertEquals(1, new QuarryBounds(4, 4, 9, 9).area());
    }

    @Test
    void containsIsInclusiveOfTheEdges()
    {
        assertTrue(b.contains(-2, -3));
        assertTrue(b.contains(2, 3));
        assertFalse(b.contains(-3, 0));
        assertFalse(b.contains(3, 0));
        assertFalse(b.contains(0, -4));
        assertFalse(b.contains(0, 4));
    }

    @Test
    void containsWithBorderAddsOneBlockOnEverySide()
    {
        assertTrue(b.containsWithBorder(-3, -4));
        assertTrue(b.containsWithBorder(3, 4));
        assertFalse(b.containsWithBorder(-4, 0));
        assertFalse(b.containsWithBorder(4, 0));
        assertFalse(b.containsWithBorder(0, -5));
        assertFalse(b.containsWithBorder(0, 5));
    }

    @Test
    void withinUsesTheGivenMargin()
    {
        assertTrue(b.within(2 + 15, 0, 15));
        assertFalse(b.within(2 + 16, 0, 15));
        assertTrue(b.within(0, -3 - 15, 15));
        assertFalse(b.within(0, -3 - 16, 15));
        assertTrue(b.within(0, 0, 0));
        assertFalse(b.within(3, 0, 0));
    }

    @Test
    void worksAtNegativeCoordinates()
    {
        QuarryBounds neg = new QuarryBounds(-84, -36, -4, 44);
        assertEquals(49, neg.width());
        assertTrue(neg.contains(-60, 20));
        assertFalse(neg.contains(-35, 20));
    }
}
