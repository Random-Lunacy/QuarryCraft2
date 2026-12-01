package com.randomlunacy.quarrycraft2.guide;

import java.util.List;

/**
 * One {@code ##} section of the guide.
 *
 * @param blocks paragraphs, list items and flattened table rows; each is laid out as separate lines
 */
public record Section(String heading, List<List<Span>> blocks)
{
}
