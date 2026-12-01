package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.objects.Quarry;

import org.bukkit.World;
import org.bukkit.block.Chest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Creating a Quarry from a layout in a world, with the real plugin loaded and its default config (max area 50 x 50). */
class QuarryConstructionTest
{
    private ServerMock server;
    private World world;
    private PlayerMock owner;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        MockBukkit.load(QuarryCraft2.class);
        world = server.addSimpleWorld("world");
        owner = server.addPlayer("Owner");
        owner.teleport(new org.bukkit.Location(world, 0, 100, 0));
        // Skip the plugin's welcome message sent when the player joined
        while (owner.nextMessage() != null)
        {
            // drain
        }
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void smallQuarryUsesTheBarsForItsSize()
    {
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 2, 2, 4, 4);
        Quarry q = new Quarry(chest, owner.getUniqueId());
        assertEquals(-3, q.getMinX());
        assertEquals(3, q.getMaxX());
        assertEquals(-5, q.getMinZ());
        assertEquals(5, q.getMaxZ());
        assertNull(owner.nextMessage(), "no message for a quarry within the limit");
    }

    @Test
    void quarryWithoutBarsIsThreeByThree()
    {
        Chest chest = QuarryFixtures.buildLayout(world, 20, 100, 20, 0, 0, 0, 0);
        Quarry q = new Quarry(chest, owner.getUniqueId());
        assertEquals(new QuarryBounds(19, 21, 19, 21), new QuarryBounds(q.getMinX(), q.getMaxX(), q.getMinZ(), q.getMaxZ()));
    }

    @Test
    void oversizedQuarryIsCappedAtFortyNineBySquareAndTheOwnerIsTold()
    {
        Chest chest = QuarryFixtures.buildLayout(world, 100, 100, 100, 30, 30, 30, 30);
        Quarry q = new Quarry(chest, owner.getUniqueId());
        assertEquals(76, q.getMinX());
        assertEquals(124, q.getMaxX());
        assertEquals(76, q.getMinZ());
        assertEquals(124, q.getMaxZ());
        String message = owner.nextMessage();
        assertNotNull(message, "the owner is told about the cap");
        assertTrue(message.contains("49x49"), message);
    }

    // The default limit is 50 x 50 = 2,500 blocks. Quarries are always an odd number of blocks wide.

    @Test
    void aFortyNineByFortyNineQuarryIsWithinTheLimit()
    {
        Chest chest = QuarryFixtures.buildLayout(world, 100, 100, 100, 23, 23, 23, 23);
        Quarry q = new Quarry(chest, owner.getUniqueId());
        assertEquals(76, q.getMinX());
        assertEquals(124, q.getMaxX());
        assertNull(owner.nextMessage(), "49 x 49 = 2,401 blocks is within 2,500");
    }

    @Test
    void aFiftyOneByFiftyOneQuarryIsOverTheLimitAndIsCappedAtFortyNine()
    {
        Chest chest = QuarryFixtures.buildLayout(world, 100, 100, 100, 24, 24, 24, 24);
        Quarry q = new Quarry(chest, owner.getUniqueId());
        assertEquals(76, q.getMinX(), "51 x 51 = 2,601 blocks is over 2,500, so it is capped at 49 x 49");
        assertEquals(124, q.getMaxX());
        assertEquals(76, q.getMinZ());
        assertEquals(124, q.getMaxZ());
        String message = owner.nextMessage();
        assertNotNull(message);
        assertTrue(message.contains("49x49"), message);
    }

    @Test
    void aLongNarrowQuarryIsJudgedByItsRealArea()
    {
        // 59 x 41 = 2,419 blocks: within the limit, so the shape is kept
        Chest chest = QuarryFixtures.buildLayout(world, 200, 100, 200, 28, 28, 19, 19);
        Quarry q = new Quarry(chest, owner.getUniqueId());
        assertEquals(171, q.getMinX());
        assertEquals(229, q.getMaxX());
        assertEquals(180, q.getMinZ());
        assertEquals(220, q.getMaxZ());
        assertNull(owner.nextMessage());
    }

    @Test
    void aLongNarrowQuarryJustOverTheLimitIsCapped()
    {
        // 61 x 41 = 2,501 blocks: one over the limit
        Chest chest = QuarryFixtures.buildLayout(world, 300, 100, 300, 29, 29, 19, 19);
        Quarry q = new Quarry(chest, owner.getUniqueId());
        assertEquals(276, q.getMinX());
        assertEquals(324, q.getMaxX());
        assertEquals(276, q.getMinZ());
        assertEquals(324, q.getMaxZ());
        assertNotNull(owner.nextMessage());
    }

    @Test
    void getAreaIsTheRealNumberOfBlocks()
    {
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 3, 3, 1, 1);
        Quarry q = new Quarry(chest, owner.getUniqueId());
        assertEquals(9 * 5, q.getArea());
    }

    @Test
    void miningStartsAtTheTopLeftTwoBlocksBelowTheChest()
    {
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 1, 1, 1, 1);
        Quarry q = new Quarry(chest, owner.getUniqueId());
        assertEquals(q.getMinX(), q.getNextX());
        assertEquals(q.getMinZ(), q.getNextZ());
        assertEquals(98, q.getNextY());
    }
}
