package com.randomlunacy.quarrycraft2.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.randomlunacy.quarrycraft2.guide.Run.Colour;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.object.SpriteObjectContents;

import org.junit.jupiter.api.Test;

class AdventurePagesTest
{
    /** A page with several runs is a parent with children; a page with a single run is just that run. */
    private static List<Component> children(Component page)
    {
        return page.children().isEmpty() ? List.of(page) : page.children();
    }

    private static Component firstPageComponent(BookPage page)
    {
        return AdventurePages.convert(List.of(page)).get(0);
    }

    @Test
    void runsKeepTheirColourStyleAndLink()
    {
        Component page = firstPageComponent(new BookPage(List.of(Run.of("Title", Colour.DARK_BLUE).inBold().withUnderline().linkTo(4))));
        TextComponent title = assertInstanceOf(TextComponent.class, children(page).get(0));
        assertEquals("Title", title.content());
        assertEquals(NamedTextColor.DARK_BLUE, title.color());
        assertEquals(TextDecoration.State.TRUE, title.decoration(TextDecoration.BOLD));
        assertEquals(TextDecoration.State.TRUE, title.decoration(TextDecoration.UNDERLINED));
        assertEquals(ClickEvent.changePage(4), title.clickEvent());
    }

    @Test
    void anItemIconUsesTheItemsAtlasAndIsWhite()
    {
        Component page = firstPageComponent(new BookPage(List.of(Run.icon("item/coal"))));
        ObjectComponent icon = assertInstanceOf(ObjectComponent.class, children(page).get(0));
        SpriteObjectContents sprite = assertInstanceOf(SpriteObjectContents.class, icon.contents());
        assertEquals(Key.key("minecraft:items"), sprite.atlas());
        assertEquals(Key.key("item/coal"), sprite.sprite());
        assertEquals(NamedTextColor.WHITE, icon.color(), "white, so the book's black text does not tint the icon");
    }

    @Test
    void aBlockIconUsesTheDefaultAtlas()
    {
        SpriteObjectContents sprite = assertInstanceOf(SpriteObjectContents.class, AdventurePages.sprite("block/gold_block"));
        assertEquals(SpriteObjectContents.DEFAULT_ATLAS, sprite.atlas());
        assertEquals(Key.key("block/gold_block"), sprite.sprite());
        assertTrue(ObjectContents.sprite(Key.key("block/gold_block")).equals(sprite));
    }

    @Test
    void textAndIconsKeepTheirOrder()
    {
        Component page = firstPageComponent(new BookPage(List.of(Run.icon("item/coal"), Run.of(" Coal", Colour.BLACK))));
        assertEquals(2, children(page).size());
        assertInstanceOf(ObjectComponent.class, children(page).get(0));
        assertInstanceOf(TextComponent.class, children(page).get(1));
    }
}
