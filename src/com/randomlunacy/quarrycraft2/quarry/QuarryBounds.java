package com.randomlunacy.quarrycraft2.quarry;

/**
 * The rectangle of blocks a quarry mines, as inclusive x and z limits.
 */
public record QuarryBounds(int minX, int maxX, int minZ, int maxZ)
{
    public int width()
    {
        return maxX - minX + 1;
    }

    public int length()
    {
        return maxZ - minZ + 1;
    }

    public int area()
    {
        return width() * length();
    }

    public boolean contains(int x, int z)
    {
        return within(x, z, 0);
    }

    /** True for the footprint plus the one-block border the platform covers. */
    public boolean containsWithBorder(int x, int z)
    {
        return within(x, z, 1);
    }

    /** True if the position is inside the footprint grown by {@code margin} blocks on every side. */
    public boolean within(int x, int z, int margin)
    {
        return x >= minX - margin && x <= maxX + margin && z >= minZ - margin && z <= maxZ + margin;
    }
}
