package com.randomlunacy.quarrycraft2.objects;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.guide.GuideBookRenderer;
import com.randomlunacy.quarrycraft2.guide.GuideDocument;
import com.randomlunacy.quarrycraft2.guide.GuideMarkdown;
import com.randomlunacy.quarrycraft2.guide.GuidePaginator;
import com.randomlunacy.quarrycraft2.utils.Logger;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import net.md_5.bungee.api.chat.BaseComponent;

/** Gives players the in-game guide, a written book built from {@code docs/guide.md} (packaged in the jar as {@code guide.md}). */
public class GuideBook
{
    private final Map<Player, Date> usedMap = new HashMap<>(); // TODO: Add persistence of usedMap for tracking Guidebook use
    private final Supplier<String> source;
    private List<BaseComponent[]> pages;
    private boolean unavailableLogged;

    public GuideBook()
    {
        this(GuideBook::readPackagedGuide);
    }

    /** @param source the markdown of the guide, or null when it cannot be read */
    GuideBook(Supplier<String> source)
    {
        this.source = source;
    }

    private static String readPackagedGuide()
    {
        try (InputStream in = GuideBook.class.getResourceAsStream("/guide.md"))
        {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            return null;
        }
    }

    private long getTimeSinceLastUse(Player p)
    {
        if (usedMap.containsKey(p))
        {
            return new Date().getTime() - usedMap.get(p).getTime();
        }

        // Player has not used, return time longer than cooldown
        return QuarryCraft2.getInstance().getMainConfig().getGuideBookCooldown() + 1;
    }

    /** The rendered pages, or null if the guide is not available. */
    private List<BaseComponent[]> pages()
    {
        if (pages != null)
            return pages;
        String markdown = source.get();
        if (markdown == null || markdown.isBlank())
        {
            if (!unavailableLogged)
            {
                unavailableLogged = true;
                Logger.logSevere("The guide book could not be built: guide.md is missing from the plugin jar");
            }
            return null;
        }
        GuideDocument doc = GuideMarkdown.parse(markdown);
        pages = GuideBookRenderer.render(doc, GuidePaginator.paginate(doc));
        return pages;
    }

    /** Makes the written book from the rendered pages. Separate so tests can do without the server's book support. */
    ItemStack buildBook(List<BaseComponent[]> bookPages)
    {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta bookMeta = (BookMeta) book.getItemMeta();
        bookMeta.setTitle("QuarryCraft2 Guide");
        bookMeta.setAuthor("Nepokama & Mekle");
        bookMeta.setLore(List.of("A guide to building and using quarries using QuarryCraft2."));
        for (BaseComponent[] page : bookPages)
            bookMeta.spigot().addPage(page);
        book.setItemMeta(bookMeta);
        return book;
    }

    public void giveGuideBook(Player p)
    {
        if (getTimeSinceLastUse(p) > QuarryCraft2.getInstance().getMainConfig().getGuideBookCooldown())
        {
            List<BaseComponent[]> bookPages = pages();
            if (bookPages == null)
            {
                p.sendMessage(Messages.getGuideUnavailable());
                return;
            }

            p.getInventory().addItem(buildBook(bookPages));
            usedMap.put(p, new Date());
        }

        else
        {
            p.sendMessage(Messages.getPleaseWait(
                    (long) ((QuarryCraft2.getInstance().getMainConfig().getGuideBookCooldown() - getTimeSinceLastUse(p))
                            / 1000.0)));
        }
    }
}
