package com.randomlunacy.quarrycraft2.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.randomlunacy.quarrycraft2.guide.Span.Style;

import org.junit.jupiter.api.Test;

class GuideLayoutTest
{
    private static int width(List<Span> line)
    {
        return GuideLayout.lineWidth(line);
    }

    private static String text(List<Span> line)
    {
        StringBuilder sb = new StringBuilder();
        for (Span s : line)
            sb.append(s.text());
        return sb.toString();
    }

    @Test
    void knownCharacterWidths()
    {
        assertEquals(4, FontWidths.of(' ', false));
        assertEquals(2, FontWidths.of('i', false));
        assertEquals(3, FontWidths.of('l', false));
        assertEquals(6, FontWidths.of('W', false));
        assertEquals(7, FontWidths.of('W', true), "bold is one pixel wider");
        assertEquals(5, FontWidths.of(' ', true), "a bold space too");
        assertEquals(4, FontWidths.of('t', false));
    }

    @Test
    void shortTextStaysOnOneLine()
    {
        List<List<Span>> lines = GuideLayout.wrap(List.of(new Span("Place a chest", Style.PLAIN)), GuideLayout.LINE_WIDTH);
        assertEquals(1, lines.size());
        assertEquals("Place a chest", text(lines.get(0)));
    }

    @Test
    void longTextWrapsAtWordsAndNoLineIsTooWide()
    {
        String sentence = "Place a diamond block against each side of the chest. You will need four diamond blocks in total.";
        List<List<Span>> lines = GuideLayout.wrap(List.of(new Span(sentence, Style.PLAIN)), GuideLayout.LINE_WIDTH);
        assertTrue(lines.size() > 2);
        for (List<Span> line : lines)
            assertTrue(width(line) <= GuideLayout.LINE_WIDTH, text(line));
        assertEquals(sentence, String.join(" ", lines.stream().map(GuideLayoutTest::text).map(String::strip).toList()));
    }

    @Test
    void headingTextIsWiderSoItWrapsSooner()
    {
        String words = "mmmm mmmm mmmm mmmm";
        int plain = GuideLayout.wrap(List.of(new Span(words, Style.PLAIN)), 100).size();
        int bold = GuideLayout.wrap(List.of(new Span(words, Style.HEADING)), 100).size();
        assertTrue(bold >= plain);
    }

    @Test
    void aWordWiderThanALineIsSplit()
    {
        String longWord = "x".repeat(200);
        List<List<Span>> lines = GuideLayout.wrap(List.of(new Span(longWord, Style.PLAIN)), GuideLayout.LINE_WIDTH);
        assertTrue(lines.size() > 1);
        for (List<Span> line : lines)
            assertTrue(width(line) <= GuideLayout.LINE_WIDTH);
        assertEquals(longWord, String.join("", lines.stream().map(GuideLayoutTest::text).toList()));
    }

    @Test
    void stylesAreKeptAcrossTheWrap()
    {
        List<List<Span>> lines = GuideLayout.wrap(List.of(new Span("Coal", Style.BOLD), new Span(" - 50", Style.PLAIN)), 114);
        assertEquals(1, lines.size());
        assertEquals(Style.BOLD, lines.get(0).get(0).style());
        assertEquals(Style.PLAIN, lines.get(0).get(lines.get(0).size() - 1).style());
        assertEquals("Coal - 50", text(lines.get(0)));
    }

    @Test
    void spacesInsideHeadingTextCountAsBold()
    {
        // From the live book: "2. Place a **diamond block** against each of the chest's four sides."
        List<Span> block = List.of(new Span("2. Place a ", Style.PLAIN), new Span("diamond block", Style.HEADING),
                new Span(" against each of the chest's four sides.", Style.PLAIN));
        for (List<Span> line : GuideLayout.wrap(block, GuideLayout.WRAP_WIDTH))
            assertTrue(width(line) <= GuideLayout.WRAP_WIDTH, text(line) + " is " + width(line) + " px");
    }

    private static final Span COAL = new Span("item/coal", Style.ICON);

    @Test
    void anIconIsNineWideAndKeepsItsPlaceInTheSpans()
    {
        List<List<Span>> lines = GuideLayout.wrap(List.of(COAL, new Span(" Coal - 50", Style.PLAIN)), GuideLayout.WRAP_WIDTH);
        assertEquals(1, lines.size());
        assertEquals(COAL, lines.get(0).get(0));
        assertEquals("Coal - 50", text(lines.get(0).subList(1, lines.get(0).size())).strip());
        assertEquals(GuideLayout.ICON_WIDTH + width(List.of(new Span(" Coal - 50", Style.PLAIN))), width(lines.get(0)));
    }

    @Test
    void anIconIsNeverLeftAloneAtTheEndOfALine()
    {
        // Fill a line almost completely, then an icon and a word: both must move to the next line together
        String filler = "mmmm mmmm mmmm mmm";
        List<List<Span>> lines = GuideLayout.wrap(List.of(new Span(filler + " ", Style.PLAIN), COAL, new Span(" word", Style.PLAIN)),
                GuideLayout.WRAP_WIDTH);
        for (List<Span> line : lines)
        {
            assertTrue(width(line) <= GuideLayout.WRAP_WIDTH);
            if (line.contains(COAL))
                assertTrue(line.size() > 1, "the icon has its word beside it: " + line);
        }
    }

    @Test
    void anIconAtTheEndOfTheTextIsKept()
    {
        List<List<Span>> lines = GuideLayout.wrap(List.of(new Span("Coal ", Style.PLAIN), COAL), GuideLayout.WRAP_WIDTH);
        assertEquals(1, lines.size());
        assertEquals(COAL, lines.get(0).get(lines.get(0).size() - 1));
    }

    @Test
    void charactersOutsideAsciiAreMeasuredCautiously()
    {
        assertTrue(FontWidths.of('\u2014', false) >= FontWidths.of('W', false));
    }

    @Test
    void emptyTextGivesNoLines()
    {
        assertTrue(GuideLayout.wrap(List.of(), 114).isEmpty());
        assertTrue(GuideLayout.wrap(List.of(new Span("   ", Style.PLAIN)), 114).isEmpty());
    }
}
