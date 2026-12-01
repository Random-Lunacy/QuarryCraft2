package com.randomlunacy.quarrycraft2.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.randomlunacy.quarrycraft2.guide.Run.Colour;

import org.junit.jupiter.api.Test;

class GuideBookRendererTest
{
    private static final String GUIDE = "# Player guide\n\n## First\n\nHello **world**\n\n## Second\n\n1. one\n2. two\n\n## Third\n\n`x`\n";

    private static List<BookPage> book(String markdown)
    {
        GuideDocument doc = GuideMarkdown.parse(markdown);
        return GuideBookRenderer.render(doc, GuidePaginator.paginate(doc));
    }

    private static List<BookPage> book()
    {
        return book(GUIDE);
    }

    private static List<Run> links(BookPage page)
    {
        return page.runs().stream().filter(r -> r.page() > 0).toList();
    }

    @Test
    void theBookHasATitlePageContentsAndOnePagePerShortSection()
    {
        List<BookPage> book = book();
        assertEquals(5, book.size());
        assertTrue(book.get(0).plainText().contains("QuarryCraft2"));
        assertTrue(book.get(0).plainText().contains("Random Lunacy"));
        assertTrue(book.get(1).plainText().contains("Contents"));
    }

    @Test
    void everyContentsLinkOpensThePageOfItsSection()
    {
        List<BookPage> book = book();
        List<Run> links = links(book.get(1));
        assertEquals(3, links.size());
        String[] headings = {"First", "Second", "Third"};
        for (int i = 0; i < links.size(); i++)
            assertTrue(book.get(links.get(i).page() - 1).plainText().startsWith(headings[i]), "link " + i);
    }

    @Test
    void eachSectionStartHasABackToContentsLinkToPageTwo()
    {
        List<BookPage> book = book();
        for (int page = 3; page <= 5; page++)
        {
            List<Run> links = links(book.get(page - 1));
            assertEquals(1, links.size());
            assertEquals(2, links.get(0).page());
            assertTrue(book.get(page - 1).plainText().endsWith(GuideBookRenderer.BACK_TO_CONTENTS));
        }
    }

    @Test
    void aSectionsLaterPagesHaveNoBackLink()
    {
        StringBuilder md = new StringBuilder("# T\n## Long\n");
        for (int i = 0; i < 30; i++)
            md.append("- item ").append(i).append('\n');
        List<BookPage> book = book(md.toString());
        assertTrue(book.size() > 4);
        assertEquals(1, links(book.get(2)).size());
        assertTrue(links(book.get(3)).isEmpty());
    }

    @Test
    void emphasisAndCodeAreColouredButNotBold()
    {
        List<Run> page = book().get(2).runs();
        Run world = page.stream().filter(r -> r.text().equals("world")).findFirst().orElseThrow();
        assertEquals(GuideBookRenderer.EMPHASIS, world.colour());
        assertFalse(world.bold(), "emphasis is coloured, not bold weight");
        Run code = book().get(4).runs().stream().filter(r -> r.text().equals("x")).findFirst().orElseThrow();
        assertEquals(GuideBookRenderer.CODE, code.colour());
    }

    @Test
    void headingsAreBoldAndUnderlined()
    {
        Run heading = book().get(2).runs().get(0);
        assertEquals("First", heading.text());
        assertTrue(heading.bold());
        assertTrue(heading.underlined());
        assertEquals(Colour.DARK_BLUE, heading.colour());
    }

    @Test
    void iconsBecomeIconRunsInThePage()
    {
        List<BookPage> book = book("# T\n## S\n<!--icon:item/coal-->Coal\n");
        List<Run> icons = book.get(2).runs().stream().filter(Run::isIcon).toList();
        assertEquals(1, icons.size());
        assertEquals("item/coal", icons.get(0).sprite());
        assertEquals(Colour.WHITE, icons.get(0).colour(), "white, so the book's black text does not tint it");
    }

    /** The pixel offset of the first character of the given text on its line, counting the padding before it. */
    private static int offsetOf(BookPage page, String text)
    {
        int offset = 0;
        for (Run r : page.runs())
        {
            if (r.text().equals(text))
                return offset;
            for (char ch : r.text().toCharArray())
                offset = ch == '\n' ? 0 : offset + FontWidths.of(ch, r.bold());
        }
        throw new AssertionError(text + " not found");
    }

    @Test
    void theTitleAndSubtitleAreCentredWithinTwoPixels()
    {
        BookPage title = book().get(0);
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
    void aLongHeadingDoesNotPushContentsLinksOffThePage()
    {
        // 13 sections fit on a one-line-each contents page; make one heading wrap to two lines so the last must move to page 2
        StringBuilder md = new StringBuilder("# T\n");
        for (int i = 0; i < 13; i++)
            md.append("## ").append(i == 3 ? "A heading that is far too long for one line of the book" : "S" + i).append("\nx\n");
        GuideDocument doc = GuideMarkdown.parse(md.toString());
        GuidePages pages = GuidePaginator.paginate(doc);
        assertEquals(2, pages.contentsPages());
        assertEquals(13, pages.contents().stream().mapToInt(List::size).sum(), "every section is listed once");
        for (int page = 0; page < pages.contentsPages(); page++)
        {
            int lines = page == 0 ? 1 : 0; // the "Contents" heading
            for (int section : pages.contents().get(page))
                lines += GuideLayout.wrap(List.of(new Span(doc.sections().get(section).heading(), Span.Style.PLAIN)),
                        GuideLayout.WRAP_WIDTH).size();
            assertTrue(lines <= GuidePaginator.PAGE_LINES, "contents page " + (page + 1) + " has " + lines + " lines");
        }
        List<BookPage> book = GuideBookRenderer.render(doc, pages);
        int lastSection = pages.contents().get(1).get(pages.contents().get(1).size() - 1);
        assertEquals(12, lastSection);
        assertEquals(pages.sectionPages().get(12), links(book.get(2)).get(links(book.get(2)).size() - 1).page());
    }
}
