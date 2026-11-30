package com.randomlunacy.quarrycraft2.quarry;

/**
 * Who may click on, break or place pistons near one quarry. Works on plain values (world name, coordinates, and what
 * permissions the player has) so the rules can be tested without a server.
 */
public final class QuarryAccess
{
    /** Pistons are blocked this many blocks out from the footprint. */
    public static final int PISTON_MARGIN = 15;
    /** Pistons are blocked this many blocks above and below the centre chest. */
    public static final int PISTON_VERTICAL_RANGE = 16;

    private final String worldName;
    private final QuarryBounds bounds;
    private final int centreY;

    public QuarryAccess(String worldName, QuarryBounds bounds, int centreY)
    {
        this.worldName = worldName;
        this.bounds = bounds;
        this.centreY = centreY;
    }

    /**
     * Anyone with {@code useall}, and the owner with {@code use}, may click anywhere. Everyone else is kept out of the
     * footprint and its one-block border.
     */
    public boolean canInteractAt(String world, int x, int z, boolean isOwner, boolean hasUse, boolean hasUseAll)
    {
        if (hasUseAll)
            return true;
        if (isOwner && hasUse)
            return true;
        return !inBorder(world, x, z);
    }

    /**
     * The owner with {@code use}, and anyone with {@code useall}, may break anything except the platform layer (one block
     * below the centre chest). Everyone else may not break anything in the footprint column or its border.
     */
    public boolean canBreak(String world, int x, int y, int z, boolean isOwner, boolean hasUse, boolean hasUseAll)
    {
        if ((isOwner && hasUse) || hasUseAll)
            return !(inBorder(world, x, z) && y == centreY - 1);
        return !inBorder(world, x, z);
    }

    /** True if a piston at this position is close enough to the quarry that it must not move. */
    public boolean isPistonNearby(String world, int x, int y, int z)
    {
        return worldName.equals(world) && bounds.within(x, z, PISTON_MARGIN) && y >= centreY - PISTON_VERTICAL_RANGE
                && y <= centreY + PISTON_VERTICAL_RANGE;
    }

    private boolean inBorder(String world, int x, int z)
    {
        return worldName.equals(world) && bounds.containsWithBorder(x, z);
    }
}
