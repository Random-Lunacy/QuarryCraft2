package com.randomlunacy.quarrycraft2.guide;

import org.bukkit.inventory.meta.BookMeta;

/**
 * Whether this server can show the guide book with inline icons. It refers to Adventure only by name, so it is safe to load on a
 * server that does not have it; {@link AdventurePages} is the class that needs Adventure.
 */
public final class AdventureSupport
{
    private AdventureSupport()
    {
    }

    /** True on Paper: Adventure has sprite components and the book takes Adventure pages. */
    public static boolean available()
    {
        try
        {
            Class<?> component = Class.forName("net.kyori.adventure.text.Component");
            Class.forName("net.kyori.adventure.text.object.ObjectContents");
            BookMeta.class.getMethod("addPages", component.arrayType());
            return true;
        }
        catch (ReflectiveOperationException | LinkageError e)
        {
            return false;
        }
    }
}
