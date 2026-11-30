package com.randomlunacy.quarrycraft2.quarry;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.function.Function;
import java.util.function.Supplier;

import com.randomlunacy.quarrycraft2.QuarryCraft2;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.ShulkerBox;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

/**
 * Where a quarry's mined items go: a queue of items waiting for room, the storage chests next to its iron bars, the item-frame
 * filters on those chests, crafting into storage blocks, and the shulker-box block filter that voids unwanted blocks.
 */
public final class QuarryOutput
{
    /** Items wait in a queue of this size; adding to a full queue throws. */
    public static final int QUEUE_CAPACITY = 30;

    /** The shulker boxes the block filter recognises: the undyed box and all 16 colours. */
    private static final Set<Material> SHULKER_BOXES = EnumSet.of(Material.SHULKER_BOX, Material.BLACK_SHULKER_BOX,
            Material.BLUE_SHULKER_BOX, Material.BROWN_SHULKER_BOX, Material.CYAN_SHULKER_BOX, Material.GRAY_SHULKER_BOX,
            Material.GREEN_SHULKER_BOX, Material.LIGHT_BLUE_SHULKER_BOX, Material.LIGHT_GRAY_SHULKER_BOX,
            Material.LIME_SHULKER_BOX, Material.MAGENTA_SHULKER_BOX, Material.ORANGE_SHULKER_BOX, Material.PINK_SHULKER_BOX,
            Material.PURPLE_SHULKER_BOX, Material.RED_SHULKER_BOX, Material.WHITE_SHULKER_BOX, Material.YELLOW_SHULKER_BOX);

    private final World world;
    private final Location centre;
    private final Supplier<QuarryBounds> bounds;
    private final Supplier<QuarryUpgrades> upgrades;
    private final Function<ItemStack, ItemStack> compressor;
    private final ChunkTickets chunkTickets;

    private final Queue<ItemStack> toGoInChests = new ArrayBlockingQueue<>(QUEUE_CAPACITY); // TODO: Persist the queue
    // TODO: Make the compression map global/cross quarry
    private final EnumMap<Material, ItemStack> compressionMap = new EnumMap<>(Material.class);
    private final Set<Chunk> heldChunks = new HashSet<>();

    /**
     * @param bounds and
     * @param upgrades are asked for each time, as both can change while the quarry runs
     */
    public QuarryOutput(World world, Location centre, Supplier<QuarryBounds> bounds, Supplier<QuarryUpgrades> upgrades)
    {
        this(world, centre, bounds, upgrades, item -> compressedFormOf(world, item),
                QuarryCraft2.getInstance().getChunkTickets());
    }

    /** For tests: lets the storage-block lookup and the chunk tickets be replaced. */
    QuarryOutput(World world, Location centre, Supplier<QuarryBounds> bounds, Supplier<QuarryUpgrades> upgrades,
            Function<ItemStack, ItemStack> compressor, ChunkTickets chunkTickets)
    {
        this.world = world;
        this.centre = centre;
        this.bounds = bounds;
        this.upgrades = upgrades;
        this.compressor = compressor;
        this.chunkTickets = chunkTickets;
    }

    public static boolean isShulkerBox(Material mat)
    {
        return SHULKER_BOXES.contains(mat);
    }

    /** True if a shulker box at one of the four upgrade-chest positions contains this material (the block filter). */
    public boolean isFiltered(Material mat)
    {
        int cx = centre.getBlockX();
        int cy = centre.getBlockY();
        int cz = centre.getBlockZ();

        for (int dx : new int[] {-1, 1})
        {
            for (int dz : new int[] {-1, 1})
            {
                Block block = world.getBlockAt(cx + dx, cy + 1, cz + dz);
                if (isShulkerBox(block.getType()) && ((ShulkerBox) block.getState()).getInventory().contains(mat))
                    return true;
            }
        }
        return false;
    }

    /** The pickaxe the quarry "breaks" blocks with: Silk Touch if it has it, otherwise Fortune. */
    public static ItemStack toolFor(QuarryUpgrades upgrades)
    {
        ItemStack tool = new ItemStack(Material.DIAMOND_PICKAXE);
        if (upgrades.silkTouch())
        {
            tool.addEnchantment(Enchantment.SILK_TOUCH, 1);
        }
        else if (upgrades.fortune() > 0)
        {
            tool.addEnchantment(Enchantment.FORTUNE, upgrades.fortune());
        }
        return tool;
    }

