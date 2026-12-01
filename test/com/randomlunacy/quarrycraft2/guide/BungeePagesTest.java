package com.randomlunacy.quarrycraft2.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.randomlunacy.quarrycraft2.guide.Run.Colour;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;

import org.junit.jupiter.api.Test;

class BungeePagesTest
{
    @Test
    void runsKeepTheirColourStyleAndLink()
    {
        BookPage page = new BookPage(List.of(Run.of("Title", Colour.DARK_BLUE).inBold().withUnderline().linkTo(4), Run.of("body", Colour.BLACK)));
        BaseComponent[] out = BungeePages.convert(List.of(page)).get(0);
        assertEquals(2, out.length);
        assertEquals(ChatColor.DARK_BLUE, out[0].getColor());
        assertTrue(out[0].isBold());
        assertTrue(out[0].isUnderlined());
        assertEquals(ClickEvent.Action.CHANGE_PAGE, out[0].getClickEvent().getAction());
        assertEquals("4", out[0].getClickEvent().getValue());
        assertEquals(ChatColor.BLACK, out[1].getColor());
        assertNull(out[1].getClickEvent());
    }

    @Test
    void iconsAreLeftOutAndTheTextBesideThemStays()
    {
        BookPage page = new BookPage(List.of(Run.icon("item/coal"), Run.of(" Coal - 50", Colour.BLACK)));
        BaseComponent[] out = BungeePages.convert(List.of(page)).get(0);
        assertEquals(1, out.length);
        assertEquals(" Coal - 50", out[0].toPlainText());
    }
}
