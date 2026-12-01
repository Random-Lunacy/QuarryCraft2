package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.ItemFrame;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/**
 * Centre chest at (0, 100, 0); storage chests sit next to iron bars on the x axis (y 100, z -1 / +1, and y 101) and on the z
 * axis. East is +x, south is +z.
 */
class QuarryOutputTest
{
    private static final int CY = 100;

    private ServerMock server;
    private World world;
    private QuarryBounds bounds;
    private QuarryUpgrades upgrades;
    private AtomicInteger tickets;
    private AtomicInteger ticketsRemoved;
    private ChunkTickets chunkTickets;
    private QuarryOutput out;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        bounds = new QuarryBounds(-5, 5, -5, 5);
        upgrades = QuarryUpgrades.NONE;
        tickets = new AtomicInteger();
        ticketsRemoved = new AtomicInteger();
        chunkTickets = new ChunkTickets(chunk ->
        {
            tickets.incrementAndGet();
            return true;
        }, chunk -> ticketsRemoved.incrementAndGet());
        out = newOutput(item -> new ItemStack(Material.AIR));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private QuarryOutput newOutput(Function<ItemStack, ItemStack> compressor)
    {
        return new QuarryOutput(world, new Location(world, 0, CY, 0), () -> bounds, () -> upgrades, compressor, chunkTickets);
    }

    private Inventory chestAt(int x, int y, int z)
    {
        world.getBlockAt(x, y, z).setType(Material.CHEST);
        return ((Chest) world.getBlockAt(x, y, z).getState()).getInventory();
    }

    private void barsEast(int count)
    {
        QuarryFixtures.bars(world, 0, CY, 0, 1, 0, count);
    }

    private void barsSouth(int count)
    {
        QuarryFixtures.bars(world, 0, CY, 0, 0, 1, count);
    }

    private static ItemStack item(Material m, int amount)
    {
        return new ItemStack(m, amount);
    }

    private static int count(Inventory inv, Material m)
    {
        int total = 0;
        for (ItemStack s : inv.getContents())
            if (s != null && s.getType().equals(m))
                total += s.getAmount();
        return total;
    }

    // ---- shulker boxes and the block filter ----

    @ParameterizedTest
    @EnumSource(value = Material.class, names = {"SHULKER_BOX", "BLACK_SHULKER_BOX", "BLUE_SHULKER_BOX", "BROWN_SHULKER_BOX",
            "CYAN_SHULKER_BOX", "GRAY_SHULKER_BOX", "GREEN_SHULKER_BOX", "LIGHT_BLUE_SHULKER_BOX", "LIGHT_GRAY_SHULKER_BOX",
            "LIME_SHULKER_BOX", "MAGENTA_SHULKER_BOX", "ORANGE_SHULKER_BOX", "PINK_SHULKER_BOX", "PURPLE_SHULKER_BOX",
            "RED_SHULKER_BOX", "WHITE_SHULKER_BOX", "YELLOW_SHULKER_BOX"})
    void shulkerBoxesAreRecognised(Material box)
    {
        assertTrue(QuarryOutput.isShulkerBox(box));
    }

    @Test
    void everyShulkerBoxMaterialIsRecognised()
    {
        int found = 0;
        for (Material m : Material.values())
        {
            if (!m.isLegacy() && m.name().endsWith("SHULKER_BOX"))
            {
                assertTrue(QuarryOutput.isShulkerBox(m), m.name());
                found++;
            }
        }
        assertEquals(17, found, "the undyed box and 16 colours");
    }

    @Test
    void aWhiteOrYellowShulkerBoxFiltersLikeAnyOther()
    {
        for (Material box : new Material[] {Material.WHITE_SHULKER_BOX, Material.YELLOW_SHULKER_BOX})
        {
            shulkerAt(-1, CY + 1, -1, box).addItem(item(Material.GRAVEL, 1));
            assertTrue(out.isFiltered(Material.GRAVEL), box.name());
            world.getBlockAt(-1, CY + 1, -1).setType(Material.AIR);
        }
    }