    /**
     * Collects the drops of a mined block and stores everything that is waiting. Blocks the filter matches are voided.
     *
     * @return true if everything is stored, false if items are still waiting for room
     */
    public boolean addMined(Block blockToMine)
    {
        if (isFiltered(blockToMine.getType()))
        {
            return true;
        }

        for (ItemStack item : blockToMine.getDrops(toolFor(upgrades.get())))
        {
            toGoInChests.add(item);
        }
        return storeQueued();
    }

    /** Adds an item to the queue; throws {@link IllegalStateException} if the queue is full. */
    public void queue(ItemStack item)
    {
        toGoInChests.add(item);
    }

    public int queued()
    {
        return toGoInChests.size();
    }

    /**
     * Tries to store the queued items in the chests next to the iron bars: along the x axis first, then the z axis. Items that
     * do not fit stay queued, and storing stops as soon as one comes back unplaced.
     *
     * @return true if the queue is empty
     */
    public boolean storeQueued()
    {
        QuarryBounds b = bounds.get();
        int cx = centre.getBlockX();
        int cz = centre.getBlockZ();
        int y = centre.getBlockY();

        boolean placedItem = true;
        while (!toGoInChests.isEmpty() && placedItem)
        {
            ItemStack item = toGoInChests.remove();
            ItemStack initialItem = item; // Need a copy to compare with at the end.
            // Do x = minX to maxX for z=cz
            for (int x = b.minX(); x <= b.maxX(); x++)
            {
                // Check for an iron bar
                if (world.getBlockAt(x, y, cz).getType().equals(Material.IRON_BARS))
                {
                    // Check for chests around bars
                    item = checkChest(x, y, cz - 1, item);
                    item = checkChest(x, y, cz + 1, item);
                    item = checkChest(x, y + 1, cz, item);
                }
            }

            if (item == null || item.getAmount() == 0)
            {
                continue;
            }

            // Do z = minZ to maxZ for x=cx
            for (int z = b.minZ(); z <= b.maxZ(); z++)
            {
                // Check for an iron bar
                if (world.getBlockAt(cx, y, z).getType().equals(Material.IRON_BARS))
                {
                    // Check for chests around bars
                    item = checkChest(cx - 1, y, z, item);
                    item = checkChest(cx + 1, y, z, item);
                    item = checkChest(cx, y + 1, z, item);
                }
            }

            if (item != null && item.getAmount() != 0)
            {
                if (item.equals(initialItem))
                    placedItem = false;
                toGoInChests.add(item);
            }
        }
        return toGoInChests.isEmpty();
    }

    /**
     * Picks up item entities lying near a block that was just mined (for example dripstone that fell) and queues them, so they do
     * not end up on the ground. Looks 3 blocks to each side and 30 up and down.
     */
    public void collectDroppedItems(Location near)
    {
        Collection<Entity> entities = world.getNearbyEntities(near, 3, 30, 3);
        for (Entity entity : entities)
        {
            if (entity.getType() == EntityType.ITEM && entity instanceof Item dropped)
            {
                toGoInChests.add(dropped.getItemStack());
                entity.remove();
            }
        }
    }

    /** Gives back the chunk tickets this quarry holds. Call when the quarry is removed. */
    public void releaseChunkTickets()
    {
        for (Chunk chunk : heldChunks)
            chunkTickets.release(chunk);
        heldChunks.clear();
    }

    /** The nine-to-one storage block for an item (iron ingot to iron block), or air if it has none. */
    public static ItemStack compressedFormOf(World world, ItemStack item)
    {
        ItemStack recipeStack = item.clone();
        recipeStack.setAmount(1);
        ItemStack[] recipeGrid =
        {recipeStack.clone(), recipeStack.clone(), recipeStack.clone(), recipeStack.clone(), recipeStack.clone(),
                recipeStack.clone(), recipeStack.clone(), recipeStack.clone(), recipeStack.clone()};
        Recipe blockRecipe = Bukkit.getCraftingRecipe(recipeGrid, world);

        if (blockRecipe != null)
        {
            return blockRecipe.getResult();
        }
        return new ItemStack(Material.AIR);
    }

