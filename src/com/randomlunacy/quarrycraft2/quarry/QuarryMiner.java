package com.randomlunacy.quarrycraft2.quarry;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * One mining step of a quarry: find the next block the cursor should mine (sealing fluid and clearing the quarry's own glass on
 * the way), pay for it, store what it drops, and remove it. It reports what happened and leaves the consequences (pausing,
 * telling the owner, recolouring the platform) to the quarry.
 */
public final class QuarryMiner
{
    /** What a mining step did. */
    public enum Result
    {
        /** A block was mined, paid for and its drops stored. */
        MINED,
        /** A block was mined and paid for, but some of its drops could not be stored yet. */
        NO_SPACE,
        /** The next block was found, but there was not enough fuel to mine it. */
        NO_FUEL,
        /** There was nothing left to mine: the cursor is on the last cell. */
        FINISHED
    }

    /** Where the miner gets its fuel from. */
    public interface FuelSource
    {
        boolean hasFuel(float energy);

        void consumeFuel(float energy);
    }

    /** Ender mode leaves these alone: it only takes the valuable blocks. */
    private static final Set<Material> IGNORED = EnumSet.of(Material.BEDROCK, Material.AIR, Material.WATER, Material.LAVA,
            Material.SHORT_GRASS, Material.GRASS_BLOCK, Material.DIRT_PATH, Material.STONE, Material.COBBLESTONE, Material.DIRT,
            Material.COARSE_DIRT);

    /** Cells holding one of these have nothing to mine. */
    private static final Set<Material> NOTHING_TO_MINE = EnumSet.of(Material.AIR, Material.WATER, Material.LAVA, Material.BEDROCK);

    /** Ender mining costs this many times as much energy per block. */
    private static final float ENDER_COST_MULTIPLIER = 50.0f;

    private final World world;
    private final MiningCursor cursor;
    private final FluidSealer sealer;
    private final QuarryOutput output;
    private final FuelSource fuel;
    private final Predicate<Block> passable;

    public QuarryMiner(World world, MiningCursor cursor, FluidSealer sealer, QuarryOutput output, FuelSource fuel)
    {
        this(world, cursor, sealer, output, fuel, Block::isPassable);
    }

    /** For tests: lets the passability check be replaced. */
    QuarryMiner(World world, MiningCursor cursor, FluidSealer sealer, QuarryOutput output, FuelSource fuel,
            Predicate<Block> passable)
    {
        this.world = world;
        this.cursor = cursor;
        this.sealer = sealer;
        this.output = output;
        this.fuel = fuel;
        this.passable = passable;
    }

    public static boolean isIgnored(Material mat)
    {
        return IGNORED.contains(mat);
    }

    /**
     * Does one mining step.
     *
     * @param classicMode true for classic mining (every block, seals fluid), false for ender mining (valuable blocks only)
     * @param energyMod multiplier on the energy each block costs (the gold upgrade)
     * @param enderReplaceDirt in ender mode, replace mined solid blocks with dirt (the nether star upgrade)
     */
    public Result step(boolean classicMode, float energyMod, boolean enderReplaceDirt)
    {
        Block blockToMine = classicMode ? findClassic() : findEnder();
        Material thisMaterial = blockToMine.getType();
        if (NOTHING_TO_MINE.contains(thisMaterial))
            return Result.FINISHED;

        float energyToUse = thisMaterial.getHardness() * energyMod;
        if (!classicMode)
            energyToUse *= ENDER_COST_MULTIPLIER;

        if (!fuel.hasFuel(energyToUse))
        {
            // Clean up any accidental drops, like dripstone:
            output.collectDroppedItems(blockToMine.getLocation());
            return Result.NO_FUEL;
        }

        boolean stored = output.addMined(blockToMine);
        fuel.consumeFuel(energyToUse);
        Location where = blockToMine.getLocation();
        if (classicMode)
        {
            world.playSound(where, classicSound(thisMaterial), 1.0f, 1.0f);
            blockToMine.setType(Material.AIR);
        }
        else
        {
            world.playSound(where, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
            if (enderReplaceDirt && !passable.test(blockToMine))
                blockToMine.setType(Material.DIRT);
            else
                blockToMine.setType(Material.AIR);
        }

        // Clean up any accidental drops, like dripstone:
        output.collectDroppedItems(where);
        return stored ? Result.MINED : Result.NO_SPACE;
    }

    /**
     * The block at the cursor. In classic mode that is just the cursor's cell (the step itself goes on to skip empty cells); in
     * ender mode it is the first block from the cursor on that is not in the ignored list, and the cursor moves there.
     */
    public Block findNextBlock(boolean classicMode)
    {
        return classicMode ? cell() : findEnder();
    }

    private Block cell()
    {
        return world.getBlockAt(cursor.getX(), cursor.getY(), cursor.getZ());
    }

    private Block findClassic()
    {
        Block block = cell();
        sealFluid(block);
        block = cell(); // Re-get the block in case of fluid handling
        sealer.clearPlacedGlass(block); // Glass we placed is cleared for free; read the material only afterwards
        Material material = block.getType();
        // Ignore air, water, lava, or bedrock
        while (NOTHING_TO_MINE.contains(material))
        {
            cursor.advance();
            block = cell();
            sealFluid(block);
            block = cell(); // Re-get the block in case of fluid handling

            // Glass we placed while sealing fluid is cleared for free; read the material only afterwards.
            sealer.clearPlacedGlass(block);

            material = block.getType();
            if (cursor.isAtLastCell())
                break;
        }
        return block;
    }

    private void sealFluid(Block cursorCell)
    {
        sealer.seal(Material.WATER, cursorCell);
        sealer.seal(Material.LAVA, cursorCell);
    }

    private Block findEnder()
    {
        Block block = cell();
        // Glass left behind by classic mode is cleared for free, as it is there, and so counts as air and is skipped.
        sealer.clearPlacedGlass(block);
        while (isIgnored(block.getType()))
        {
            cursor.advance();
            block = cell();
            sealer.clearPlacedGlass(block);
            if (cursor.isAtLastCell())
                break;
        }
        return block;
    }

    private static Sound classicSound(Material mined)
    {
        if (mined.equals(Material.DIRT) || mined.equals(Material.SHORT_GRASS) || mined.equals(Material.GRASS_BLOCK))
            return Sound.BLOCK_GRASS_BREAK;
        if (mined.equals(Material.GRAVEL))
            return Sound.BLOCK_GRAVEL_BREAK;
        return Sound.BLOCK_STONE_BREAK;
    }
}