    @Test
    void otherBlocksAreNotShulkerBoxes()
    {
        assertFalse(QuarryOutput.isShulkerBox(Material.CHEST));
        assertFalse(QuarryOutput.isShulkerBox(Material.BARREL));
        assertFalse(QuarryOutput.isShulkerBox(Material.STONE));
    }

    private Inventory shulkerAt(int x, int y, int z, Material box)
    {
        world.getBlockAt(x, y, z).setType(box);
        return ((ShulkerBox) world.getBlockAt(x, y, z).getState()).getInventory();
    }

    @Test
    void nothingIsFilteredWithoutAShulkerBox()
    {
        assertFalse(out.isFiltered(Material.COBBLESTONE));
    }

    @Test
    void aShulkerBoxAtAnyUpgradeCornerFiltersWhatItContains()
    {
        int[][] corners = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
        for (int[] c : corners)
        {
            Inventory box = shulkerAt(c[0], CY + 1, c[1], Material.PURPLE_SHULKER_BOX);
            box.addItem(item(Material.GRAVEL, 1));
            assertTrue(out.isFiltered(Material.GRAVEL), "corner " + c[0] + "," + c[1]);
            assertFalse(out.isFiltered(Material.DIRT));
            world.getBlockAt(c[0], CY + 1, c[1]).setType(Material.AIR);
        }
    }

    @Test
    void aPlainChestDoesNotFilter()
    {
        chestAt(1, CY + 1, 1).addItem(item(Material.GRAVEL, 1));
        assertFalse(out.isFiltered(Material.GRAVEL));
    }

    @Test
    void aFilteredBlockIsVoidedWithoutQueueingAnything()
    {
        shulkerAt(1, CY + 1, 1, Material.SHULKER_BOX).addItem(item(Material.GRAVEL, 1));
        world.getBlockAt(5, 50, 5).setType(Material.GRAVEL);
        assertTrue(out.addMined(world.getBlockAt(5, 50, 5)));
        assertEquals(0, out.queued());
    }

    // ---- the tool used to break blocks ----

    @Test
    void toolWithoutUpgradesHasNoEnchantments()
    {
        ItemStack tool = QuarryOutput.toolFor(QuarryUpgrades.NONE);
        assertEquals(Material.DIAMOND_PICKAXE, tool.getType());
        assertTrue(tool.getEnchantments().isEmpty());
    }

    @Test
    void toolWithSilkTouch()
    {
        ItemStack tool = QuarryOutput.toolFor(new QuarryUpgrades(0, 0, 0, false, 0, true, false, 0));
        assertEquals(1, tool.getEnchantmentLevel(Enchantment.SILK_TOUCH));
        assertEquals(0, tool.getEnchantmentLevel(Enchantment.FORTUNE));
    }

    @Test
    void toolWithFortune()
    {
        ItemStack tool = QuarryOutput.toolFor(new QuarryUpgrades(0, 0, 0, false, 3, false, false, 0));
        assertEquals(3, tool.getEnchantmentLevel(Enchantment.FORTUNE));
        assertEquals(0, tool.getEnchantmentLevel(Enchantment.SILK_TOUCH));
    }

    @Test
    void silkTouchWinsOverFortune()
    {
        ItemStack tool = QuarryOutput.toolFor(new QuarryUpgrades(0, 0, 0, false, 3, true, false, 0));
        assertEquals(1, tool.getEnchantmentLevel(Enchantment.SILK_TOUCH));
        assertEquals(0, tool.getEnchantmentLevel(Enchantment.FORTUNE));
    }

    // ---- storing queued items ----

    @Test
    void anItemIsStoredInAChestAboveABar()
    {
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        out.queue(item(Material.DIRT, 5));
        assertTrue(out.storeQueued());
        assertEquals(0, out.queued());
        assertEquals(5, count(chest, Material.DIRT));
    }

    @Test
    void chestsBesideABarAreUsedInOrderNorthSouthThenAbove()
    {
        barsEast(1);
        Inventory north = chestAt(2, CY, -1);
        Inventory south = chestAt(2, CY, 1);
        Inventory above = chestAt(2, CY + 1, 0);
        out.queue(item(Material.DIRT, 5));
        out.storeQueued();
        assertEquals(5, count(north, Material.DIRT));
        assertEquals(0, count(south, Material.DIRT));
        assertEquals(0, count(above, Material.DIRT));
    }

