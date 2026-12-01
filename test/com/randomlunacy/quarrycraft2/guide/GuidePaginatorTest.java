package com.randomlunacy.quarrycraft2.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.randomlunacy.quarrycraft2.guide.Span.Style;

import org.junit.jupiter.api.Test;

class GuidePaginatorTest
{
    private static List<Span> text(String s)
    {
        return List.of(new Span(s, Style.PLAIN));
    }

    private static Section section(String heading, int blocks)
    {
        List<List<Span>> list = new ArrayList<>();
        for (int i = 0; i < blocks; i++)
            list.add(text("Item " + i));
        return new Section(heading, list);
    }

    private static GuideDocument doc(Section... sections)
    {
        return new GuideDocument("T", List.of(sections));
    }

    @Test
    void eachSectionStartsOnANewPageAndTheContentsPointAtIt()
    {
        GuidePages pages = GuidePaginator.paginate(doc(section("A", 3), section("B", 3), section("C", 3)));
        assertEquals(1, pages.contentsPages());
        assertEquals(List.of(3, 4, 5), pages.sectionPages());
        assertEquals(3, pages.body().size());
        assertEquals(5, pages.totalPages());
    }

    @Test
    void aSectionLongerThanAPageContinuesOnTheNext()
    {
        GuidePages pages = GuidePaginator.paginate(doc(section("A", 30), section("B", 1)));
        assertTrue(pages.body().size() >= 3);
        assertEquals(3, pages.sectionPages().get(0));
        int bPage = pages.sectionPages().get(1);
        assertEquals("B", pages.body().get(bPage - pages.firstBodyPage()).lines().get(0).spans().get(0).text());
    }

    @Test
    void noPageHasMoreThanFourteenLinesAndTheFirstPageOfASectionLeavesRoomForTheLink()
    {
        GuidePages pages = GuidePaginator.paginate(doc(section("A", 40), section("B", 40)));
        for (Page p : pages.body())
            assertTrue(p.lines().size() <= GuidePaginator.PAGE_LINES);
        for (int start : pages.sectionPages())
            assertTrue(pages.body().get(start - pages.firstBodyPage()).lines().size() <= GuidePaginator.FIRST_PAGE_LINES);
    }

    @Test
    void aSectionThatFillsAPageExactlyHasNoEmptyTrailingPage()
    {
        // heading + blank + 11 one-line items = 13 lines = the first page's limit
        GuidePages pages = GuidePaginator.paginate(doc(section("A", 11), section("B", 1)));
        assertEquals(2, pages.body().size());
        assertEquals(4, pages.sectionPages().get(1));
        for (Page p : pages.body())
            assertFalse(p.lines().isEmpty());
    }

    @Test
    void moreSectionsThanFitOnOneContentsPageUseASecond()
    {
        Section[] many = new Section[20];
        for (int i = 0; i < many.length; i++)
            many[i] = section("S" + i, 1);
        GuidePages pages = GuidePaginator.paginate(doc(many));
        assertEquals(2, pages.contentsPages());
        assertEquals(4, pages.sectionPages().get(0), "title, two contents pages, then the first section");
        assertEquals(4 + 19, pages.sectionPages().get(19));
    }

    @Test
    void aBlockThatFitsOnAPageIsNotSplit()
    {
        // 10 short lines, then one block of 5 wrapped lines that no longer fits: it moves to the next page whole
        List<List<Span>> blocks = new ArrayList<>();
        for (int i = 0; i < 10; i++)
            blocks.add(text("x"));
        blocks.add(text("one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen"));
        GuidePages pages = GuidePaginator.paginate(doc(new Section("A", blocks)));
        assertEquals(2, pages.body().size());
        assertTrue(pages.body().get(1).lines().size() >= 4);
        assertEquals("x", pages.body().get(0).lines().get(pages.body().get(0).lines().size() - 1).spans().get(0).text());
    }

    @Test
    void anEmptyGuideStillHasATitleAndContentsPage()
    {
        GuidePages pages = GuidePaginator.paginate(new GuideDocument("", List.of()));
        assertEquals(1, pages.contentsPages());
        assertTrue(pages.body().isEmpty());
        assertEquals(2, pages.totalPages());
    }

    @Test
    void everyFuelRowOfTheShippedGuideFitsOnOneLine() throws IOException
    {
        String md;
        try (InputStream in = GuidePaginatorTest.class.getResourceAsStream("/guide.md"))
        {
            md = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Section fuel = GuideMarkdown.parse(md).sections().stream().filter(s -> s.heading().equals("Fuel")).findFirst().orElseThrow();
        for (List<Span> row : fuel.blocks())
            assertEquals(1, GuideLayout.wrap(row, GuideLayout.WRAP_WIDTH).size(), row.toString());
    }

    @Test
    void theShippedGuideFitsTheBookGeometry() throws IOException
    {
        String md;
        try (InputStream in = GuidePaginatorTest.class.getResourceAsStream("/guide.md"))
        {
            md = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        GuideDocument doc = GuideMarkdown.parse(md);
        GuidePages pages = GuidePaginator.paginate(doc);
        assertEquals(doc.sections().size(), pages.sectionPages().size());
        for (Page p : pages.body())
        {
            assertTrue(p.lines().size() <= GuidePaginator.PAGE_LINES);
            for (Line l : p.lines())
            {
                int w = 0;
                for (Span s : l.spans())
                    for (char c : s.text().toCharArray())
                        w += FontWidths.of(c, s.style() == Style.HEADING);
                assertTrue(w <= GuideLayout.LINE_WIDTH);
            }
        }
    }
}
