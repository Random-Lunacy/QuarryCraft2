package com.randomlunacy.quarrycraft2.guide;

import java.util.List;

/** One line of a book page. A blank line has no spans. */
public record Line(List<Span> spans, boolean heading)
{
    public static final Line BLANK = new Line(List.of(), false);
}
