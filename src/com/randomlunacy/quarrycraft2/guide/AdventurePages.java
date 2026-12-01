package com.randomlunacy.quarrycraft2.guide;

import java.util.ArrayList;
import java.util.List;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.object.ObjectContents;

/**
 * Book pages as Adventure components, which Paper servers show with inline icons. This class refers to Adventure, so it must only
 * be used after {@link AdventureSupport#available()} says Adventure is there (that is, on Paper); on Spigot use {@link BungeePages}.
 */
public final class AdventurePages
{
    private static final Key ITEMS_ATLAS = Key.key("minecraft:items");

    private AdventurePages()
    {
    }

    /** Puts the pages in the book. */
    public static void addTo(org.bukkit.inventory.meta.BookMeta meta, List<BookPage> pages)
    {
        meta.addPages(convert(pages).toArray(new Component[0]));
    }

    public static List<Component> convert(List<BookPage> pages)
    {
        List<Component> result = new ArrayList<>();
        for (BookPage page : pages)
        {
            List<Component> parts = new ArrayList<>();
            for (Run run : page.runs())
                parts.add(component(run));
            result.add(Component.join(JoinConfiguration.noSeparators(), parts));
        }
        return result;
    }

    private static Component component(Run run)
    {
        if (run.isIcon())
            return Component.object(sprite(run.sprite())).color(NamedTextColor.WHITE); // white, or the book's black text tints it
        Component c = Component.text(run.text(), colour(run.colour()));
        if (run.bold())
            c = c.decorate(TextDecoration.BOLD);
        if (run.underlined())
            c = c.decorate(TextDecoration.UNDERLINED);
        if (run.page() > 0)
            c = c.clickEvent(ClickEvent.changePage(run.page()));
        return c;
    }

    /** Item sprites are in the items atlas, block sprites in the default (blocks) atlas. */
    static ObjectContents sprite(String id)
    {
        Key sprite = Key.key(id);
        return id.startsWith("item/") ? ObjectContents.sprite(ITEMS_ATLAS, sprite) : ObjectContents.sprite(sprite);
    }

    private static NamedTextColor colour(Run.Colour c)
    {
        switch (c)
        {
            case DARK_BLUE:
                return NamedTextColor.DARK_BLUE;
            case DARK_RED:
                return NamedTextColor.DARK_RED;
            case DARK_PURPLE:
                return NamedTextColor.DARK_PURPLE;
            case DARK_GRAY:
                return NamedTextColor.DARK_GRAY;
            case WHITE:
                return NamedTextColor.WHITE;
            default:
                return NamedTextColor.BLACK;
        }
    }
}