    @Test
    void barsAlongTheXAxisAreUsedBeforeBarsAlongTheZAxis()
    {
        barsEast(1);
        barsSouth(1);
        Inventory onZ = chestAt(0, CY + 1, 2);
        Inventory onX = chestAt(2, CY + 1, 0);
        out.queue(item(Material.DIRT, 5));
        out.storeQueued();
        assertEquals(5, count(onX, Material.DIRT));
        assertEquals(0, count(onZ, Material.DIRT));
    }

    @Test
    void chestsAlongTheZAxisAreUsedWhenTheXAxisHasNone()
    {
        barsSouth(1);
        Inventory onZ = chestAt(0, CY + 1, 2);
        out.queue(item(Material.DIRT, 5));
        assertTrue(out.storeQueued());
        assertEquals(5, count(onZ, Material.DIRT));
    }

    @Test
    void anExistingStackIsFilledBeforeANewSlotIsStarted()
    {
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        chest.setItem(0, item(Material.DIRT, 60));
        out.queue(item(Material.DIRT, 10));
        assertTrue(out.storeQueued());
        assertEquals(64, chest.getItem(0).getAmount());
        assertEquals(6, chest.getItem(1).getAmount());
    }

    @Test
    void anItemGoesToTheNextChestWhenTheFirstIsFull()
    {
        barsEast(2);
        Inventory first = chestAt(2, CY + 1, 0);
        for (int i = 0; i < first.getSize(); i++)
            first.setItem(i, item(Material.COBBLESTONE, 64));
        Inventory second = chestAt(3, CY + 1, 0);
        out.queue(item(Material.DIRT, 5));
        assertTrue(out.storeQueued());
        assertEquals(5, count(second, Material.DIRT));
    }

    @Test
    void anItemStaysQueuedWhenEveryChestIsFullAndTheLoopStops()
    {
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        for (int i = 0; i < chest.getSize(); i++)
            chest.setItem(i, item(Material.COBBLESTONE, 64));
        out.queue(item(Material.DIRT, 5));
        assertFalse(out.storeQueued());
        assertEquals(1, out.queued());
        assertEquals(0, count(chest, Material.DIRT));
    }

    @Test
    void queuedItemsAreStoredOnALaterCallOnceThereIsRoom()
    {
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        for (int i = 0; i < chest.getSize(); i++)
            chest.setItem(i, item(Material.COBBLESTONE, 64));
        out.queue(item(Material.DIRT, 5));
        assertFalse(out.storeQueued());
        chest.setItem(3, null);
        assertTrue(out.storeQueued());
        assertEquals(5, count(chest, Material.DIRT));
        assertEquals(0, out.queued());
    }

    @Test
    void withNoChestsTheItemStaysQueued()
    {
        barsEast(1);
        out.queue(item(Material.DIRT, 5));
        assertFalse(out.storeQueued());
        assertEquals(1, out.queued());
    }

    @Test
    void blocksThatAreNotChestsAreSkipped()
    {
        barsEast(1);
        world.getBlockAt(2, CY + 1, 0).setType(Material.BARREL);
        out.queue(item(Material.DIRT, 5));
        assertFalse(out.storeQueued());
    }

    @Test
    void trappedChestsAreUsed()
    {
        barsEast(1);
        world.getBlockAt(2, CY + 1, 0).setType(Material.TRAPPED_CHEST);
        Inventory chest = ((Chest) world.getBlockAt(2, CY + 1, 0).getState()).getInventory();
        out.queue(item(Material.DIRT, 5));
        assertTrue(out.storeQueued());
        assertEquals(5, count(chest, Material.DIRT));
    }

    @Test
    void barsOutsideTheQuarryBoundsAreIgnored()
    {
        bounds = new QuarryBounds(-1, 1, -1, 1);
        barsEast(4);
        Inventory outside = chestAt(4, CY + 1, 0);
        out.queue(item(Material.DIRT, 5));
        assertFalse(out.storeQueued());
        assertEquals(0, count(outside, Material.DIRT));
    }

