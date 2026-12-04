package com.randomlunacy.quarrycraft2.quarry;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Waterlogged;

/**
 * Stops water and lava flowing back into the cells a quarry has just cleared. Before the cursor's cell becomes air, the fluid
 * next to it (the four sides and above, not below) is replaced with glass. Outside the footprint that glass is a permanent
 * border. Inside, only fluid sources are sealed (flowing fluid cannot create a new source in the cleared cell), and the glass is
 * remembered so it can be cleared for free when the cursor reaches it, without fuel or drops.
 */
public final class FluidSealer
{
    /** Pays for and collects the drops of a plant or waterlogged block that is about to be sealed. */
    public interface PlantHarvester
    {
        /** @return false if the quarry cannot pay, in which case the block is left alone */
        boolean harvest(Block plant);
    }

    private static final BlockFace[] SEALED_FACES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST,
            BlockFace.UP};

    private final Supplier<QuarryBounds> bounds;
    private final Supplier<List<Material>> underwaterPlants;
    private final PlantHarvester harvester;
    private final Predicate<Block> passable;

    private final Set<Block> placedGlass = new HashSet<>();

    /**
     * @param bounds the footprint, asked for each time
     * @param underwaterPlants materials that hold water without being waterlogged (from the config)
     * @param harvester collects the drops of interior plants before they are sealed
     */
    public FluidSealer(Supplier<QuarryBounds> bounds, Supplier<List<Material>> underwaterPlants, PlantHarvester harvester)
    {
        this(bounds, underwaterPlants, harvester, Block::isPassable);
    }

    /** For tests: lets the passability check be replaced. */
    FluidSealer(Supplier<QuarryBounds> bounds, Supplier<List<Material>> underwaterPlants, PlantHarvester harvester,
            Predicate<Block> passable)
    {
        this.bounds = bounds;
        this.underwaterPlants = underwaterPlants;
        this.harvester = harvester;
        this.passable = passable;
    }

    /** How many glass blocks are remembered, waiting for the cursor. */
    public int trackedGlass()
    {
        return placedGlass.size();
    }

    /** The remembered glass, for saving. */
    public List<Block> placedGlass()
    {
        return List.copyOf(placedGlass);
    }

    /** Remembers glass the quarry placed earlier, when it is loaded again. */
    public void rememberGlass(Block block)
    {
        placedGlass.add(block);
    }

    /**
     * Seals the given fluid next to the cell the cursor is on, before that cell becomes air. A source at the cursor cell itself
     * also becomes remembered glass.
     */
    public void seal(Material fluid, Block cursorCell)
    {
        Material thisMaterial = cursorCell.getType();
        List<Material> plants = underwaterPlants.get();
        QuarryBounds b = bounds.get();

        Material replacement = Material.GLASS;

        for (BlockFace blockFace : SEALED_FACES)
        {
            Block checkBlock = cursorCell.getRelative(blockFace);

            // Solid waterlogged blocks (slabs, stairs, fences...) are drained where they stand: the block itself keeps fluid
            // out, so no glass is needed, a block outside the footprint survives, and one inside is mined in its turn (#105).
            if (fluid == Material.WATER && checkBlock.getBlockData() instanceof Waterlogged solid && solid.isWaterlogged()
                    && !passable.test(checkBlock) && !plants.contains(checkBlock.getType()))
            {
                solid.setWaterlogged(false);
                checkBlock.setBlockData(solid);
                continue;
            }

            boolean isFluid = checkBlock.getType().equals(fluid);
            // Passable waterlogged blocks (no hit-box) and underwater plants that do not report as Waterlogged (the list of
            // types is defined in config) hold water that would flow into the cleared cell.
            boolean holdsWater = (checkBlock.getBlockData() instanceof Waterlogged block && block.isWaterlogged()
                    && passable.test(checkBlock)) || plants.contains(checkBlock.getType());

            boolean inside = b.contains(checkBlock.getX(), checkBlock.getZ());
            // Only fluid *sources* can create a new source in the cleared cell, so inside the footprint flowing fluid is left
            // alone. Sealing it would leave stray glass behind cells the cursor has already passed. Outside the footprint
            // everything is sealed, as it has to hold back all of the fluid around the quarry.
            boolean isSealableFluid = isFluid
                    && (!inside || (checkBlock.getBlockData() instanceof Levelled level && level.getLevel() == 0));

            if (isSealableFluid || holdsWater)
            {
                // Inside the footprint plants and waterlogged blocks would be mined anyway, so the harvester collects their
                // drops first. If it cannot pay, leave the block alone: it is mined normally when the cursor reaches it.
                if (inside && holdsWater && !isFluid && !harvester.harvest(checkBlock))
                    continue;
                checkBlock.setType(replacement);
                if (inside)
                    placedGlass.add(checkBlock);
            }
        }

        if (thisMaterial.equals(fluid) && cursorCell.getBlockData() instanceof Levelled level && level.getLevel() == 0)
        {
            cursorCell.setType(replacement, false);
            placedGlass.add(cursorCell);
        }
    }

    /**
     * If this block is glass the quarry placed itself, clears it to air (no fuel, no drop) and returns true. Glass that is not
     * remembered is ordinary glass and is left alone.
     */
    public boolean clearPlacedGlass(Block block)
    {
        if (placedGlass.remove(block) && block.getType().equals(Material.GLASS))
        {
            block.setType(Material.AIR);
            return true;
        }
        return false;
    }
}
