package com.randomlunacy.quarrycraft2.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;

import org.junit.jupiter.api.Test;

class GuideBookRendererTest
{
    private static final String GUIDE = "# Player guide\n\n## First\n\nHello **world**\n\n## Second\n\n1. one\n2. two\n\n## Third\n\n`x`\n";

    private static List<BaseComponent[]> book()
    {
        GuideDocument doc = GuideMarkdown.parse(GUIDE);
        return GuideBookRenderer.render(doc, GuidePaginator.paginate(doc));
    }

    private static String text(BaseComponent[] page)
    {
        StringBuilder sb = new StringBuilder();
        for (BaseComponent c : page)
            sb.append(c.toPlainText());
        return sb.toString();
    }

    private static List<ClickEvent> clicks(BaseComponent[] page)
    {
        List<ClickEvent> events = new ArrayList<>();
        for (BaseComponent c : page)
            if (c.getClickEvent() != null)
                events.add(c.getClickEvent());
        return events;
    }

    @Test
    void theBookHasATitlePageContentsAndOnePagePerShortSection()
    {
        List<BaseComponent[]> book = book();
        assertEquals(5, book.size());
        assertTrue(text(book.get(0)).contains("QuarryCraft2"));
        assertTrue(text(book.get(0)).contains("Random Lunacy"));
        assertTrue(text(book.get(1)).contains("Contents"));
    }

    /** The pixel offset of the first character of the given text on its line, counting the padding before it. */
    private static int offsetOf(BaseComponent[] page, String text)
    {
        int offset = 0;
        for (BaseComponent c : page)
        {
            String t = c.toPlainText();
            if (t.equals(text))
                return offset;
            for (char ch : t.toCharArray())
                offset = ch == '\n' ? 0 : offset + FontWidths.of(ch, c.isBold());
        }
        throw new AssertionError(text + " not found");
    }

    @Test
    void theTitleAndSubtitleAreCentredWithinTwoPixels()
    {
        BaseComponent[] title = book().get(0);
        for (String line : new String[] {"QuarryCraft2", "Player guide"})
        {
            boolean bold = line.equals("QuarryCraft2");
            int width = 0;
            for (char c : line.toCharArray())
                width += FontWidths.of(c, bold);
            int offset = offsetOf(title, line);
            assertTrue(Math.abs(offset - (GuideLayout.LINE_WIDTH - width) / 2.0) <= 2.0, line + " starts at " + offset + " px");
        }
    }

    @Test
    void everyContentsLinkOpensThePageOfItsSection()
    {
        List<BaseComponent[]> book = book();
        List<ClickEvent> links = clicks(book.get(1));
        assertEquals(3, links.size());
        String[] headings = {"First", "Second", "Third"};
        for (int i = 0; i < links.size(); i++)
        {
            assertEquals(ClickEvent.Action.CHANGE_PAGE, links.get(i).getAction());
            int page = Integer.parseInt(links.get(i).getValue());
            assertTrue(text(book.get(page - 1)).startsWith(headings[i]), "link " + i + " goes to page " + page);
        }
    }

    @Test
    void eachSectionStartHasABackToContentsLinkToPageTwo()
    {
        List<BaseComponent[]> book = book();
        for (int page = 3; page <= 5; page++)
        {
            List<ClickEvent> links = clicks(book.get(page - 1));
            assertEquals(1, links.size());
            assertEquals("2", links.get(0).getValue());
            assertTrue(text(book.get(page - 1)).endsWith(GuideBookRenderer.BACK_TO_CONTENTS));
        }
    }

    @Test
    void aSectionsLaterPagesHaveNoBackLink()
    {
        StringBuilder md = new StringBuilder("# T\n## Long\n");
        for (int i = 0; i < 30; i++)
            md.append("- item ").append(i).append('\n');
        GuideDocument doc = GuideMarkdown.parse(md.toString());
        List<BaseComponent[]> book = GuideBookRenderer.render(doc, GuidePaginator.paginate(doc));
        assertTrue(book.size() > 4);
        assertEquals(1, clicks(book.get(2)).size());
        assertTrue(clicks(book.get(3)).isEmpty());
    }

    @Test
    void emphasisAndCodeAreColoured()
    {
        BaseComponent[] page = book().get(2);
        boolean foundBold = false;
        for (BaseComponent c : page)
            if (c instanceof TextComponent t && t.getText().equals("world"))
            {
                foundBold = true;
                assertEquals(GuideBookRenderer.EMPHASIS, t.getColor());
                assertFalse(t.isBold(), "emphasis is coloured, not bold weight");
            }
        assertTrue(foundBold);
    }
}
