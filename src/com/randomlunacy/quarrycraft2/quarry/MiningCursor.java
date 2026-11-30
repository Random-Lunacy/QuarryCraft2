package com.randomlunacy.quarrycraft2.quarry;

import java.util.function.Supplier;

/**
 * Where a quarry is mining. It starts at the minimum corner two blocks below the centre chest and walks along x, then to the next
 * z, and when a layer is done it goes down one layer, until it reaches the last cell of the bottom layer.
 */
public final class MiningCursor
{
    private final Supplier<QuarryBounds> bounds;
    private final int centreY;
    private final int worldBottom;

    private int x;
    private int y;
    private int z;
    private boolean finished;

    /**
     * @param bounds asked for each time, as the footprint can change
     * @param centreY the height of the centre chest
     * @param worldBottom the lowest layer that is mined
     */
    public MiningCursor(Supplier<QuarryBounds> bounds, int centreY, int worldBottom)
    {
        this.bounds = bounds;
        this.centreY = centreY;
        this.worldBottom = worldBottom;
        moveToStart();
    }

    public int getX()
    {
        return x;
    }

    public void setX(int x)
    {
        this.x = x;
    }

    public int getY()
    {
        return y;
    }

    public void setY(int y)
    {
        this.y = y;
    }

    public int getZ()
    {
        return z;
    }

    public void setZ(int z)
    {
        this.z = z;
    }

    /** True once the cursor has gone past the last cell. */
    public boolean isFinished()
    {
        return finished;
    }

    public void setFinished(boolean finished)
    {
        this.finished = finished;
    }

    /** Goes back to the first cell, leaving the finished flag as it is. */
    public void moveToStart()
    {
        QuarryBounds b = bounds.get();
        x = b.minX();
        y = centreY - 2;
        z = b.minZ();
    }

    /** Goes back to the first cell and clears the finished flag. */
    public void reset()
    {
        moveToStart();
        finished = false;
    }

    /** True on the last cell: the maximum corner of the bottom layer. */
    public boolean isAtLastCell()
    {
        QuarryBounds b = bounds.get();
        return x == b.maxX() && y == worldBottom && z == b.maxZ();
    }

    /** Moves to the next cell. On the last cell it marks the cursor finished and stays there. */
    public void advance()
    {
        QuarryBounds b = bounds.get();
        if (isAtLastCell())
        {
            finished = true;
            return;
        }
        if (x == b.maxX())
        {
            // Move to next Z if possible
            if (z < b.maxZ())
            {
                x = b.minX();
                z++;
            }
            else
            {
                // Move to next layer
                x = b.minX();
                z = b.minZ();
                y--;
            }
        }
        else
        {
            // Move one in x direction
            x++;
        }
    }
}
