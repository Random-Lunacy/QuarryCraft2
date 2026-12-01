package com.randomlunacy.quarrycraft2.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.randomlunacy.quarrycraft2.guide.Span.Style;
import com.randomlunacy.quarrycraft2.objects.QuarryFuel;

import org.junit.jupiter.api.Test;

class GuideMarkdownTest
{
    private static String plain(List<Span> block)
    {
        StringBuilder sb = new StringBuilder();
        for (Span s : block)
            sb.append(s.text());
        return sb.toString();
    }

    @Test
    void theTitleAndSectionsAreRead()
    {
        GuideDocument doc = GuideMarkdown.parse("# Guide\n\nignored intro\n\n## One\n\nHello\n\n## Two\n\nWorld\n");
        assertEquals("Guide", doc.title());
        assertEquals(2, doc.sections().size());
        assertEquals("One", doc.sections().get(0).heading());
        assertEquals("Hello", plain(doc.sections().get(0).blocks().get(0)));
        assertEquals("World", plain(doc.sections().get(1).blocks().get(0)));
    }

    @Test
    void numberedAndBulletedListsKeepTheirMarker()
    {
        Section s = GuideMarkdown.parse("# T\n## S\n1. First\n2. Second\n- Dash\n").sections().get(0);
        assertEquals(List.of("1. First", "2. Second", "- Dash"), s.blocks().stream().map(GuideMarkdownTest::plain).toList());
    }

    @Test
    void aTableRowBecomesABoldFirstCellAndTheRest()
    {
        Section s = GuideMarkdown.parse("# T\n## S\n| Fuel | Energy |\n|---|---|\n| Coal | 50 |\n| Redstone | 100 |\n").sections()
                .get(0);
        assertEquals(2, s.blocks().size(), "the header and separator rows are dropped");
        assertEquals(new Span("Coal", Style.BOLD), s.blocks().get(0).get(0));
        assertEquals("Coal: 50", plain(s.blocks().get(0)));
        assertEquals("Redstone: 100", plain(s.blocks().get(1)));
    }

    @Test
    void aWideTableRowJoinsAllTheOtherCells()
    {
        Section s = GuideMarkdown.parse("# T\n## S\n| A | B | C |\n|---|---|---|\n| x | y | z |\n").sections().get(0);
        assertEquals("x: y - z", plain(s.blocks().get(0)));
    }

    @Test
    void boldAndCodeSpansAreRecognised()
    {
        List<Span> block = GuideMarkdown.parse("# T\n## S\nUse **bold** and `code` here\n").sections().get(0).blocks().get(0);
        assertEquals(List.of(new Span("Use ", Style.PLAIN), new Span("bold", Style.BOLD), new Span(" and ", Style.PLAIN),
                new Span("code", Style.CODE), new Span(" here", Style.PLAIN)), block);
    }

    @Test
    void unbalancedBoldMarkersStayAsText()
    {
        List<Span> block = GuideMarkdown.parse("# T\n## S\n2 ** 3 and **open\n").sections().get(0).blocks().get(0);
        assertEquals("2 ** 3 and **open", plain(block));
        assertTrue(block.stream().noneMatch(s -> s.style() == Style.BOLD));
    }

    @Test
    void skipBlocksAreRemoved()
    {
        GuideDocument doc = GuideMarkdown.parse("# T\n## S\nkeep\n<!-- book:skip -->\nhidden\n<!-- /book:skip -->\nalso keep\n");
        List<String> texts = doc.sections().get(0).blocks().stream().map(GuideMarkdownTest::plain).toList();
        assertEquals(List.of("keep", "also keep"), texts);
    }

    @Test
    void anIconMarkerBecomesAnIconSpan()
    {
        List<Span> block = GuideMarkdown.parse("# T\n## S\n<!--icon:item/coal--> Coal and <!-- icon:block/gold_block -->gold\n").sections()
                .get(0).blocks().get(0);
        assertEquals(List.of(new Span("item/coal", Style.ICON), new Span(" Coal and ", Style.PLAIN),
                new Span("block/gold_block", Style.ICON), new Span(" gold", Style.PLAIN)), block);
    }

    @Test
    void aSpaceIsAddedAfterAnIconThatIsRunIntoTheText()
    {
        List<Span> block = GuideMarkdown.parse("# T\n## S\n<!--icon:item/coal-->Coal <!--icon:item/coal--> spaced\n").sections().get(0).blocks().get(0);
        assertEquals(List.of(new Span("item/coal", Style.ICON), new Span(" Coal ", Style.PLAIN), new Span("item/coal", Style.ICON),
                new Span(" spaced", Style.PLAIN)), block);
    }