    private ItemStack getCompressedStorage(ItemStack item)
    {
        compressionMap.computeIfAbsent(item.getType(), k -> compressor.apply(item));

        return compressionMap.get(item.getType()).clone();
    }

    /**
     * Check the chest and see if we can insert the item
     * 
     * @param x coord of chest to check
     * @param y coord of chest to check
     * @param z coord of chest to check
     * @param items the items to attempt to insert
     * @return what is left of the items (null if all were stored or voided)
     */
    private ItemStack checkChest(int x, int y, int z, ItemStack items)
    {

        if (items == null || items.getAmount() <= 0)
            return null;

        Block toCheck = world.getBlockAt(x, y, z);

        if (toCheck.getType().equals(Material.CHEST) || toCheck.getType().equals(Material.TRAPPED_CHEST))
        {
            // Keep the chunk loaded, so that the item frames on the chest are loaded too.
            Chunk chunk = world.getChunkAt(toCheck);
            if (heldChunks.add(chunk))
                chunkTickets.acquire(chunk);

            ItemStack storageBlock = getCompressedStorage(items);
            boolean filtered = false;
            // Look for frames for filtering - Start with UP as the only location to support
            Collection<Entity> entities = world.getNearbyEntities(toCheck.getRelative(BlockFace.UP).getLocation(), 1, 1, 1);
            if (!entities.isEmpty())
            {
                for (Entity entity : entities)
                {
                    if (entity.getLocation().getBlockX() == x && entity.getLocation().getBlockZ() == z
                            && entity.getLocation().getBlockY() == y + 1)
                    {
                        if (entity.getType() == EntityType.ITEM_FRAME)
                        {
                            ItemFrame frame = (ItemFrame) entity;
                            if (!frame.getItem().getType().equals(items.getType())
                                    && !frame.getItem().getType().equals(storageBlock.getType()))
                            {
                                return items;
                            }
                            filtered = true;
                        }
                        break;
                    }
                }
            }

            Chest chest = (Chest) toCheck.getState();
            Inventory chestInv = chest.getInventory();
            boolean craftStorageBlock = upgrades.get().craftingTable();
            for (int i = 0; i < chestInv.getSize(); i++)
            {
                if (filtered && chestInv.getItem(i) != null && chestInv.getItem(i).getType().equals(Material.LAVA_BUCKET))
                {
                    // Void the item
                    return null;
                }
                if (chestInv.getItem(i) != null && chestInv.getItem(i).getType().equals(items.getType())
                        && chestInv.getItem(i).getAmount() < chestInv.getItem(i).getType().getMaxStackSize())
                {

                    // Craft the storage blocks, reducing the items in chest if necessary.
                    // Put the Storage block on the item queue, so that it will stack in an earlier slot/chest if necessary.
                    if (craftStorageBlock && !storageBlock.getType().isAir()
                            && chestInv.getItem(i).getAmount() + items.getAmount() >= 9)
                    {
                        if (items.getAmount() < 9)
                        {
                            if (chestInv.getItem(i).getAmount() + items.getAmount() == 9)
                            {
                                chestInv.setItem(i, null);
                                toGoInChests.add(storageBlock.clone());
                                return null;
                            }
                            // The arriving items are merged into the chest stack (9 of the total become the block),
                            // so there is nothing left to place.
                            chestInv.getItem(i).setAmount(chestInv.getItem(i).getAmount() + items.getAmount() - 9);
                            toGoInChests.add(storageBlock.clone());
                            return null;
                        }
                        else
                        {
                            items.setAmount(items.getAmount() - 9);
                            toGoInChests.add(items);
                            toGoInChests.add(storageBlock.clone());
                            return null;
                        }
                    }

                    int space = items.getType().getMaxStackSize() - chestInv.getItem(i).getAmount();
                    if (space >= items.getAmount())
                    {
                        chestInv.getItem(i).setAmount(chestInv.getItem(i).getAmount() + items.getAmount());
                        items.setAmount(0);
                    }
                    else
                    {
                        chestInv.getItem(i).setAmount(chestInv.getItem(i).getAmount() + space);
                        items.setAmount(items.getAmount() - space);
                    }
                }
                if (chestInv.getItem(i) == null || chestInv.getItem(i).getAmount() == 0)
                {
                    chestInv.setItem(i, items.clone());
                    items.setAmount(0);
                }

            }
            return items;
        }
        return items;
    }
}
