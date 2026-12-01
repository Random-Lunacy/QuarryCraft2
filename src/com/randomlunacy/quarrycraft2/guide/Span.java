package com.randomlunacy.quarrycraft2.guide;

/**
 * A run of text with one style. {@code BOLD} is the guide's emphasis, drawn in colour but not in bold weight so it stays
 * narrow; {@code HEADING} is the bold weight used for section headings.
 *
 * @param text the text; for an {@link Style#ICON} the sprite id
 */
public record Span(String text, Style style)
{
    public enum Style
    {
        PLAIN, BOLD, CODE, ICON, HEADING
    }
}
