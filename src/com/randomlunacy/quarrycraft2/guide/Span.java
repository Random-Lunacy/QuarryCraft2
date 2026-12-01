package com.randomlunacy.quarrycraft2.guide;

/**
 * A run of text with one style.
 *
 * @param text the text; for an {@link Style#ICON} the sprite id
 */
public record Span(String text, Style style)
{
    public enum Style
    {
        PLAIN, BOLD, CODE, ICON
    }
}
