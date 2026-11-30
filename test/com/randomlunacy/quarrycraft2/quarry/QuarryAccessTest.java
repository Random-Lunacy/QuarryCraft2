package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class QuarryAccessTest
{
    // A 5 x 5 quarry on x,z -2..2 with the centre chest at y 100 (platform layer is y 99)
    private final QuarryAccess access = new QuarryAccess("world", new QuarryBounds(-2, 2, -2, 2), 100);

    // canInteractAt(world, x, z, isOwner, hasUse, hasUseAll)

    @Test
    void useAllMayAlwaysInteract()
    {
        assertTrue(access.canInteractAt("world", 0, 0, false, false, true));
    }

    @Test
    void ownerWithUseMayInteract()
    {
        assertTrue(access.canInteractAt("world", 0, 0, true, true, false));
    }

    @Test
    void ownerWithoutUseIsTreatedLikeAnyoneElse()
    {
        assertFalse(access.canInteractAt("world", 0, 0, true, false, false));
    }

    @Test
    void othersMayNotInteractInsideTheFootprintOrItsBorder()
    {
        assertFalse(access.canInteractAt("world", 0, 0, false, true, false));
        assertFalse(access.canInteractAt("world", 3, 3, false, true, false), "border block");
        assertFalse(access.canInteractAt("world", -3, 0, false, true, false), "border block");
    }

    @Test
    void othersMayInteractOutsideTheBorderAndInOtherWorlds()
    {
        assertTrue(access.canInteractAt("world", 4, 0, false, true, false));
        assertTrue(access.canInteractAt("world", 0, -4, false, true, false));
        assertTrue(access.canInteractAt("nether", 0, 0, false, true, false));
    }

    // canBreak(world, x, y, z, isOwner, hasUse, hasUseAll)

    @Test
    void ownerMayBreakQuarryBlocksButNotThePlatformLayer()
    {
        assertTrue(access.canBreak("world", 1, 100, 1, true, true, false), "redstone corner");
        assertTrue(access.canBreak("world", 0, 101, 0, true, true, false), "above the chest");
        assertFalse(access.canBreak("world", 0, 99, 0, true, true, false), "platform");
        assertFalse(access.canBreak("world", 3, 99, -3, true, true, false), "platform border");
    }

    @Test
    void useAllIsHeldToTheSamePlatformRuleAsTheOwner()
    {
        assertTrue(access.canBreak("world", 1, 100, 1, false, false, true));
        assertFalse(access.canBreak("world", 0, 99, 0, false, false, true));
    }

    @Test
    void platformRuleOnlyAppliesInsideTheBorder()
    {
        assertTrue(access.canBreak("world", 5, 99, 0, true, true, false));
    }

    @Test
    void othersMayNotBreakAnythingInTheFootprintColumn()
    {
        assertFalse(access.canBreak("world", 0, 100, 0, false, true, false));
        assertFalse(access.canBreak("world", 2, 150, 2, false, true, false), "high above the quarry");
        assertFalse(access.canBreak("world", 3, 10, 3, false, true, false), "deep below, in the border column");
    }

    @Test
    void othersMayBreakOutsideTheBorderAndInOtherWorlds()
    {
        assertTrue(access.canBreak("world", 4, 100, 0, false, true, false));
        assertTrue(access.canBreak("nether", 0, 100, 0, false, true, false));
    }

    @Test
    void worldNamesAreMatchedExactly()
    {
        assertTrue(access.canBreak("world_nether", 0, 100, 0, false, true, false));
        assertTrue(access.canBreak("World", 0, 100, 0, false, true, false));
    }

    // isPistonNearby(world, x, y, z): 15 blocks horizontally from the footprint, 16 vertically from the chest

    @Test
    void pistonZoneEdgesAreInclusive()
    {
        assertTrue(access.isPistonNearby("world", 2 + 15, 100, 0));
        assertFalse(access.isPistonNearby("world", 2 + 16, 100, 0));
        assertTrue(access.isPistonNearby("world", -2 - 15, 100, 0));
        assertFalse(access.isPistonNearby("world", -2 - 16, 100, 0));
        assertTrue(access.isPistonNearby("world", 0, 100, 2 + 15));
        assertFalse(access.isPistonNearby("world", 0, 100, 2 + 16));
    }

    @Test
    void pistonZoneHasAVerticalLimit()
    {
        assertTrue(access.isPistonNearby("world", 0, 116, 0));
        assertFalse(access.isPistonNearby("world", 0, 117, 0));
        assertTrue(access.isPistonNearby("world", 0, 84, 0));
        assertFalse(access.isPistonNearby("world", 0, 83, 0));
    }

    @Test
    void pistonsInOtherWorldsAreNotNearby()
    {
        assertFalse(access.isPistonNearby("nether", 0, 100, 0));
    }

    @Test
    void marginConstantsMatchTheDocumentedZone()
    {
        assertEquals(15, QuarryAccess.PISTON_MARGIN);
        assertEquals(16, QuarryAccess.PISTON_VERTICAL_RANGE);
    }
}
