package com.randomlunacy.quarrycraft2.guide;

import java.util.ArrayList;
import java.util.List;

import com.randomlunacy.quarrycraft2.guide.Span.Style;

/** Lays the guide out in book pages. */
public final class GuidePaginator
{
    /** Lines on a page. */
    public static final int PAGE_LINES = 14;
    /** The first page of a section also carries a "back to contents" link, so it has one line less. */
    public static final int FIRST_PAGE_LINES = PAGE_LINES - 1;

    private GuidePaginator()
    {
    }

    public static GuidePages paginate(GuideDocument doc)
    {
        List<List<Integer>> contents = contentsPages(doc);
        int contentsPages = contents.size();

        List<Page> body = new ArrayList<>();
        List<Integer> sectionPages = new ArrayList<>();
        for (Section section : doc.sections())
        {
            sectionPages.add(2 + contentsPages + body.size());
            body.addAll(paginate(section));
        }
        return new GuidePages(contents, sectionPages, body);
    }

    /**
     * Which sections each contents page lists. An entry that wraps takes more than one line, and an entry is not split across
     * pages. The first page has a heading line.
     */
    private static List<List<Integer>> contentsPages(GuideDocument doc)
    {
        List<List<Integer>> pages = new ArrayList<>();
        List<Integer> page = new ArrayList<>();
        int used = 1; // the "Contents" heading
        for (int i = 0; i < doc.sections().size(); i++)
        {
            int lines = Math.max(1, GuideLayout.wrap(List.of(new Span(doc.sections().get(i).heading(), Style.PLAIN)),
                    GuideLayout.WRAP_WIDTH).size());
            if (!page.isEmpty() && used + lines > PAGE_LINES)
            {
                pages.add(page);
                page = new ArrayList<>();
                used = 0;
            }
            page.add(i);
            used += lines;
        }
        pages.add(page); // there is always at least the contents page
        return pages;
    }

    private static List<Page> paginate(Section section)
    {
        List<Page> pages = new ArrayList<>();
        List<Line> page = new ArrayList<>();
        int[] limit = {FIRST_PAGE_LINES};

        for (List<Span> heading : GuideLayout.wrap(List.of(new Span(section.heading(), Style.HEADING)), GuideLayout.WRAP_WIDTH))
            page.add(new Line(heading, true));
        page.add(Line.BLANK);

        for (List<Span> block : section.blocks())
        {
            List<List<Span>> lines = GuideLayout.wrap(block, GuideLayout.WRAP_WIDTH);
            if (lines.isEmpty())
                continue;
            // Keep a block together on one page when it fits on a page by itself
            if (lines.size() <= PAGE_LINES - 1 && page.size() + lines.size() > limit[0] && !onlyHeading(page))
            {
                pages.add(new Page(page));
                page = new ArrayList<>();
                limit[0] = PAGE_LINES;
            }
            for (List<Span> line : lines)
            {
                if (page.size() >= limit[0])
                {
                    pages.add(new Page(page));
                    page = new ArrayList<>();
                    limit[0] = PAGE_LINES;
                }
                page.add(new Line(line, false));
            }
        }
        if (!page.isEmpty())
            pages.add(new Page(page));
        return pages;
    }

    private static boolean onlyHeading(List<Line> page)
    {
        return page.stream().allMatch(l -> l.heading() || l.spans().isEmpty());
    }
}
