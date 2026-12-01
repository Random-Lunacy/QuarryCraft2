package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

/** The mining cursor as driven through a Quarry (3 x 3 footprint, chest at y 100, so mining starts at y 98). */
class QuarryCursorIntegrationTest
{
    private ServerMock server;
    private World world;
    private PlayerMock owner;
    private Quarry quarry;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        MockBukkit.load(QuarryCraft2.class);
        world = server.addSimpleWorld("world");
        owner = server.addPlayer("Owner");
        while (owner.nextMessage() != null)
        {
            // skip the welcome message
        }
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        quarry = new Quarry(chest, owner.getUniqueId());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void aNewQuarryStartsAtTheMinimumCornerTwoBlocksBelowTheChest()
    {
        assertEquals(-1, quarry.getNextX());
        assertEquals(98, quarry.getNextY());
        assertEquals(-1, quarry.getNextZ());
        assertFalse(quarry.isFinished());
    }

    @Test
    void walkingTheWholeQuarryEndsOnTheLastCellOfTheBottomLayer()
    {
        int bottom = world.getMinHeight();
        int layers = 98 - bottom + 1;
        int steps = 0;
        while (!quarry.isFinished() && steps < 1_000_000)
        {
            quarry.moveMiningCursor();
            steps++;
        }
        assertTrue(quarry.isFinished());
        assertEquals(layers * 9 - 1 + 1, steps, "one move per cell, and one more to notice the end");
        assertEquals(1, quarry.getNextX());
        assertEquals(bottom, quarry.getNextY());
        assertEquals(1, quarry.getNextZ());
    }

    @Test
    void resettingGoesBackToTheStartAndClearsFinished()
    {
        for (int i = 0; i < 20; i++)
            quarry.moveMiningCursor();
        quarry.setFinished(true);
        quarry.resetMiningCursor();
        assertFalse(quarry.isFinished());
        assertEquals(-1, quarry.getNextX());
        assertEquals(98, quarry.getNextY());
        assertEquals(-1, quarry.getNextZ());
    }

    @Test
    void movingTheCursorChangesTheDepthShownInTheProgressMessage()
    {
        quarry.sendProgress(owner);
        String first = owner.nextMessage();
        assertNotNull(first);
        assertTrue(first.contains("98"), first);
        for (int i = 0; i < 9; i++)
            quarry.moveMiningCursor();
        quarry.sendProgress(owner);
        String second = owner.nextMessage();
        assertTrue(second.contains("97"), second);
    }

    @Test
    void theCursorPositionCanBeSetAndRead()
    {
        quarry.setNextX(0);
        quarry.setNextY(50);
        quarry.setNextZ(1);
        assertEquals(0, quarry.getNextX());
        assertEquals(50, quarry.getNextY());
        assertEquals(1, quarry.getNextZ());
    }
}