    @Test
    void anIconInATableCellKeepsItsPlaceAndTheNameIsStillBold()
    {
        List<Span> row = GuideMarkdown.parse("# T\n## S\n| A | B |\n|---|---|\n| <!--icon:item/coal-->Coal | 50 |\n").sections().get(0)
                .blocks().get(0);
        assertEquals(new Span("item/coal", Style.ICON), row.get(0));
        assertEquals(new Span(" Coal", Style.BOLD), row.get(1), "a space is added after the icon, in the name's style");
        assertEquals("item/coal Coal: 50", plain(row));
    }

    @Test
    void otherHtmlCommentsAreDroppedAndAnUnclosedSkipRunsToTheEnd()
    {
        assertEquals(List.of("keep"), GuideMarkdown.parse("# T\n## S\nkeep <!-- TODO fix this -->\n").sections().get(0).blocks().stream()
                .map(b -> plain(b).strip()).toList());
        GuideDocument doc = GuideMarkdown.parse("# T\n## S\nkeep\n<!-- book:skip -->\nhidden\n## Gone\nalso hidden\n");
        assertEquals(1, doc.sections().size());
        assertEquals(List.of("keep"), doc.sections().get(0).blocks().stream().map(GuideMarkdownTest::plain).toList());
    }

    @Test
    void windowsLineEndingsParseTheSame()
    {
        String lf = "# T\n## S\n1. a\n| H | H |\n|---|---|\n| b | c |\n";
        assertEquals(GuideMarkdown.parse(lf), GuideMarkdown.parse(lf.replace("\n", "\r\n")));
    }

    @Test
    void consecutiveTextLinesFormOneParagraph()
    {
        Section s = GuideMarkdown.parse("# T\n## S\nfirst line\nsecond line\n\nnew paragraph\n").sections().get(0);
        assertEquals(List.of("first line second line", "new paragraph"), s.blocks().stream().map(GuideMarkdownTest::plain).toList());
    }

    @Test
    void emptyInputGivesAnEmptyDocument()
    {
        GuideDocument doc = GuideMarkdown.parse("");
        assertEquals("", doc.title());
        assertTrue(doc.sections().isEmpty());
    }

    // The shipped guide

    private static String shippedGuide() throws IOException
    {
        try (InputStream in = GuideMarkdownTest.class.getResourceAsStream("/guide.md"))
        {
            assertFalse(in == null, "guide.md is packaged as a resource");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void theShippedGuideHasTheExpectedSections() throws IOException
    {
        GuideDocument doc = GuideMarkdown.parse(shippedGuide());
        List<String> headings = doc.sections().stream().map(Section::heading).toList();
        assertTrue(headings.containsAll(List.of("Building a quarry", "Fuel", "Upgrades", "Block filter", "Controls")), headings.toString());
        assertTrue(doc.sections().stream().noneMatch(s -> s.blocks().isEmpty()));
    }

    /** The sprites that rendered correctly in a real client (#75). Anything else, such as block/chest, shows as the missing-texture square. */
    private static final java.util.Set<String> VERIFIED_SPRITES = java.util.Set.of("item/coal", "item/charcoal", "item/redstone",
            "item/ender_pearl", "item/nether_star", "item/blaze_rod", "item/blaze_powder", "item/enchanted_book", "item/diamond",
            "item/emerald", "block/diamond_block", "block/redstone_block", "block/coal_block", "block/emerald_block",
            "block/gold_block", "block/iron_bars", "block/crafting_table_front");

    @Test
    void theShippedGuideOnlyUsesIconsThatWereVerifiedInAClient() throws IOException
    {
        int icons = 0;
        for (Section section : GuideMarkdown.parse(shippedGuide()).sections())
            for (List<Span> block : section.blocks())
                for (Span span : block)
                    if (span.style() == Style.ICON)
                    {
                        icons++;
                        assertTrue(VERIFIED_SPRITES.contains(span.text()), span.text() + " was not checked in a client");
                    }
        assertTrue(icons > 10, "the guide has its icons: " + icons);
    }

    @Test
    void theFuelTableMatchesTheCode() throws IOException
    {
        Section fuel = GuideMarkdown.parse(shippedGuide()).sections().stream().filter(s -> s.heading().equals("Fuel")).findFirst()
                .orElseThrow();
        assertEquals(QuarryFuel.values().length, fuel.blocks().size());
        for (List<Span> row : fuel.blocks())
        {
            Span nameSpan = row.stream().filter(s -> s.style() == Style.BOLD).findFirst().orElseThrow();
            String name = nameSpan.text().strip().toUpperCase().replace(' ', '_');
            float energy = Float.parseFloat(row.get(row.size() - 1).text().replace(":", "").replace(" ", ""));
            assertEquals(QuarryFuel.valueOf(name).getEnergyValue(), energy, 0.001f, name);
        }
    }
}
