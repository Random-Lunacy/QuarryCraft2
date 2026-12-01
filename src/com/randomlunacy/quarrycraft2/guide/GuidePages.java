package com.randomlunacy.quarrycraft2.guide;

import java.util.List;

/**
 * The book laid out in pages.
 *
 * @param contentsPages how many pages the contents take (they follow the title page)
 * @param sectionPages the 1-based book page where each section starts
 * @param body the section pages, in order; the first one is book page {@code 2 + contentsPages}
 */
public record GuidePages(int contentsPages, List<Integer> sectionPages, List<Page> body)
{
    /** The 1-based book page of the first body page. */
    public int firstBodyPage()
    {
        return 2 + contentsPages;
    }

    public int totalPages()
    {
        return firstBodyPage() - 1 + body.size();
    }
}
