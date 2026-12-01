package com.randomlunacy.quarrycraft2.guide;

import java.util.ArrayList;
import java.util.List;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;

/**
 * Book pages as BungeeCord components, which every Spigot and Paper server can show. This text API has no inline icons on the
 * servers we run on, so icons are left out; the text next to an icon says the same thing.
 */
public final class BungeePages
{
    private BungeePages()
    {
    }

    public static List<BaseComponent[]> convert(List<BookPage> pages)
    {
        List<BaseComponent[]> result = new ArrayList<>();
        for (BookPage page : pages)
        {
            List<BaseComponent> parts = new ArrayList<>();
            for (Run run : page.runs())
            {
                if (run.isIcon())
                    continue;
                TextComponent t = new TextComponent(run.text());
                t.setColor(colour(run.colour()));
                if (run.bold())
                    t.setBold(true);
                if (run.underlined())
                    t.setUnderlined(true);
                if (run.page() > 0)
                    t.setClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(run.page())));
                parts.add(t);
            }
            result.add(parts.toArray(new BaseComponent[0]));
        }
        return result;
    }

    private static ChatColor colour(Run.Colour c)
    {
        switch (c)
        {
            case DARK_BLUE:
                return ChatColor.DARK_BLUE;
            case DARK_RED:
                return ChatColor.DARK_RED;
            case DARK_PURPLE:
                return ChatColor.DARK_PURPLE;
            case DARK_GRAY:
                return ChatColor.DARK_GRAY;
            case WHITE:
                return ChatColor.WHITE;
            default:
                return ChatColor.BLACK;
        }
    }
}