    @Test
    void severalItemsAreAllStored()
    {
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        out.queue(item(Material.DIRT, 5));
        out.queue(item(Material.GRAVEL, 3));
        assertTrue(out.storeQueued());
        assertEquals(5, count(chest, Material.DIRT));
        assertEquals(3, count(chest, Material.GRAVEL));
    }

    @Test
    void theQueueHoldsAtMostThirtyItems()
    {
        for (int i = 0; i < 30; i++)
            out.queue(item(Material.DIRT, 1));
        assertEquals(30, out.queued());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () -> out.queue(item(Material.DIRT, 1)));
    }

    @Test
    void onlyChunksWithAStorageChestAreTicketed()
    {
        barsEast(2);
        chestAt(2, CY + 1, 0);
        chestAt(3, CY + 1, 0);
        out.queue(item(Material.DIRT, 5));
        out.storeQueued();
        // The probed positions at z = -1 are in another chunk, but hold no chest
        assertEquals(1, tickets.get());
        out.queue(item(Material.DIRT, 5));
        out.storeQueued();
        assertEquals(1, tickets.get(), "a chunk already held is not ticketed again");
    }

    @Test
    void noTicketsAreTakenWhenThereAreNoChests()
    {
        barsEast(2);
        out.queue(item(Material.DIRT, 5));
        out.storeQueued();
        assertEquals(0, tickets.get());
    }

    @Test
    void releasingHandsEveryTicketBack()
    {
        barsEast(1);
        chestAt(2, CY + 1, 0);
        Inventory full = chestAt(2, CY, -1);
        for (int i = 0; i < full.getSize(); i++)
            full.setItem(i, item(Material.COBBLESTONE, 64));
        out.queue(item(Material.DIRT, 5));
        out.storeQueued();
        // The full chest (in the chunk to the north) and the chest above the bar are both probed
        assertEquals(2, tickets.get());
        out.releaseChunkTickets();
        assertEquals(2, ticketsRemoved.get());
        out.releaseChunkTickets();
        assertEquals(2, ticketsRemoved.get(), "releasing twice does nothing more");
    }

    @Test
    void aChunkSharedByTwoQuarriesStaysTicketedUntilBothRelease()
    {
        barsEast(1);
        chestAt(2, CY + 1, 0);
        QuarryOutput other = newOutput(item -> new ItemStack(Material.AIR));
        out.queue(item(Material.DIRT, 5));
        out.storeQueued();
        other.queue(item(Material.DIRT, 5));
        other.storeQueued();
        assertEquals(1, tickets.get(), "one ticket for the shared chunk");
        out.releaseChunkTickets();
        assertEquals(0, ticketsRemoved.get(), "the other quarry still needs it");
        other.releaseChunkTickets();
        assertEquals(1, ticketsRemoved.get());
    }

    // ---- sweeping up dropped items ----

    private org.bukkit.entity.Item dropAt(int x, int y, int z, Material m, int amount)
    {
        return world.dropItem(new Location(world, x, y, z), item(m, amount));
    }

    @Test
    void itemsNearTheMinedBlockAreQueuedAndRemoved()
    {
        org.bukkit.entity.Item dripstone = dropAt(10, 60, 10, Material.POINTED_DRIPSTONE, 3);
        out.collectDroppedItems(new Location(world, 10, 60, 10));
        assertEquals(1, out.queued());
        assertTrue(dripstone.isDead() || !dripstone.isValid(), "the item entity was removed");
    }

    @Test
    void theQueuedItemKeepsItsTypeAndAmount()
    {
        dropAt(10, 60, 10, Material.POINTED_DRIPSTONE, 3);
        out.collectDroppedItems(new Location(world, 10, 60, 10));
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        assertTrue(out.storeQueued());
        assertEquals(3, count(chest, Material.POINTED_DRIPSTONE));
    }

    @Test
    void theSweepReachesAtLeastTwoBlocksSidewaysAndTwentyNineUpAndDown()
    {
        // (The edges themselves, 3 and 30, are not tested: whether an item exactly on the edge counts depends on the server.)
        dropAt(12, 60, 10, Material.DIRT, 1);
        dropAt(8, 60, 12, Material.DIRT, 1);
        dropAt(10, 89, 10, Material.DIRT, 1);
        dropAt(10, 31, 10, Material.DIRT, 1);
        out.collectDroppedItems(new Location(world, 10, 60, 10));
        assertEquals(4, out.queued());
    }

    @Test
    void itemsFurtherAwayAreLeftAlone()
    {
        org.bukkit.entity.Item farSide = dropAt(14, 60, 10, Material.DIRT, 1);
        org.bukkit.entity.Item farUp = dropAt(10, 91, 10, Material.DIRT, 1);
        org.bukkit.entity.Item farDown = dropAt(10, 29, 10, Material.DIRT, 1);
        out.collectDroppedItems(new Location(world, 10, 60, 10));
        assertEquals(0, out.queued());
        assertFalse(farSide.isDead());
        assertFalse(farUp.isDead());
        assertFalse(farDown.isDead());
    }

    @Test
    void entitiesThatAreNotItemsAreLeftAlone()
    {
        ItemFrame frame = world.spawn(new Location(world, 10, 60, 10), ItemFrame.class);
        out.collectDroppedItems(new Location(world, 10, 60, 10));
        assertEquals(0, out.queued());
        assertFalse(frame.isDead());
    }

    @Test
    void sweepingWithNothingAroundDoesNothing()
    {
        out.collectDroppedItems(new Location(world, 10, 60, 10));
        assertEquals(0, out.queued());
    }

    // ---- item frames (filtering) ----

    private void frameAbove(int x, int y, int z, Material shown)
    {
        ItemFrame frame = world.spawn(new Location(world, x, y + 1, z), ItemFrame.class);
        frame.setItem(item(shown, 1));
    }

    @Test
    void aFrameAboveAChestOnlyLetsItsItemIn()
    {
        barsEast(2);
        chestAt(2, CY, -1);
        frameAbove(2, CY, -1, Material.GRAVEL);
        Inventory open = chestAt(3, CY, -1);
        out.queue(item(Material.DIRT, 5));
        assertTrue(out.storeQueued());
        assertEquals(5, count(open, Material.DIRT));
    }

    @Test
    void aFrameAboveAChestAcceptsItsItem()
    {
        barsEast(1);
        Inventory chest = chestAt(2, CY, -1);
        frameAbove(2, CY, -1, Material.DIRT);
        out.queue(item(Material.DIRT, 5));
        assertTrue(out.storeQueued());
        assertEquals(5, count(chest, Material.DIRT));
    }

    @Test
    void aFrameShowingTheStorageBlockAcceptsTheIngredient()
    {
        QuarryOutput crafting = newOutput(i -> new ItemStack(Material.IRON_BLOCK));
        barsEast(1);
        Inventory chest = chestAt(2, CY, -1);
        frameAbove(2, CY, -1, Material.IRON_BLOCK);
        crafting.queue(item(Material.IRON_INGOT, 5));
        assertTrue(crafting.storeQueued());
        assertEquals(5, count(chest, Material.IRON_INGOT));
    }

    @Test
    void aLavaBucketInAFilteredChestVoidsMatchingItems()
    {
        barsEast(1);
        Inventory chest = chestAt(2, CY, -1);
        chest.setItem(0, item(Material.LAVA_BUCKET, 1));
        frameAbove(2, CY, -1, Material.DIRT);
        out.queue(item(Material.DIRT, 5));
        assertTrue(out.storeQueued());
        assertEquals(0, count(chest, Material.DIRT));
        assertEquals(0, out.queued());
    }

    @Test
    void aLavaBucketDoesNothingWithoutAFrame()
    {
        barsEast(1);
        Inventory chest = chestAt(2, CY, -1);
        chest.setItem(0, item(Material.LAVA_BUCKET, 1));
        out.queue(item(Material.DIRT, 5));
        assertTrue(out.storeQueued());
        assertEquals(5, count(chest, Material.DIRT));
    }

    // ---- crafting storage blocks ----

    private QuarryOutput crafting()
    {
        upgrades = new QuarryUpgrades(0, 0, 0, false, 0, false, true, 0);
        return newOutput(i -> i.getType().equals(Material.IRON_INGOT) ? new ItemStack(Material.IRON_BLOCK)
                : new ItemStack(Material.AIR));
    }

    @Test
    void nineIngredientsBecomeAStorageBlock()
    {
        QuarryOutput c = crafting();
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        chest.setItem(0, item(Material.IRON_INGOT, 8));
        c.queue(item(Material.IRON_INGOT, 1));
        assertTrue(c.storeQueued());
        assertEquals(0, count(chest, Material.IRON_INGOT));
        assertEquals(1, count(chest, Material.IRON_BLOCK));
    }

    @Test
    void aBigStackLeavesTheRestAfterCrafting()
    {
        QuarryOutput c = crafting();
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        chest.setItem(0, item(Material.IRON_INGOT, 3));
        c.queue(item(Material.IRON_INGOT, 12));
        assertTrue(c.storeQueued());
        assertEquals(1, count(chest, Material.IRON_BLOCK));
        assertEquals(6, count(chest, Material.IRON_INGOT));
    }

    @Test
    void craftingConservesItems()
    {
        QuarryOutput c = crafting();
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        chest.setItem(0, item(Material.IRON_INGOT, 5));
        c.queue(item(Material.IRON_INGOT, 6));
        assertTrue(c.storeQueued());
        assertEquals(11, count(chest, Material.IRON_INGOT) + 9 * count(chest, Material.IRON_BLOCK));
    }

    /** Ingots already in the chest, ingots arriving: whatever the sizes, nothing is created or lost. */
    @ParameterizedTest
    @CsvSource({"1,1", "1,8", "5,3", "5,4", "5,6", "8,1", "8,2", "8,8", "8,9", "3,12", "4,5", "20,20", "55,30", "63,8", "63,63",
            "7,2", "2,7"})
    void craftingNeverCreatesOrLosesItems(int inChest, int arriving)
    {
        QuarryOutput c = crafting();
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        chest.setItem(0, item(Material.IRON_INGOT, inChest));
        c.queue(item(Material.IRON_INGOT, arriving));
        assertTrue(c.storeQueued());
        assertEquals(inChest + arriving, count(chest, Material.IRON_INGOT) + 9 * count(chest, Material.IRON_BLOCK));
        assertTrue(count(chest, Material.IRON_INGOT) < 9 + 64, "everything that could be crafted was");
    }

    @Test
    void fewerThanNineArrivingOnTopOfAStackCraftsOnceAndKeepsTheRest()
    {
        QuarryOutput c = crafting();
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        chest.setItem(0, item(Material.IRON_INGOT, 5));
        c.queue(item(Material.IRON_INGOT, 6));
        assertTrue(c.storeQueued());
        assertEquals(2, count(chest, Material.IRON_INGOT));
        assertEquals(1, count(chest, Material.IRON_BLOCK));
        assertEquals(0, c.queued());
    }

    @Test
    void withoutTheCraftingUpgradeIngredientsJustStack()
    {
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        chest.setItem(0, item(Material.IRON_INGOT, 8));
        out = newOutput(i -> new ItemStack(Material.IRON_BLOCK));
        out.queue(item(Material.IRON_INGOT, 1));
        assertTrue(out.storeQueued());
        assertEquals(9, count(chest, Material.IRON_INGOT));
        assertEquals(0, count(chest, Material.IRON_BLOCK));
    }

    @Test
    void anItemWithNoStorageBlockIsNotCrafted()
    {
        QuarryOutput c = crafting();
        barsEast(1);
        Inventory chest = chestAt(2, CY + 1, 0);
        chest.setItem(0, item(Material.GRAVEL, 8));
        c.queue(item(Material.GRAVEL, 5));
        assertTrue(c.storeQueued());
        assertEquals(13, count(chest, Material.GRAVEL));
    }

    // ---- the real crafting-recipe lookup ----

    @Test
    void ironIngotsCompressToAnIronBlock()
    {
        ItemStack result = QuarryOutput.compressedFormOf(world, item(Material.IRON_INGOT, 1));
        assertEquals(Material.IRON_BLOCK, result.getType());
    }

    @Test
    void itemsWithoutANineToOneRecipeGiveAir()
    {
        ItemStack result = QuarryOutput.compressedFormOf(world, item(Material.DIRT, 1));
        assertNotNull(result);
        assertTrue(result.getType().isAir());
    }
}
