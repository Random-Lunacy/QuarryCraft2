package com.randomlunacy.quarrycraft2.guide;

import java.util.List;

/** One page of the book as runs of text and icons. */
public record BookPage(List<Run> runs)
{
    /** The text of the page without the icons, one line per newline. */
    public String plainText()
    {
        StringBuilder sb = new StringBuilder();
        for (Run r : runs)
            if (!r.isIcon())
                sb.append(r.text());
        return sb.toString();
    }
}
