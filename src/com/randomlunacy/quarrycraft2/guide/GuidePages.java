package com.randomlunacy.quarrycraft2.guide;

import java.util.List;

/**
 * The book laid out in pages.
 *
 * @param contents for each contents page (they follow the title page), the indexes of the sections listed on it
 * @param sectionPages the 1-based book page where each section starts
 * @param body the section pages, in order; the first one is book page {@code 2 + contentsPages()}
 */
public record GuidePages(List<List<Integer>> contents, List<Integer> sectionPages, List<Page> body)
{
    public int contentsPages()
    {
        return contents.size();
    }

    /** The 1-based book page of the first body page. */
    public int firstBodyPage()
    {
        return 2 + contentsPages();
    }

    public int totalPages()
    {
        return firstBodyPage() - 1 + body.size();
    }
}
